/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 *
 * History
 *   Sep 18, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration.action;

import static java.util.Collections.emptySet;
import static java.util.Objects.requireNonNull;
import static org.knime.workbench.explorer.filesystem.ExplorerFileSystemUtils.unlockWorkflow;
import static org.knime.workbench.explorer.view.AbstractContentProvider.AfterRunCallback.callCallbackInDisplayThread;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collection;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.MultiStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.UnsupportedWorkflowVersionException;
import org.knime.core.node.workflow.WorkflowContext;
import org.knime.core.node.workflow.WorkflowLoadHelper;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.core.node.workflow.WorkflowPersistor.WorkflowLoadResult;
import org.knime.core.node.workflow.WorkflowSaveHelper;
import org.knime.core.util.LockFailedException;
import org.knime.node.workflow.migration.MigrationException;
import org.knime.node.workflow.migration.WorkflowMigrationManager;
import org.knime.workbench.explorer.filesystem.LocalExplorerFileStore;
import org.knime.workbench.explorer.view.dialogs.OverwriteRenameDialog;

/**
 * A runnable that performs the migration of a workflow.
 *
 * @author Noemi Balassa
 */
class MigrateWorkflowRunnable implements IRunnableWithProgress {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(MigrateWorkflowRunnable.class);

    private static final String PLUGIN_ID = "org.knime.database.node.workflow.migration";

    private static final int TOTAL_WORK = 3;

    private final Shell m_shell;

    private final LocalExplorerFileStore m_originalFileStore;

    /**
     * Constructs a {@link MigrateWorkflowRunnable}.
     *
     * @param originalFileStore the file store of the original workflow.
     * @param shell the {@link Shell} instance to use for displaying messages.
     */
    MigrateWorkflowRunnable(final LocalExplorerFileStore originalFileStore, final Shell shell) {
        m_originalFileStore = requireNonNull(originalFileStore, "originalFileStore");
        m_shell = shell;
    }

    @Override
    public void run(final IProgressMonitor monitor) throws InvocationTargetException, InterruptedException {
        final LocalExplorerFileStore originalFileStore = m_originalFileStore;
        final LocalExplorerFileStore parentFileStore = originalFileStore.getParent();
        final String originalFileStoreName = originalFileStore.getName();
        final String migratedFileStoreName = OverwriteRenameDialog
            .getAlternativeName(parentFileStore.getChild(originalFileStoreName + " (migrated)"), emptySet());
        final LocalExplorerFileStore migratedFileStore = parentFileStore.getChild(migratedFileStoreName);
        final Collection<String> messages = new ArrayList<>();
        Throwable error = null;
        boolean copied = false;
        try {
            try {
                monitor.beginTask("Migrating workflow...", TOTAL_WORK);
                monitor.subTask("Copying '" + originalFileStoreName + "' to '" + migratedFileStoreName + "'.");
                originalFileStore.copy(migratedFileStore, 0, monitor);
                copied = true;
                monitor.worked(1);
                monitor.subTask("Migrating nodes and connections.");
                final File workflowDirectory = migratedFileStore.toLocalFile();
                final File mountpointRoot = migratedFileStore.getContentProvider().getFileStore("/").toLocalFile();
                final WorkflowContext workflowContext = new WorkflowContext.Factory(workflowDirectory)
                    .setMountpointRoot(mountpointRoot).setMountpointURI(migratedFileStore.toURI()).createContext();
                final WorkflowLoadHelper loadHelper = new WorkflowLoadHelper(false, workflowContext);
                final WorkflowLoadResult loadResult =
                    WorkflowManager.loadProject(workflowDirectory, new ExecutionMonitor(), loadHelper);
                try {
                    final WorkflowManager workflowManager = loadResult.getWorkflowManager();
                    LOGGER.info("Workflow: " + workflowManager.getName());
                    final WorkflowMigrationManager workflowMigrationManager =
                        new WorkflowMigrationManager(workflowManager);
                    LOGGER.info("Nodes:\n" + workflowMigrationManager.listNodesAndConnections());
                    messages.addAll(workflowMigrationManager.migrate());
                    monitor.worked(1);
                    monitor.subTask("Savinging the migrated workflow.");
                    workflowManager.save(workflowDirectory, new WorkflowSaveHelper(false, false),
                        new ExecutionMonitor());
                    monitor.worked(1);
                } finally {
                    unlockWorkflow(migratedFileStore);
                }
            } catch (Error | CanceledExecutionException | CoreException | InvalidSettingsException | IOException
                    | LockFailedException | MigrationException | RuntimeException
                    | UnsupportedWorkflowVersionException e) {
                LOGGER.error(e.getMessage(), e);
                error = e;
                messages.add("An error occurred, please see the logs for details.");
            }
            if (error != null && copied) {
                LOGGER.debug("The unsuccessfully migrated workflow is being deleted: " + migratedFileStoreName);
                monitor.subTask("Deleting the unsuccessfully migrated workflow.");
                try {
                    migratedFileStore.delete(EFS.NONE, null);
                } catch (Error | CoreException | RuntimeException e) {
                    LOGGER.error(e.getMessage(), e);
                }
            }
        } finally {
            monitor.subTask(error == null ? "Finished." : "An error occurred.");
            monitor.done();
        }
        if (!messages.isEmpty()) {
            LOGGER.warn("Migration messages:");
            messages.forEach(LOGGER::warn);
            showProblems(originalFileStoreName, messages, error);
        }
        callCallbackInDisplayThread(t -> parentFileStore.refresh(), null);
    }

    private void showProblems(final String name, final Collection<String> messages, final Throwable error) {
        requireNonNull(messages, "messages");
        final int messageCount = messages.size();
        final IStatus[] status = new IStatus[messageCount];
        final int lastIndex = messageCount - 1;
        int index = 0;
        for (final String message : messages) {
            final int severity = index == lastIndex && error != null ? IStatus.ERROR : IStatus.WARNING;
            status[index++] = new Status(severity, PLUGIN_ID, message, severity == IStatus.ERROR ? error : null);
        }
        final String message;
        final String reason;
        if (error == null) {
            final String pluralSuffix = messages.size() == 1 ? "" : "s";
            message = "Warning" + pluralSuffix + " during migration";
            reason = name + " has been migrated with warning" + pluralSuffix + '.';
        } else {
            message = "Error during migration";
            reason = "An error occurred while migrating " + name + '.';
        }
        Display.getDefault().asyncExec(() -> {
            ErrorDialog.openError(m_shell, "Workflow Migration", message,
                new MultiStatus(PLUGIN_ID, IStatus.OK, status, reason, null));
        });
    }
}
