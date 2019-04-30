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
import static org.eclipse.ui.PlatformUI.getWorkbench;
import static org.knime.workbench.explorer.filesystem.ExplorerFileSystemUtils.unlockWorkflow;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.ide.IDE;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.NodeID.NodeIDSuffix;
import org.knime.core.node.workflow.WorkflowPersistor;
import org.knime.node.workflow.migration.MigrationMessage;
import org.knime.node.workflow.migration.MigrationMessage.Severity;
import org.knime.node.workflow.migration.WorkflowMigrationManager;
import org.knime.node.workflow.migration.model.MigrationNode;
import org.knime.node.workflow.migration.model.MigrationNodeConnection;
import org.knime.node.workflow.migration.model.MigrationNodePort;
import org.knime.workbench.core.util.ImageRepository;
import org.knime.workbench.core.util.ImageRepository.SharedImages;
import org.knime.workbench.explorer.filesystem.AbstractExplorerFileStore;
import org.knime.workbench.explorer.filesystem.LocalExplorerFileStore;

/**
 * A wizard for setting up and executing a workflow migration.
 *
 * @author Noemi Balassa
 */
class WorkflowMigrationWizard extends Wizard {

    /**
     * The title of workflow migration pages.
     */
    static final String PAGE_TITLE = "Migrate KNIME workflow";

    /**
     * The title image of workflow migration pages.
     */
    static final ImageDescriptor PAGE_TITLE_IMAGE = ImageRepository.getImageDescriptor(SharedImages.NewKnimeBig);

    private static final String HTML_CONTENT_END = // Forced line break.
        "        </table>\n" // Forced line break.
            + "    </body>\n" // Forced line break.
            + "</html>\n";

    private static final String HTML_CONTENT_FROM_START_TO_TITLE =
        "<!DOCTYPE HTML PUBLIC \"-//W3C//DTD HTML 4.01 Transitional//EN\" \"http://www.w3.org/TR/html4/loose.dtd\">\n"
            + "<html>\n" // Forced line break.
            + "    <head>\n" // Forced line break.
            + "        <title>";

    private static final String HTML_CONTENT_FROM_TITLE_TO_BODY = // Forced line break.
        " - Migration Summary</title>\n" // Forced line break.
            + "        <meta http-equiv=\"Content-Type\" content=\"text/html;charset=UTF-8\">\n" // Forced line break.
            + "        <style type=\"text/css\">\n" // Forced line break.
            + "            html, body, table, tr, td {\n" // Forced line break.
            + "                font-family:Roboto, sans-serif;\n" // Forced line break.
            + "                font-size:12px;\n" // Forced line break.
            + "            }\n" // Forced line break.
            + "\n" // Forced line break.
            + "            table {\n" // Forced line break.
            + "                width:100%;\n" // Forced line break.
            + "            }\n" // Forced line break.
            + "\n" // Forced line break.
            + "            th {\n" // Forced line break.
            + "                text-align:left;\n" // Forced line break.
            + "                font-size:14px;\n" // Forced line break.
            + "                font-weight:bold;\n" // Forced line break.
            + "            }\n" // Forced line break.
            + "\n" // Forced line break.
            + "            th:nth-child(1) {\n" // Forced line break.
            + "                width:16px;\n" // Forced line break.
            + "            }\n" // Forced line break.
            + "\n" // Forced line break.
            + "            tr:nth-child(even) {\n" // Forced line break.
            + "                background-color:#F0F0F0;\n" // Forced line break.
            + "            }\n" // Forced line break.
            + "\n" // Forced line break.
            + "            td:nth-child(1) {\n" // Forced line break.
            + "                width:16px;\n" // Forced line break.
            + "            }\n" // Forced line break.
            + "        </style>\n" // Forced line break.
            + "    </head>\n" // Forced line break.
            + "    <body>\n";

    private static final String HTML_DESCRIPTION_CONTENT_START =
        "        <p><strong>Original workflow:</strong><br><code>";

