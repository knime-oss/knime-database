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

import static org.knime.node.workflow.migration.action.WorkflowMigrationWizard.PAGE_TITLE;
import static org.knime.node.workflow.migration.action.WorkflowMigrationWizard.PAGE_TITLE_IMAGE;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.WorkflowSaveHelper;
import org.knime.core.util.ProgressMonitorAdapter;
import org.knime.node.workflow.migration.MigrationMessage;
import org.knime.node.workflow.migration.WorkflowMigrationManager;
import org.knime.node.workflow.migration.model.MigrationNodeConnection;

/**
 * The workflow analysis information and migration execution page of the workflow migration wizard.
 *
 * @author Noemi Balassa
 */
class WorkflowMigrationExecutionPage extends WorkflowMigrationWizardPage {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(WorkflowMigrationExecutionPage.class);

    private static final double PROGRESS_FIFTY_PERCENT = 0.5;

    private static final int TOTAL_WORK = 2;

    private Browser m_browser;

    /**
     * Constructs a {@link WorkflowMigrationExecutionPage}.
     */
    WorkflowMigrationExecutionPage() {
        super("WorkflowMigrationStartPage", PAGE_TITLE, PAGE_TITLE_IMAGE);
        setDescription("Inspect the potential problems.");
    }

    @Override
    public void createControl(final Composite parent) {
        final Composite container = new Composite(parent, SWT.NONE);
        container.setLayout(new GridLayout(1, false));
        final Browser browser = new Browser(container, SWT.NONE);
        final GridData browserLayoutData = new GridData(GridData.FILL_HORIZONTAL | GridData.FILL_VERTICAL);
        browser.setLayoutData(browserLayoutData);
        m_browser = browser;
        setControl(container);
    }

    @Override
    public void setVisible(final boolean visible) {
        setErrorMessage(null);
        if (visible) {
            m_browser.setText(getWizard().getHtmlReport(false, false));
        }
        super.setVisible(visible);
    }

    @Override
    boolean nextPressed() {
        try {
            try {
                getContainer().run(true, true, this::migrateWorkflow);
            } catch (final InvocationTargetException invocationException) {
                final Throwable cause = invocationException.getCause();
                throw cause == null ? invocationException : cause;
            }
        } catch (final Throwable throwable) {
            LOGGER.error(throwable.getMessage(), throwable);
            setErrorMessage("An error occurred. Please see the log for the details.");
            return false;
        }
        return true;
    }

    private void migrateWorkflow(final IProgressMonitor monitor)
        throws InterruptedException, InvocationTargetException {
        monitor.beginTask("Migrating the workflow", TOTAL_WORK);
        final WorkflowMigrationWizard wizard = getWizard();
        try {
            final WorkflowMigrationManager workflowMigrationManager = wizard.getWorkflowMigrationManager();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor(new ProgressMonitorAdapter(monitor));
            final List<MigrationMessage<MigrationNodeConnection>> connectionMessages =
                workflowMigrationManager.migrate(new ExecutionMonitor(new ProgressMonitorAdapter(monitor)));
            executionMonitor.setProgress(PROGRESS_FIFTY_PERCENT);
            monitor.subTask("Savinging the migrated workflow.");
            workflowMigrationManager.getWorkflow().getWorkflowManager().save(
                wizard.getMigratedFileStore().toLocalFile(), new WorkflowSaveHelper(false, false), executionMonitor);
            wizard.resetAfterSuccessfulMigration(connectionMessages);
        } catch (final Error | RuntimeException error) {
            throw error;
        } catch (final Exception exception) {
            throw new InvocationTargetException(exception);
        }
    }

}
