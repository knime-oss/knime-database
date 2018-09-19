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
 *   Sep 12, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration.action;

import static java.util.Collections.singletonList;
import static org.eclipse.ui.PlatformUI.getWorkbench;
import static org.knime.workbench.explorer.filesystem.ExplorerFileSystemUtils.hasOpenWorkflows;
import static org.knime.workbench.explorer.filesystem.ExplorerFileSystemUtils.lockWorkflow;
import static org.knime.workbench.explorer.filesystem.ExplorerFileSystemUtils.unlockWorkflow;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.util.Iterator;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IObjectActionDelegate;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartSite;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.workbench.explorer.filesystem.AbstractExplorerFileInfo;
import org.knime.workbench.explorer.filesystem.AbstractExplorerFileStore;
import org.knime.workbench.explorer.filesystem.LocalExplorerFileStore;
import org.knime.workbench.explorer.view.AbstractContentProvider.AfterRunCallback;
import org.knime.workbench.explorer.view.ContentObject;
import org.knime.workbench.ui.navigator.ProjectWorkflowMap;

/**
 * <em>Migrate workflow</em> action.
 *
 * @author Noemi Balassa
 */
public class MigrateWorkflowAction implements IObjectActionDelegate {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(MigrateWorkflowAction.class);

    private static void copyAsMigrated(final LocalExplorerFileStore fileStore) {
        try {
            getWorkbench().getProgressService().busyCursorWhile(new IRunnableWithProgress() {
                @Override
                public void run(final IProgressMonitor monitor) throws InvocationTargetException, InterruptedException {
                    try {
                        fileStore.copy(fileStore.getParent().getChild(fileStore.getName() + " (migrated)"), 0, monitor);
                    } catch (CoreException e) {
                        LOGGER.error(e.getMessage(), e);
                    }
                    AfterRunCallback.callCallbackInDisplayThread(t -> fileStore.getParent().refresh(), null);
                }
            });
        } catch (final Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    private static boolean isWorkflow(final AbstractExplorerFileStore fileStore) {
        if (fileStore == null) {
            return false;
        }
        final AbstractExplorerFileInfo fileInfo = fileStore.fetchInfo();
        return fileInfo.exists() && fileInfo.isWorkflow();
    }

    private LocalExplorerFileStore m_selectedFileStore;

    private Shell m_activeShell;

    @Override
    public void run(final IAction action) {
        final LocalExplorerFileStore selectedFileStore = m_selectedFileStore;
        if (!isWorkflow(selectedFileStore)) {
            m_selectedFileStore = null;
            action.setEnabled(false);
            return;
        }
        if (!lockWorkflow(selectedFileStore)) {
            showError("Can't Lock for Migration",
                "The workflow to be migrated is still used by another user/instance. Canceling migration.");
            return;
        }
        try {
            //showInformation("Locked", "Locking successful.");
            if (hasOpenWorkflows(singletonList(selectedFileStore))) {
                showError("Can't Migrate",
                    "The workflow to be migrated is still opened in the editor and has to be closed.");
            } else {
                try {
                    getWorkbench().getProgressService().busyCursorWhile(new MigrateWorkflowRunnable(selectedFileStore));
                } catch (final Exception e) {
                    LOGGER.error(e.getMessage(), e);
                }
            }
        } finally {
            unlockWorkflow(selectedFileStore);
        }
    }

    @Override
    public void selectionChanged(final IAction action, final ISelection selection) {
        LocalExplorerFileStore selectedFileStore = null;
        if (selection instanceof IStructuredSelection) {
            boolean multiple = false; // Allow only single workflow selection.
            for (final Iterator<?> iterator = ((IStructuredSelection)selection).iterator(); iterator.hasNext();) {
                if (multiple) {
                    selectedFileStore = null;
                    break;
                } else {
                    multiple = true;
                }
                final Object selected = iterator.next();
                if (!(selected instanceof ContentObject)) {
                    continue;
                }
                final AbstractExplorerFileStore fileStore = ((ContentObject)selected).getFileStore();
                if (fileStore instanceof LocalExplorerFileStore && isWorkflow(fileStore)) {
                    selectedFileStore = (LocalExplorerFileStore)fileStore;
                }
                // Workflow groups are not supported.
                // If there is another iteration, the action will be disabled.
            }
        }
        m_selectedFileStore = selectedFileStore;
        action.setEnabled(selectedFileStore != null);
    }

    @Override
    public void setActivePart(final IAction action, final IWorkbenchPart targetPart) {
        final IWorkbenchPartSite site = targetPart.getSite();
        m_activeShell = site == null ? null : site.getShell();
    }

    // This gets a workflow opened in the editor.
    private WorkflowManager getWorkflow() {
        final LocalExplorerFileStore selectedFileStore = m_selectedFileStore;
        if (!isWorkflow(selectedFileStore)) {
            return null;
        }
        try {
            final File localFile = selectedFileStore.toLocalFile();
            if (localFile != null) {
                return (WorkflowManager)ProjectWorkflowMap.getWorkflow(localFile.toURI());
            }
        } catch (Error | RuntimeException | CoreException error) {
            LOGGER.error("Could not retrieve workflow.", error);
        }
        return null;
    }

    private void show(final String text, final String message, final int style) {
        final Shell activeShell = m_activeShell;
        if (activeShell == null) {
            LOGGER.errorWithFormat("Message cannot be shown because no shell is available: \"%s: %s\"", text, message);
        }
        final MessageBox messageBox = new MessageBox(activeShell, style);
        messageBox.setText(text);
        messageBox.setMessage(message);
        messageBox.open();
    }

    private void showError(final String text, final String message) {
        show(text, message, SWT.ICON_ERROR | SWT.OK);
    }

    private void showInformation(final String text, final String message) {
        show(text, message, SWT.ICON_INFORMATION | SWT.OK);
    }
}