    private static final String HTML_DESCRIPTION_CONTENT_MIDDLE =
        "</code></p>\n        <p><strong>Migrated workflow:</strong><br><code>";

    private static final String HTML_DESCRIPTION_CONTENT_END = "</code></p>\n";

    private static final String HTML_TABLE_CONTENT_FROM_START_TO_ID_HEADER = // Forced line break.
        "        <table>\n" // Forced line break.
            + "            <tr>\n" // Forced line break.
            + "                <th>&nbsp;</th>\n" // Forced line break.
            + "                <th>";

    private static final String HTML_TABLE_HEADER_ORIGINAL_AND_NEW_ID = // Forced line break.
        "Original<br>#ID (port)</th>\n" // Forced line break.
            + "                <th>Migrated<br>#ID";

    private static final String HTML_TABLE_HEADER_ORIGINAL_ID_ONLY = "#ID";

    private static final String HTML_TABLE_CONTENT_FROM_ID_HEADER_TO_NAME_HEADER = // Forced line break.
        "</th>\n" // Forced line break.
            + "                <th>";

    private static final String HTML_TABLE_HEADER_NAME = "Name";

    private static final String HTML_TABLE_HEADER_ORIGINAL_NAME = "Original Name";

    private static final String HTML_TABLE_CONTENT_FROM_NAME_HEADER_TO_END_OF_HEADER = // Forced line break.
        "</th>\n" // Forced line break.
            + "                <th>Message</th>\n" // Forced line break.
            + "            </tr>\n";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(WorkflowMigrationWizard.class);

    private static final AutoCloseable NOP_AUTO_CLOSEABLE = () -> {
    };

    private static final Comparator<MigrationMessage<?>> WARNINGS_FIRST_COMPARATOR = (firstMessage, secondMessage) -> {
        final boolean firstWarning = firstMessage.getSeverity() == Severity.WARNING;
        final boolean secondWarning = secondMessage.getSeverity() == Severity.WARNING;
        return firstWarning ? secondWarning ? 0 : -1 : secondWarning ? 1 : 0;
    };

    private static String getImageAlternate(final MigrationMessage.Severity severity) {
        final String alternate;
        switch (requireNonNull(severity, "severity")) {
            case INFORMATION:
                alternate = "Info";
                break;
            case WARNING:
                alternate = "Warning";
                break;
            default:
                throw new UnsupportedOperationException("Unsupported severtiy: " + severity);
        }
        return alternate;
    }

    private static String getImageSource(final MigrationMessage.Severity severity) {
        final String source;
        switch (requireNonNull(severity, "severity")) {
            case INFORMATION:
                source = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAACXBIWXMAAAsSAAALEgHS3X7"
                    + "8AAAA1UlEQVQ4jaWT4Q2CQAyFP4n/YQRGYARHcARHYINeN2AER3ADGcERGAEmwFR75gCJidekCbSvr+29u8M8z+RYkVUNHNc"
                    + "BVa2BAJyB0sMTcLO4iAwpfrGCqjZAD4xOEsGRtAJOIvKINUVSXHuxdWpE5Arczf278Vzv2CWBd7DOrYiM69U81ibTvc1WMA8"
                    + "hjCGES/zfc8MYNubTCcpk57jWbL4aZkgON1/GlGDy0/5ltWM3BC+dVbXaI/BccOyGIOrcfSPxWOeYjwrZF2nzmLKu8j+WJyP"
                    + "wBMtHglEHqCkJAAAAAElFTkSuQmCC";
                break;
            case WARNING:
                source = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAACXBIWXMAAAsSAAALEgHS3X7"
                    + "8AAAAuUlEQVQ4jaWTjQ2CMBCFHyygG+AIOgErOAobXN8GbKYj6AZuUNPmUOj1R8NLLoG+3vWlH3Tee+xRX+sl6UIZY6ViApJ"
                    + "HAA99PYnIy2xqJJgBHLRm46qyCUieAdyS5YuI3H9NkDsxt2YHkLwCGMOziHSh1BrVqw8onVTyNgMU2WDavhpSrJ8Bim0yLVa"
                    + "T7jUJFmwtbbBGjAVsLUWsS4LsxSUUUsWefo3tT0WsnXMufO+1m6/pue93BvAGcS9B2Ew/o/oAAAAASUVORK5CYII=";
                break;
            default:
                throw new UnsupportedOperationException("Unsupported severtiy: " + severity);
        }
        return source;
    }

