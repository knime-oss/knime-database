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
package org.knime.workflow.migration.wizard;

import static java.util.Collections.emptySet;
import static java.util.Collections.singletonList;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.eclipse.ui.PlatformUI.getWorkbench;
import static org.knime.workbench.explorer.ExplorerMountTable.getAllVisibleLocalMountIDs;
import static org.knime.workbench.explorer.filesystem.ExplorerFileSystem.validateFilename;
import static org.knime.workbench.explorer.filesystem.ExplorerFileSystemUtils.hasOpenWorkflows;
import static org.knime.workflow.migration.wizard.WorkflowMigrationWizard.PAGE_TITLE;
import static org.knime.workflow.migration.wizard.WorkflowMigrationWizard.PAGE_TITLE_IMAGE;

import java.lang.reflect.InvocationTargetException;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.window.Window;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.WorkflowLoadHelper;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.core.node.workflow.WorkflowPersistor.WorkflowLoadResult;
import org.knime.core.node.workflow.contextv2.LocalLocationInfo;
import org.knime.core.node.workflow.contextv2.WorkflowContextV2;
import org.knime.core.util.ProgressMonitorAdapter;
import org.knime.workbench.explorer.dialogs.SpaceResourceSelectionDialog;
import org.knime.workbench.explorer.dialogs.Validator;
import org.knime.workbench.explorer.filesystem.AbstractExplorerFileInfo;
import org.knime.workbench.explorer.filesystem.AbstractExplorerFileStore;
import org.knime.workbench.explorer.filesystem.LocalExplorerFileStore;
import org.knime.workbench.explorer.view.ContentObject;
import org.knime.workbench.explorer.view.dialogs.OverwriteRenameDialog;
import org.knime.workflow.migration.WorkflowMigrationManager;

/**
 * The start page of the workflow migration wizard.
 *
 * @author Noemi Balassa
 */
class WorkflowMigrationStartPage extends WorkflowMigrationWizardPage {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(WorkflowMigrationStartPage.class);

    private static final int TOTAL_WORK = 3;

    private static final int WORKFLOW_LAYOUT_COLUMNS = 3;

    private static final int WORKFLOW_LAYOUT_VERTICAL_SPACING = 9;

    /**
     * Returns whether an abstract file store is a workflow.
     *
     * @param fileStore the abstract file store to test.
     * @return {@code true} iff the abstract file store is a workflow.
     */
    private static boolean isWorkflow(final AbstractExplorerFileStore fileStore) {
        if (fileStore == null) {
            return false;
        }
        final AbstractExplorerFileInfo fileInfo = fileStore.fetchInfo();
        return fileInfo.exists() && fileInfo.isWorkflow();
    }

    private Text m_migratedWorkflowParentText;

    private String m_migratedFileStoreName;

    private Text m_migratedWorkflowText;

    private Text m_selectedWorkflowText;

    /**
     * Constructs a {@link WorkflowMigrationStartPage}.
     */
    WorkflowMigrationStartPage() {
        super("WorkflowMigrationStartPage", PAGE_TITLE, PAGE_TITLE_IMAGE);
        setDescription("Select the workflow to migrate.");
    }

