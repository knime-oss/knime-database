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
package org.knime.node.workflow.migration.action;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.node.workflow.migration.action.WorkflowMigrationWizard.PAGE_TITLE;
import static org.knime.node.workflow.migration.action.WorkflowMigrationWizard.PAGE_TITLE_IMAGE;

import java.io.File;

import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

/**
 * The successful completion page of the workflow migration wizard.
 *
 * @author Noemi Balassa
 */
class WorkflowMigrationSuccessPage extends WorkflowMigrationWizardPage {

    private static final String HTML_SUFFIX = ".html";

    private static final String[] EXTENSION_FILTER = {'*' + HTML_SUFFIX};

    private static final String PAGE_DESCRIPTION_FORMAT =
        "Workflow \"%s\" has been successfully migrated to the new nodes.";

    private static final int INPUT_LAYOUT_COLUMNS = 3;

    private static final int INPUT_LAYOUT_VERTICAL_SPACING = 9;

    private static String lastReportFileDirectory;

    private static void setLastReportFileDirectory(final String reportFileDirectory) {
        if (isBlank(requireNonNull(reportFileDirectory, "reportFileDirectory"))) {
            throw new IllegalArgumentException("reportFileDirectory must not be blank.");
        }
        lastReportFileDirectory = reportFileDirectory;
    }

    private Browser m_browser;

    private Button m_openReportButton;

    private Button m_openWorkflowButton;

    private Label m_pageDescriptionLabel;

    private Text m_reportFilePathText;

    private Button m_saveReportButton;

    private Button m_selectReportFilePathButton;

    /**
     * Constructs a {@link WorkflowMigrationSuccessPage}.
     */
    WorkflowMigrationSuccessPage() {
        super("WorkflowMigrationSuccessPage", PAGE_TITLE, PAGE_TITLE_IMAGE);
        setDescription("Choose whether to save the migration report.");
    }