    private static String trim(final String string) {
        return string == null ? null : string.trim();
    }

    private List<MigrationMessage<MigrationNodeConnection>> m_connectionMessages;

    private Set<MigrationNode> m_matchedNodes;

    private LocalExplorerFileStore m_migratedFileStore;

    private AbstractExplorerFileStore m_selectedFileStore;

    private WorkflowMigrationManager m_workflowMigrationManager;

    private boolean m_successful;

    private final WorkflowMigrationSuccessPage m_successPage;

    /**
     * Constructs a {@link WorkflowMigrationWizard}.
     *
     * @param selectedFileStore the initially selected workflow. Optional.
     */
    WorkflowMigrationWizard(final AbstractExplorerFileStore selectedFileStore) {
        setNeedsProgressMonitor(true);
        setWindowTitle("Migrate");
        m_selectedFileStore = selectedFileStore;
        m_successPage = new WorkflowMigrationSuccessPage();
    }

    @Override
    public void addPages() {
        addPage(new WorkflowMigrationStartPage());
        addPage(new WorkflowMigrationExecutionPage());
        addPage(m_successPage);
    }

    @Override
    public boolean performCancel() {
        final IWizardPage currentPage = getContainer().getCurrentPage();
        if (currentPage instanceof WorkflowMigrationWizardPage
            && !((WorkflowMigrationWizardPage)currentPage).isCancellationSupported()) {
            return false;
        }
        reset();
        return true;
    }

    @Override
    public boolean performFinish() {
        final boolean accept = saveAndOpenResults();
        if (accept) {
            reset();
        }
        return accept;
    }

