/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */
package org.knime.workflow.migration;

import static org.knime.core.ui.util.SWTUtilities.getActiveShell;

import java.io.File;
import java.net.URI;
import java.util.Optional;

import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.PreferencesUtil;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.workbench.core.WorkflowMigrationSettings;
import org.knime.workbench.editor2.WorkflowEditor;
import org.knime.workbench.editor2.WorkflowEditorEventListener;
import org.knime.workbench.editor2.WorkflowEditorEventListener.MessageDefinition.MessageButton;
import org.knime.workbench.editor2.viewport.MessageAppearance;
import org.knime.workbench.explorer.filesystem.AbstractExplorerFileStore;
import org.knime.workbench.explorer.filesystem.ExplorerFileSystem;
import org.knime.workbench.explorer.filesystem.LocalExplorerFileStore;
import org.knime.workflow.migration.wizard.WorkflowMigrationWizardDialog;

/**
 * Workflow editor event listener that analyzes the workflow and offers to migrate if there are matching rules.
 *
 * @author Noemi Balassa
 */
public class MigrationWorkflowEditorEventListener implements WorkflowEditorEventListener {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(MigrationWorkflowEditorEventListener.class);

    private static AbstractExplorerFileStore getFileStore(final URI uri) {
        if ("file".equals(uri.getScheme())) {
            return ExplorerFileSystem.INSTANCE.fromLocalFile(new File(uri));
        } else if (ExplorerFileSystem.SCHEME.equals(uri.getScheme())) {
            return ExplorerFileSystem.INSTANCE.getStore(uri);
        } else {
            return null;
        }
    }

    @Override
    public void editorClosed(final WorkflowEditorEvent event) {
    }

    @Override
    public void workflowLoaded(final ActiveWorkflowEditorEvent event) {
        if (!WorkflowMigrationSettings.isNotificationEnabled()) {
            return;
        }
        try {
            final WorkflowEditor workflowEditor = event.getWorkflowEditor();
            final Optional<WorkflowManager> workflowManager = workflowEditor.getWorkflowManager();
            if (workflowManager.isPresent() && !workflowEditor.isTempRemoteWorkflowEditor()
                && getFileStore(workflowEditor.getWorkflowURI()) instanceof LocalExplorerFileStore) {
                if (new WorkflowMigrationManager(workflowEditor.getWorkflowManager().get()).hasMatchingRule()) {
                    event.addMessage(new MessageDefinition(
                        "This workflow contains outdated nodes. Would you like to create a copy with their up-to-date"
                            + " counterparts?",
                        true, MessageAppearance.INFO, new MessageButton("Migrate workflow...", () -> {
                            // The file store has to be obtained again here, because an operation, e.g. Save As,
                            // may have changed it since the message had been displayed.
                            new WorkflowMigrationWizardDialog(getActiveShell(),
                                getFileStore(workflowEditor.getWorkflowURI())).open();
                        }), new MessageButton("Disable this message", () ->  {
                            final PreferenceDialog dialog = PreferencesUtil.createPreferenceDialogOn(
                                PlatformUI.getWorkbench().getDisplay().getActiveShell(),
                                "org.knime.workbench.ui.preferences.database",
                                new String[] {"org.knime.workbench.ui.preferences.database",
                                    "org.knime.database.ui.eclipse.DBPreferencePage"}, null);
                            dialog.open();
                        })));
                }
            }
        } catch (final Throwable throwable) {
            LOGGER.error(throwable.getMessage(), throwable);
        }
    }

    @Override
    public void workflowSaved(final ActiveWorkflowEditorEvent event) {
    }

}