    @Override
    public void createControl(final Composite parent) {
        final Composite container = new Composite(parent, SWT.NONE);
        container.setLayout(new GridLayout(1, false));
        final Label pageDescriptionLabel = new Label(container, SWT.WRAP);
        pageDescriptionLabel.setLayoutData(new GridData(GridData.GRAB_HORIZONTAL));
        pageDescriptionLabel.setText("This wizard guides you through the process of migrating your KNIME workflow from"
            + " deprecated nodes to their replacements. Select the workflow you want to migrate and specify the name of"
            + " the migrated workflow. In the next step KNIME will check your workflow for potential problems.");
        final Label workflowMutationLabel = new Label(container, SWT.WRAP);
        workflowMutationLabel.setLayoutData(new GridData(GridData.GRAB_HORIZONTAL));
        workflowMutationLabel.setText("The original workflow is never modified in the process.");
        final Label previewNoticeLabel = new Label(container, SWT.WRAP);
        previewNoticeLabel.setForeground(Display.getCurrent().getSystemColor(SWT.COLOR_RED));
        previewNoticeLabel.setLayoutData(new GridData(GridData.GRAB_HORIZONTAL));
        previewNoticeLabel.setText("The workflow migration tool is still in preview. We will continue to add new and"
            + " revise existing functionality. You are welcome to give it a try and discuss any suggestions or problems"
            + " on the KNIME forum at https://forum.knime.com.");
        final Group workflowGroup = new Group(container, SWT.NONE);
        workflowGroup.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
        final GridLayout workflowLayout = new GridLayout();
        workflowLayout.numColumns = WORKFLOW_LAYOUT_COLUMNS;
        workflowLayout.verticalSpacing = WORKFLOW_LAYOUT_VERTICAL_SPACING;
        workflowGroup.setLayout(workflowLayout);
        // Selected workflow
        final Label selectedWorkflowLabel = new Label(workflowGroup, SWT.NONE);
        selectedWorkflowLabel.setText("Select workflow to migrate:");
        final Text selectedWorkflowText = new Text(workflowGroup, SWT.BORDER | SWT.READ_ONLY | SWT.SINGLE);
        selectedWorkflowText.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
        m_selectedWorkflowText = selectedWorkflowText;
        final Button selectWorkflowButton = new Button(workflowGroup, SWT.PUSH);
        selectWorkflowButton.setText("Select...");
        selectWorkflowButton.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(final SelectionEvent event) {
                selectWorkflow();
            }
        });
        // Migrated workflow parent
        final Label migratedWorkflowParentLabel = new Label(workflowGroup, SWT.NONE);
        migratedWorkflowParentLabel.setText("Destination workflow path:");
        final Text migratedWorkflowParentText = new Text(workflowGroup, SWT.READ_ONLY | SWT.SINGLE);
        final GridData migratedWorkflowParentTextLayoutData = new GridData(GridData.FILL_HORIZONTAL);
        migratedWorkflowParentTextLayoutData.horizontalSpan = 2;
        migratedWorkflowParentText.setLayoutData(migratedWorkflowParentTextLayoutData);
        m_migratedWorkflowParentText = migratedWorkflowParentText;
        // Migrated workflow
        final Label migratedWorkflowLabel = new Label(workflowGroup, SWT.NONE);
        migratedWorkflowLabel.setText("Destination workflow name:");
        final Text migratedWorkflowText = new Text(workflowGroup, SWT.BORDER | SWT.SINGLE);
        final GridData migratedWorkflowTextLayoutData = new GridData(GridData.FILL_HORIZONTAL);
        migratedWorkflowTextLayoutData.horizontalSpan = 2;
        migratedWorkflowText.setLayoutData(migratedWorkflowTextLayoutData);
        migratedWorkflowText.addModifyListener(event -> updatePage());
        m_migratedWorkflowText = migratedWorkflowText;
        updateSelectedFileStore();
        setControl(container);
    }

    @Override
    public IWizardPage getPreviousPage() {
        return null;
    }

    @Override
    public void setVisible(final boolean visible) {
        updateSelectedFileStore();
        super.setVisible(visible);
    }

    @Override
    boolean nextPressed() {
        boolean error = false;
        final WorkflowMigrationWizard wizard = getWizard();
        try {
            if (hasOpenWorkflows(singletonList(wizard.getSelectedFileStore()))
                && !getWorkbench().saveAllEditors(true)) {
                return false;
            }
            m_migratedFileStoreName = m_migratedWorkflowText.getText().trim();
            getContainer().run(true, true, this::analyzeWorkflow);
        } catch (InterruptedException | InvocationTargetException exception) {
            LOGGER.error(exception.getMessage(), exception);
            setErrorMessage("An error occurred. Please see the log for the details.");
            error = true;
        }
        if (wizard.getWorkflowMigrationManager().getMatchedNodes().isEmpty()) {
            setErrorMessage("There are no migratable nodes in the selected workflow.");
            error = true;
        }
        if (error) {
            wizard.reset();
            // The Next button is not disabled on purpose.
            return false;
        }
        return true;
    }

    private void analyzeWorkflow(final IProgressMonitor monitor)
        throws InterruptedException, InvocationTargetException {
        monitor.beginTask("Analyzing the workflow", TOTAL_WORK);
        final WorkflowMigrationWizard wizard = getWizard();
        final AbstractExplorerFileStore selectedFileStore = wizard.getSelectedFileStore();
        if (selectedFileStore == null) {
            throw new IllegalStateException("No workflow is selected.");
        }
        if (!(selectedFileStore instanceof LocalExplorerFileStore)) {
            throw new IllegalStateException("Only local workflows can be migrated.");
        }
        final String migratedFileStoreName = m_migratedFileStoreName;
        if (isBlank(migratedFileStoreName)) {
            throw new IllegalStateException("The name of the migrated workflow must not be blank.");
        }
        final LocalExplorerFileStore localSelectedFileStore = (LocalExplorerFileStore)selectedFileStore;
        final LocalExplorerFileStore migratedFileStore =
            localSelectedFileStore.getParent().getChild(migratedFileStoreName);
        try {
            monitor.subTask("Copying '" + selectedFileStore.getName() + "' to '" + migratedFileStoreName + "'.");
            localSelectedFileStore.copy(migratedFileStore, 0, monitor);
            // Make sure the file store is deleted if the setter throws an exception.
            try {
                wizard.setMigratedFileStore(migratedFileStore);
            } catch (Error | RuntimeException error) {
                try {
                    migratedFileStore.delete(EFS.NONE, null);
                } catch (Error | CoreException | RuntimeException deleteError) {
                    LOGGER.error(deleteError.getMessage(), deleteError);
                    error.addSuppressed(deleteError);
                }
                throw error;
            }
            try {
                monitor.worked(1);
                if (monitor.isCanceled()) {
                    wizard.reset();
                    return;
                }
                monitor.subTask("Loading the workflow.");

                final var workflowDirectory = migratedFileStore.toLocalFile();
                final var mpRoot = migratedFileStore.getContentProvider().getFileStore("/").toLocalFile().toPath();
                final var locationInfo = migratedFileStore.locationInfo().orElse(null);
                final WorkflowContextV2 workflowContext = WorkflowContextV2.builder()
                        .withAnalyticsPlatformExecutor(exec -> exec
                            .withCurrentUserAsUserId()
                            .withLocalWorkflowPath(workflowDirectory.toPath())
                            .withMountpoint(migratedFileStore.toURI().getAuthority(), mpRoot))
                        .withLocation(locationInfo == null ? LocalLocationInfo.getInstance(null) : locationInfo)
                        .build();
                final WorkflowLoadHelper loadHelper = new WorkflowLoadHelper(false, workflowContext);
                final WorkflowLoadResult loadResult =
                    WorkflowManager.loadProject(workflowDirectory, new ExecutionMonitor(), loadHelper);
                final WorkflowManager workflowManager = loadResult.getWorkflowManager();
                LOGGER.debug("Workflow: " + workflowManager.getName());
                final WorkflowMigrationManager workflowMigrationManager = new WorkflowMigrationManager(workflowManager);
                wizard.setWorkflowMigrationManager(workflowMigrationManager);
                LOGGER.debug("Nodes:\n" + workflowMigrationManager.listNodesAndConnections());
                monitor.worked(1);
                if (monitor.isCanceled()) {
                    wizard.reset();
                    return;
                }
                monitor.subTask("Analyzing the workflow.");
                workflowMigrationManager.analyze(new ExecutionMonitor(new ProgressMonitorAdapter(monitor)));
                monitor.worked(1);
            } catch (Error | Exception error) {
                wizard.reset();
                throw error;
            }
        } catch (final Error | RuntimeException error) {
            throw error;
        } catch (final Exception exception) {
            throw new InvocationTargetException(exception);
        }
    }

    private void selectWorkflow() {
        final WorkflowMigrationWizard wizard = getWizard();
        final ContentObject initialSelection = ContentObject.forFile(wizard.getSelectedFileStore());
        final SpaceResourceSelectionDialog dialog = new SpaceResourceSelectionDialog(getShell(),
            getAllVisibleLocalMountIDs().toArray(new String[0]), initialSelection);
        dialog.setTitle("Workflow Selection");
        dialog.setHeader("Migration workflow selection.");
        dialog.setDescription("Please select the workflow to migrate.");
        dialog.setValidator(new Validator() {
            @Override
            public String validateSelectionValue(final AbstractExplorerFileStore selection, final String currentName) {
                return isWorkflow(selection) ? null : "Please select a workflow.";
            }
        });
        if (dialog.open() != Window.OK) {
            return;
        }
        final AbstractExplorerFileStore selectedFileStore = dialog.getSelection();
        if (selectedFileStore == null) {
            return;
        }
        wizard.setSelectedFileStore(selectedFileStore);
        updateSelectedFileStore();
    }

    private void updatePage() {
        String errorMessage = null;
        final AbstractExplorerFileStore selectedFileStore = getWizard().getSelectedFileStore();
        if (selectedFileStore == null) {
            errorMessage = "Please select a workflow to migrate.";
        } else {
            final String migratedWorkflow = m_migratedWorkflowText.getText();
            if (isBlank(migratedWorkflow)) {
                errorMessage = "Please enter a name for the migrated workflow.";
            } else {
                errorMessage = validateFilename(migratedWorkflow);
                if (errorMessage == null) {
                    if (selectedFileStore.getParent().getChild(migratedWorkflow.trim()).fetchInfo().exists()) {
                        errorMessage = "A workflow with the provided name already exists.";
                    }
                }
            }
        }
        setErrorMessage(errorMessage);
        setPageComplete(errorMessage == null);
    }

    private void updateSelectedFileStore() {
        final AbstractExplorerFileStore selectedFileStore = getWizard().getSelectedFileStore();
        if (selectedFileStore != null) {
            m_selectedWorkflowText.setText(selectedFileStore.getMountIDWithFullPath());
            final AbstractExplorerFileStore parentFileStore = selectedFileStore.getParent();
            String parentPath = parentFileStore.getMountIDWithFullPath();
            if (!parentPath.endsWith("/")) {
                parentPath = parentPath.concat("/");
            }
            m_migratedWorkflowParentText.setText(parentPath);
            m_migratedWorkflowText.setText(OverwriteRenameDialog
                .getAlternativeName(parentFileStore.getChild(selectedFileStore.getName() + " (migrated)"), emptySet()));
        } else {
            m_selectedWorkflowText.setText("");
            m_migratedWorkflowParentText.setText("");
            m_migratedWorkflowText.setText("");
        }
        updatePage();
    }

}