    /**
     * Gets the HTML report that contains the messages of the matched workflow migration nodes.
     *
     * @param includingMigrated the indicator of whether to include migrated node IDs and node types in the HTML report.
     * @param includingDescripton the indicator of whether to include descriptive data about the whole migration
     *            operation in the HTML report.
     * @return an HTML string.
     */
    String getHtmlReport(final boolean includingMigrated, final boolean includingDescripton) {
        Set<MigrationNode> matchedNodes = m_matchedNodes;
        if (matchedNodes == null) {
            final WorkflowMigrationManager workflowMigrationManager = m_workflowMigrationManager;
            if (workflowMigrationManager == null) {
                throw new IllegalStateException("The manager of the workflow to be migrated has not been set.");
            }
            matchedNodes = workflowMigrationManager.getMatchedNodes();
            m_matchedNodes = matchedNodes;
        }
        final AbstractExplorerFileStore migratedFileStore = m_migratedFileStore;
        final StringBuilder report = new StringBuilder(HTML_CONTENT_FROM_START_TO_TITLE)
            .append(migratedFileStore.getName()).append(HTML_CONTENT_FROM_TITLE_TO_BODY);
        if (includingDescripton) {
            report.append(HTML_DESCRIPTION_CONTENT_START).append(m_selectedFileStore.getMountIDWithFullPath())
                .append(HTML_DESCRIPTION_CONTENT_MIDDLE).append(migratedFileStore.getMountIDWithFullPath())
                .append(HTML_DESCRIPTION_CONTENT_END);
        }
        report.append(HTML_TABLE_CONTENT_FROM_START_TO_ID_HEADER)
            .append(includingMigrated ? HTML_TABLE_HEADER_ORIGINAL_AND_NEW_ID : HTML_TABLE_HEADER_ORIGINAL_ID_ONLY)
            .append(HTML_TABLE_CONTENT_FROM_ID_HEADER_TO_NAME_HEADER)
            .append(includingMigrated ? HTML_TABLE_HEADER_ORIGINAL_NAME : HTML_TABLE_HEADER_NAME)
            .append(HTML_TABLE_CONTENT_FROM_NAME_HEADER_TO_END_OF_HEADER);
        final List<MigrationMessage<MigrationNodeConnection>> connectionMessages = m_connectionMessages;
        if (connectionMessages != null) {
            final List<MigrationMessage<MigrationNodeConnection>> sortedConnectionMessages =
                new ArrayList<>(connectionMessages);
            sortedConnectionMessages.sort(WARNINGS_FIRST_COMPARATOR);
            for (final MigrationMessage<MigrationNodeConnection> connectionMessage : sortedConnectionMessages) {
                final MigrationNodeConnection connection = connectionMessage.getRelatedElement();
                final MigrationNodePort sourcePort = connection.getSourcePort();
                final MigrationNodePort destinationPort = connection.getDestinationPort();
                final MigrationNode sourceNode = sourcePort.getMigrationNode();
                final MigrationNode destinationNode = destinationPort.getMigrationNode();
                final MigrationMessage.Severity severity = connectionMessage.getSeverity();
                final String alternate = getImageAlternate(severity);
                final String source = getImageSource(severity);
                final NodeIDSuffix originalSourceNodeIdSuffix = sourceNode.getOriginalAbsoluteNodeIdSuffix();
                final NodeIDSuffix originalDestinationNodeIdSuffix = destinationNode.getOriginalAbsoluteNodeIdSuffix();
                report // Forced line break.
                    .append("            <tr>\n") // Forced line break.
                    .append("                <td><img alt=\"").append(alternate).append("\" src=\"").append(source)
                    .append("\"></td>\n") // Forced line break.
                    .append("                <td>").append(originalSourceNodeIdSuffix).append(" (")
                    .append(sourcePort.getIndex()).append(")<br>").append(originalDestinationNodeIdSuffix).append(" (")
                    .append(destinationPort.getIndex()).append(")</td>\n");
                if (includingMigrated) {
                    report // Forced line break.
                        .append("                <td>").append(sourceNode.isNew() // Forced line break.
                            ? sourceNode.getNewAbsoluteNodeIdSuffix() : originalSourceNodeIdSuffix)
                        .append("<br>").append(destinationNode.isNew() // Forced line break.
                            ? destinationNode.getNewAbsoluteNodeIdSuffix() : originalDestinationNodeIdSuffix)
                        .append("</td>\n");
                }
                report // Forced line break.
                    .append("                <td>").append(sourceNode.getOriginalNodeName()).append("<br>")
                    .append(destinationNode.getOriginalNodeName()).append("</td>\n") // Forced line break.
                    .append("                <td>").append(connectionMessage.getText()).append("</td>\n")
                    .append("            </tr>\n");
            }
        }
        final List<MigrationMessage<MigrationNode>> messages = new ArrayList<>();
        for (final MigrationNode node : matchedNodes) {
            messages.addAll(node.getMessages());
        }
        messages.sort(WARNINGS_FIRST_COMPARATOR);
        for (final MigrationMessage<MigrationNode> message : messages) {
            final MigrationNode node = message.getRelatedElement();
            final NodeIDSuffix originalNodeIdSuffix = node.getOriginalAbsoluteNodeIdSuffix();
            final String nodeName = node.getOriginalNodeName();
            final MigrationMessage.Severity severity = message.getSeverity();
            final String alternate = getImageAlternate(severity);
            final String source = getImageSource(severity);
            report // Forced line break.
                .append("            <tr>\n") // Forced line break.
                .append("                <td><img alt=\"").append(alternate).append("\" src=\"").append(source)
                .append("\"></td>\n") // Forced line break.
                .append("                <td>").append(originalNodeIdSuffix).append("</td>\n");
            if (includingMigrated) {
                report // Forced line break.
                    .append("                <td>")
                    .append(node.isNew() ? node.getNewAbsoluteNodeIdSuffix() : originalNodeIdSuffix).append("</td>\n");
            }
            report // Forced line break.
                .append("                <td>").append(nodeName).append("</td>\n") // Forced line break.
                .append("                <td>").append(message.getText()).append("</td>\n") // Forced line break.
                .append("            </tr>\n");
        }
        return report.append(HTML_CONTENT_END).toString();
    }