    @Override
    public void createControl(final Composite parent) {
        final Composite container = new Composite(parent, SWT.NONE);
        container.setLayout(new GridLayout(1, false));
        m_pageDescriptionLabel = new Label(container, SWT.WRAP);
        // Report view
        final Browser browser = new Browser(container, SWT.NONE);
        final GridData browserLayoutData = new GridData(GridData.FILL_HORIZONTAL | GridData.FILL_VERTICAL);
        browser.setLayoutData(browserLayoutData);
        m_browser = browser;
        // Inputs
        final Group inputGroup = new Group(container, SWT.NONE);
        inputGroup.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
        final GridLayout inputLayout = new GridLayout();
        inputLayout.numColumns = INPUT_LAYOUT_COLUMNS;
        inputLayout.verticalSpacing = INPUT_LAYOUT_VERTICAL_SPACING;
        inputGroup.setLayout(inputLayout);
        // Save report
        final Button saveReportButton = new Button(inputGroup, SWT.CHECK);
        saveReportButton.setText("Save migration report to:");
        saveReportButton.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(final SelectionEvent event) {
                updatePage();
            }
        });
        m_saveReportButton = saveReportButton;
        final Text reportFilePathText = new Text(inputGroup, SWT.BORDER | SWT.SINGLE);
        reportFilePathText.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
        reportFilePathText.addModifyListener(event -> updatePage());
        m_reportFilePathText = reportFilePathText;
        final Button selectReportFilePathButton = new Button(inputGroup, SWT.PUSH);
        selectReportFilePathButton.setText("Browse...");
        selectReportFilePathButton.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(final SelectionEvent event) {
                browse();
            }
        });
        m_selectReportFilePathButton = selectReportFilePathButton;
        // Open report
        final Button openReportButton = new Button(inputGroup, SWT.CHECK);
        openReportButton.setText("Open the migration report after finish");
        final GridData openReportButtonLayoutData = new GridData(SWT.NONE);
        openReportButtonLayoutData.horizontalSpan = INPUT_LAYOUT_COLUMNS;
        openReportButton.setLayoutData(openReportButtonLayoutData);
        m_openReportButton = openReportButton;
        // Open workflow
        final Button openWorkflowButton = new Button(inputGroup, SWT.CHECK);
        openWorkflowButton.setText("Open the migrated workflow after finish");
        final GridData openWorkflowButtonLayoutData = new GridData(SWT.NONE);
        openWorkflowButtonLayoutData.horizontalSpan = INPUT_LAYOUT_COLUMNS;
        openWorkflowButton.setLayoutData(openWorkflowButtonLayoutData);
        openWorkflowButton.setSelection(true);
        m_openWorkflowButton = openWorkflowButton;
        // Initialize
        setPageComplete(false);
        setControl(container);
    }

    @Override
    public IWizardPage getNextPage() {
        return null;
    }

    @Override
    public IWizardPage getPreviousPage() {
        return null;
    }

    @Override
    public void setVisible(final boolean visible) {
        if (visible) {
            m_browser.setText(getWizard().getHtmlReport(true, false));
            m_pageDescriptionLabel
                .setText(String.format(PAGE_DESCRIPTION_FORMAT, getWizard().getSelectedFileStore().getName()));
            initializeReportFilePath();
            updatePage();
        } else {
            setPageComplete(false);
        }
        ((Composite)getControl()).layout();
        super.setVisible(visible);
    }

    /**
     * Gets the selected path for the file to save the report to.
     *
     * @return the selected path for the report file, or {@code null} if the report is not to be saved.
     */
    String getReportFilePath() {
        return m_saveReportButton.getSelection() ? m_reportFilePathText.getText() : null;
    }

    @Override
    boolean isCancellationSupported() {
        return false;
    }

    /**
     * Gets whether to open the saved report.
     *
     * @return {@code true} iff the migration report is to be opened after it is saved.
     * @see #getReportFilePath()
     */
    boolean isReportToBeOpened() {
        return m_openReportButton.getSelection();
    }

    /**
     * Gets whether to open the migrated workflow.
     *
     * @return {@code true} iff the migrated workflow is to be opened.
     */
    boolean isMigratedWorkflowToBeOpened() {
        return m_openWorkflowButton.getSelection();
    }

    @Override
    boolean nextPressed() {
        return true;
    }

    /**
     * Saves the settings of this workflow migration page.
     */
    void saveSettings() {
        setLastReportFileDirectory(new File(m_reportFilePathText.getText()).getParent());
    }

    private void browse() {
        final FileDialog dialog = new FileDialog(getShell(), SWT.SAVE);
        dialog.setFilterExtensions(EXTENSION_FILTER);
        dialog.setText("Specify the file to store the report in.");
        final Text reportFilePathText = m_reportFilePathText;
        final String reportFilePathString = reportFilePathText.getText();
        if (!isBlank(reportFilePathString)) {
            final IPath reportFilePath = new Path(reportFilePathString.trim());
            if (reportFilePath.segmentCount() > 1) {
                dialog.setFilterPath(reportFilePath.removeLastSegments(1).toOSString());
                dialog.setFileName(reportFilePath.lastSegment());
            }
        }
        final String filePathString = dialog.open();
        if (isBlank(filePathString)) {
            return;
        }
        reportFilePathText.setText(filePathString);
        setLastReportFileDirectory(new File(filePathString).getParent());
    }

    private void initializeReportFilePath() {
        final String fileName = getWizard().getMigratedFileStore().getName().concat(HTML_SUFFIX);
        File file = null;
        if (lastReportFileDirectory != null) {
            final File directory = new File(lastReportFileDirectory);
            if (directory.exists() && directory.isDirectory()) {
                file = new File(directory, fileName);
            }
        }
        if (file == null) {
            file = new File(System.getProperty("user.home"), fileName);
        }
        m_reportFilePathText.setText(file.getAbsolutePath());
    }

    private void updatePage() {
        final boolean enabled = m_saveReportButton.getSelection();
        final Text reportFilePathText = m_reportFilePathText;
        reportFilePathText.setEnabled(enabled);
        m_selectReportFilePathButton.setEnabled(enabled);
        m_openReportButton.setEnabled(enabled);
        String errorMessage = null;
        if (enabled) {
            final String reportFilePath = reportFilePathText.getText();
            if (isBlank(reportFilePath) || reportFilePath.endsWith(File.separator)) {
                errorMessage = "Please enter a destination file name.";
            }
        }
        setErrorMessage(errorMessage);
        setPageComplete(errorMessage == null);
    }

}