    /**
     * Gets the file store of the migrated workflow.
     *
     * @return a {@link LocalExplorerFileStore} object.
     */
    LocalExplorerFileStore getMigratedFileStore() {
        return m_migratedFileStore;
    }

    /**
     * Gets the currently selected workflow.
     *
     * @return a {@link AbstractExplorerFileStore} object or {@code null}.
     */
    AbstractExplorerFileStore getSelectedFileStore() {
        return m_selectedFileStore;
    }

    /**
     * Gets the manager of the workflow being migrated.
     *
     * @return a {@link WorkflowMigrationManager} object.
     */
    WorkflowMigrationManager getWorkflowMigrationManager() {
        return m_workflowMigrationManager;
    }

    /**
     * Resets this workflow migration wizard, discarding and/or deleting any partial results and the resources
     * associated with them.
     */
    void reset() {
        resetWorkflow(true);
        m_connectionMessages = null;
        m_matchedNodes = null;
    }

    /**
     * Resets this workflow migration wizard, discarding and/or deleting any partial results and the resources
     * associated with them.
     *
     * @param connectionMessages the list of connection migration messages to store.
     * @throws NullPointerException if {@code connectionMessages} is {@code null}.
     */
    void resetAfterSuccessfulMigration(final List<MigrationMessage<MigrationNodeConnection>> connectionMessages) {
        if (m_migratedFileStore == null) {
            throw new IllegalStateException("The workflow to be migrated has not been set.");
        }
        if (m_workflowMigrationManager == null) {
            throw new IllegalStateException("The manager of the workflow to be migrated has not been set.");
        }
        requireNonNull(connectionMessages, "connectionMessages");
        resetWorkflow(false);
        m_connectionMessages = connectionMessages;
        m_successful = true;
    }

    /**
     * Sets the file store of the migrated workflow.
     *
     * @param migratedFileStore the {@link LocalExplorerFileStore} to set.
     * @throws NullPointerException if {@code migratedFileStore} is {@code null}.
     */
    void setMigratedFileStore(final LocalExplorerFileStore migratedFileStore) {
        requireNonNull(migratedFileStore, "migratedFileStore");
        if (m_migratedFileStore != null) {
            throw new IllegalStateException("The previous migration operation has not been completed.");
        }
        m_migratedFileStore = migratedFileStore;
    }

    /**
     * Sets the currently selected workflow.
     *
     * @param selectedFileStore the {@link AbstractExplorerFileStore} to set.
     * @throws NullPointerException if {@code selectedFileStore} is {@code null}.
     */
    void setSelectedFileStore(final AbstractExplorerFileStore selectedFileStore) {
        m_selectedFileStore = requireNonNull(selectedFileStore, "selectedFileStore");
    }

    /**
     * Sets the manager of the workflow being migrated.
     *
     * @param workflowMigrationManager the workflow migration manager to set.
     * @throws NullPointerException if {@code workflowMigrationManager} is {@code null}.
     */
    void setWorkflowMigrationManager(final WorkflowMigrationManager workflowMigrationManager) {
        requireNonNull(workflowMigrationManager, "workflowMigrationManager");
        if (m_migratedFileStore == null) {
            throw new IllegalStateException("The workflow to be migrated has not been set.");
        }
        if (m_workflowMigrationManager != null) {
            throw new IllegalStateException("The previous migration operation has not been completed.");
        }
        m_workflowMigrationManager = workflowMigrationManager;
    }

    private void resetWorkflow(final boolean delete) {
        LOGGER.debug("Resetting the workflow migration wizard.");
        final LocalExplorerFileStore migratedFileStore = m_migratedFileStore;
        if (migratedFileStore != null) {
            try {
                if (!m_successful) {
                    try (AutoCloseable workflowDeleter = delete ? () -> {
                        migratedFileStore.delete(EFS.NONE, null);
                        LOGGER.debug("The workflow has been deleted.");
                    } : NOP_AUTO_CLOSEABLE) {
                        unlockWorkflow(migratedFileStore);
                        LOGGER.debug("The workflow has been unlocked.");
                    } catch (Error | Exception error) {
                        LOGGER.error(error.getMessage(), error);
                    }
                }
            } finally {
                m_workflowMigrationManager = null;
                if (delete) {
                    m_migratedFileStore = null;
                    m_successful = false;
                }
            }
        }
        LOGGER.debug("The workflow migration wizard has been reset.");
    }

    private boolean saveAndOpenResults() {
        final WorkflowMigrationSuccessPage successPage = m_successPage;
        final String pathString = trim(successPage.getReportFilePath());
        final boolean reportToBeSaved = pathString != null;
        if (reportToBeSaved) {
            final File reportFile = new File(pathString);
            if (reportFile.exists()) {
                if (!reportFile.canWrite() || reportFile.isDirectory()) {
                    successPage.setErrorMessage("Cannot write to the specified report file.");
                    return false;
                }
                if (!MessageDialog.openQuestion(getShell(), "File already exists...",
                    "File already exists.\nDo you want to overwrite the specified report file?")) {
                    return false;
                }
            } else {
                final File reportDirectoryFile = reportFile.getParentFile();
                if (reportDirectoryFile != null) {
                    if (reportDirectoryFile.exists()) {
                        if (!reportDirectoryFile.canWrite() || !reportDirectoryFile.isDirectory()) {
                            successPage.setErrorMessage("Cannot write to the specified report file.");
                            return false;
                        }
                    } else if (!reportDirectoryFile.mkdirs()) {
                        boolean rootFound = false;
                        for (final File root : File.listRoots()) {
                            if (reportDirectoryFile.equals(root)) {
                                rootFound = true;
                                break;
                            }
                        }
                        if (!rootFound) {
                            successPage.setErrorMessage("Failed to create: \"" + reportFile.getAbsolutePath()
                                + "\"\nPlease check if it is a valid file name.");
                        }
                    }
                }
            }
            try {
                getContainer().run(true, false, monitor -> {
                    monitor.beginTask("Saving the workflow migration report", 2);
                    monitor.subTask("Opening the file.");
                    try (BufferedWriter writer = Files.newBufferedWriter(reportFile.toPath())) {
                        monitor.worked(1);
                        monitor.subTask("Writing the report.");
                        writer.write(getHtmlReport(true, true));
                        monitor.worked(1);
                    } catch (final IOException exception) {
                        final String message = exception.getMessage();
                        LOGGER.error(message, exception);
                        throw new InvocationTargetException(exception);
                    }
                });
            } catch (final InterruptedException exception) {
                LOGGER.error(exception.getMessage(), exception);
                successPage.setErrorMessage("The report could not be saved: " + exception.getMessage());
                return false;
            } catch (final InvocationTargetException exception) {
                LOGGER.error(exception.getMessage(), exception);
                final Throwable cause = exception.getCause();
                successPage.setErrorMessage(
                    "The report could not be saved: " + (cause == null ? exception : cause).getMessage());
                return false;
            }
            successPage.saveSettings();
        }
        IWorkbenchPage activePage = null;
        if (reportToBeSaved && successPage.isReportToBeOpened()) {
            activePage = getWorkbench().getActiveWorkbenchWindow().getActivePage();
            try {
                IDE.openEditorOnFileStore(activePage, EFS.getLocalFileSystem().getStore(new Path(pathString)));
            } catch (final PartInitException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
        if (successPage.isMigratedWorkflowToBeOpened()) {
            if (activePage == null) {
                activePage = getWorkbench().getActiveWorkbenchWindow().getActivePage();
            }
            try {
                IDE.openEditorOnFileStore(activePage, m_migratedFileStore.getChild(WorkflowPersistor.WORKFLOW_FILE));
            } catch (final PartInitException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
        return true;
    }

}
