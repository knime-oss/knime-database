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
 */

package org.knime.database.node.component.sqleditor.fragment.preview;

import java.awt.Adjustable;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTable;
import org.knime.core.data.container.DataContainer;
import org.knime.core.internal.CorePlugin;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.tableview.TableView;
import org.knime.core.node.util.InvocationTargetRuntimeException;
import org.knime.core.node.util.ViewUtils;
import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * A panel that provides previewing the results of a query string.
 *
 * @author Gal Rubinstein
 */
public class DBViewPreviewPanel extends JPanel {

    /**
     * A preview panel event.
     *
     * @author Noemi Balassa
     */
    public enum Event {
            /**
             * The preview panel has just been (re-)initialized.
             */
            CLOSED,
            /**
             * The preview panel has just been opened with content updated for the first time since the last
             * initialization.
             */
            OPENED,
            /**
             * The contents of the already open preview panel have just been updated.
             */
            UPDATED,
    }

    /**
     * An interface to request the string for the preview.
     *
     * @author Gal Rubinstein
     */
    public interface PreviewQueryProvider {

        /**
         * Gets the query to be previewed.
         *
         * @param session the current database session.
         * @return a {@link SQLQuery} object.
         * @throws InvalidSettingsException if the query is not available due to invalid settings.
         */
        SQLQuery getQuery(DBSession session) throws InvalidSettingsException;
    }

    private static final class DataPreviewResults {

        private String m_query = null;

        private String m_errorMessage = null;

        private DataTable m_results = null;

    }

    private static final long serialVersionUID = 1L;

    private static final String BUTTON_TEXT_CANCEL = "Cancel";

    private static final String BUTTON_TEXT_EVALUATE = "Evaluate";

    private static final String LABEL_PREVIEW = "Preview";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBViewPreviewPanel.class);

    private static JLabel setBoldFont(final JLabel label) {
        final Font originalFont = label.getFont();
        label.setFont(originalFont.deriveFont(originalFont.getStyle() | Font.BOLD));
        return label;
    }

    private static JPanel createOutcomePanel() {
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(0, 5, 5, 5));
        panel.setVisible(false);
        return panel;
    }

    private static JTextArea wrapText(final String text) {
        final JTextArea textArea = new JTextArea(text);
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setOpaque(false);
        return textArea;
    }

    private final JButton m_evalButton = new JButton(BUTTON_TEXT_EVALUATE);

    private final AtomicReference<ExecutionMonitor> m_executionMonitor = new AtomicReference<>();

    private DBDataTypeMappingConfigurationSupplier m_externalToKnimeSupplier;

    private final BiConsumer<Event, DBViewPreviewPanel> m_onEvent;

    private boolean m_open = false;

    private final JPanel m_outcomePanel;

    private final PreviewQueryProvider m_queryStringProvider;

    private final JLabel m_progressLabel;

    private DBSession m_session;

    private Font m_statementFont;

    private final JPanel m_titlePanel;

    /**
     * A Constructor for {@link DBViewPreviewPanel}.
     *
     * @param previewQueryProvider the provider of the query string.
     * @param onEvent the action to be called when a preview event occurs.
     */
    public DBViewPreviewPanel(final PreviewQueryProvider previewQueryProvider,
        final BiConsumer<Event, DBViewPreviewPanel> onEvent) {
        this(previewQueryProvider, onEvent, true);
    }

    /**
     * A Constructor for {@link DBViewPreviewPanel}.
     *
     * @param previewQueryProvider provider for query String
     * @param onEvent the action to be called when the preview panel is being shown. The {@code boolean} argument is
     *            {@code true} when evaluation is initiated the first time, {@code false} afterwards.
     * @param isDoubleBuffered is the underlying {@link JPanel} uses double buffer.
     */
    public DBViewPreviewPanel(final PreviewQueryProvider previewQueryProvider,
        final BiConsumer<Event, DBViewPreviewPanel> onEvent, final boolean isDoubleBuffered) {
        super(isDoubleBuffered);
        setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
        m_queryStringProvider = previewQueryProvider;
        m_progressLabel = new JLabel(LABEL_PREVIEW);
        m_titlePanel = createTitlePanel();
        add(m_titlePanel);
        m_outcomePanel = createOutcomePanel();
        add(m_outcomePanel);
        m_onEvent = onEvent;
    }

    /**
     * Cancels the current evaluation operation.
     */
    public void cancelEvaluation() {
        if (SwingUtilities.isEventDispatchThread()) {
            cancelEvaluationOnEDT();
        } else {
            try {
                ViewUtils.invokeAndWaitInEDT(this::cancelEvaluationOnEDT);
            } catch (final InvocationTargetRuntimeException exception) {
                final Throwable cause = exception.getCause();
                LOGGER.error("Evaluation cancellation error.", cause == null ? exception : cause);
            }
        }
    }

    /**
     * Disable the evaluation button and add a tooltip message.
     *
     * @param message the tooltip message
     */
    public void disableEvaluation(final String message) {
        m_evalButton.setEnabled(false);
        m_evalButton.setToolTipText(message);
    }

    /**
     * Enable the evaluation button and reset its tooltip.
     */
    public void enableEvaluation() {
        if (m_session != null && m_externalToKnimeSupplier != null) {
            m_evalButton.setEnabled(true);
            m_evalButton.setToolTipText(null);
        }
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(super.getMaximumSize().width, getPreferredSize().height);
    }

    @Override
    public Dimension getMinimumSize() {
        return m_titlePanel.getMinimumSize();
    }

    @Override
    public Dimension getPreferredSize() {
        return m_open ? super.getPreferredSize() : getMinimumSize();
    }

    /**
     * Initializes this preview panel with the current session and {@link DataTypeMappingConfiguration}.
     *
     * @param session the current session or {@code null}.
     * @param externalToKnimeSupplier the type mapping configuration supplier that contains the data type mapping rules.
     */
    public void initialize(final DBSession session,
        final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        cancelEvaluation();
        m_session = session;
        m_externalToKnimeSupplier = externalToKnimeSupplier;
        if (m_session != null && m_externalToKnimeSupplier != null) {
            m_evalButton.setEnabled(true);
            m_evalButton.setToolTipText(null);
        } else {
            m_evalButton.setEnabled(false);
            m_evalButton.setToolTipText(DBNodeDialogHelper.getNoSessionMsg());
        }
    }

    /**
     * Sets the font of displayed erroneous statements.
     *
     * @param font the new font of erroneous statements.
     * @throws NullPointerException if {@code font} is {@code null}.
     */
    public void setStatementFont(final Font font) {
        m_statementFont = Objects.requireNonNull(font, "font");
    }

    /**
     * Gets whether this preview panel is open.
     *
     * @return {@code true} iff this preview panel is open.
     */
    public boolean isOpen() {
        return m_open;
    }

    // Must be executed on the event dispatch thread.
    private void cancelEvaluationOnEDT() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new UnsupportedOperationException("Must be run on the EDT.");
        }
        final ExecutionMonitor monitor = m_executionMonitor.getAndSet(null);
        if (monitor != null) {
            monitor.getProgressMonitor().setExecuteCanceled();
        }
        if (m_open) {
            m_outcomePanel.setVisible(false);
            removeOutcomePanelContent();
            m_progressLabel.setText(LABEL_PREVIEW);
            m_evalButton.setText(BUTTON_TEXT_EVALUATE);
            m_open = false;
            final BiConsumer<Event, DBViewPreviewPanel> eventConsumer = m_onEvent;
            if (eventConsumer != null) {
                eventConsumer.accept(Event.CLOSED, this);
            }
        }
    }

    private JPanel createErrorPanel(final String query, final String errorMessage) {
        final boolean validStatement = !StringUtils.isBlank(query);
        final JPanel errorPanel = new JPanel(new GridLayout(1, validStatement ? 2 : 1, 5, 0));
        if (validStatement) {
            // Statement panel
            final JPanel statementPanel = new JPanel(new BorderLayout());
            statementPanel.add(setBoldFont(new JLabel("Parsed Statement")), BorderLayout.NORTH);
            final JTextArea statementTextArea = wrapText(query);
            final Font statementFont = m_statementFont;
            if (statementFont != null) {
                statementTextArea.setFont(statementFont);
            }
            statementPanel.add(new JScrollPane(statementTextArea), BorderLayout.CENTER);
            errorPanel.add(statementPanel);
        }

        // Error message
        final JPanel messagePanel = new JPanel(new BorderLayout());
        final JLabel messageLabel = new JLabel("Error Message");
        final Font labelFont = messageLabel.getFont();
        messagePanel.add(setBoldFont(messageLabel), BorderLayout.NORTH);
        final JTextArea messageTextArea = wrapText(errorMessage);
        messageTextArea.setFont(labelFont);
        messageTextArea.setForeground(Color.RED);
        messagePanel.add(new JScrollPane(messageTextArea), BorderLayout.CENTER);
        errorPanel.add(messagePanel);
        return errorPanel;
    }

    private JPanel createTitlePanel() {
        m_evalButton.addActionListener(event -> {
            final ExecutionMonitor monitor = new ExecutionMonitor();
            if (m_executionMonitor.compareAndSet(null, monitor)) {
                loadDataTable(monitor);
                final boolean opening = !m_open;
                if (opening) {
                    m_outcomePanel.setVisible(true);
                    m_open = true;
                }
                final BiConsumer<Event, DBViewPreviewPanel> eventConsumer = m_onEvent;
                if (eventConsumer != null) {
                    eventConsumer.accept(opening ? Event.OPENED : Event.UPDATED, this);
                }
            } else {
                cancelEvaluationOnEDT();
            }
        });

        m_progressLabel.setPreferredSize(new Dimension(200, 20));
        final JPanel titlePanel = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = -1705087786473546054L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(super.getMaximumSize().width, getPreferredSize().height);
            }
        };
        titlePanel.setBorder(new EmptyBorder(5, 5, 5, 5));
        titlePanel.add(m_progressLabel, BorderLayout.WEST);
        titlePanel.add(m_evalButton, BorderLayout.EAST);
        return titlePanel;
    }

    private void loadDataTable(final ExecutionMonitor exec) {
        Objects.requireNonNull(exec, "monitor");
        removeOutcomePanelContent();
        m_evalButton.setText(BUTTON_TEXT_CANCEL);
        m_progressLabel.setText("Fetching 10 rows from the database...");
        new SwingWorkerWithContext<DataPreviewResults, Void>() {
            @Override
            protected DataPreviewResults doInBackgroundWithContext() throws Exception {
                return getDataTable(10);
            }

            @Override
            protected void doneWithContext() {
                if (m_executionMonitor.get() != exec) {
                    // This is no longer the current operation. (It has been canceled.)
                    return;
                }
                DataPreviewResults results;
                try {
                    results = super.get();
                } catch (ExecutionException | InterruptedException e) {
                    LOGGER.warn("Error during fetching data from the database: " + e.getMessage(), e);
                    results = new DataPreviewResults();
                    try {
                        results.m_query = m_queryStringProvider.getQuery(m_session).getQuery();
                    } catch (final InvalidSettingsException settingsException) {
                        LOGGER.warn("Settings error during query creation: " + settingsException.getMessage(),
                            settingsException);
                    }
                    results.m_errorMessage = "Error during fetching data from the database";
                }
                m_evalButton.setText(BUTTON_TEXT_EVALUATE);
                if (results.m_results == null) {
                    removeOutcomePanelContent();
                    m_outcomePanel.add(createErrorPanel(results.m_query, results.m_errorMessage), BorderLayout.CENTER);
                    m_progressLabel.setText("Preview error:");
                } else {
                    final TableView tableView = new TableView(results.m_results);
                    tableView.setName("Query Preview");
                    tableView.setWrapColumnHeader(CorePlugin.getInstance().isWrapColumnHeaderInTableViews());
                    tableView.getContentModel().setSortingAllowed(true);
                    tableView.registerNavigationActions();
                    tableView.setAutoscrolls(false);
                    tableView.setVerticalScrollBar(new JScrollBar(Adjustable.VERTICAL));
                    tableView.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
                    tableView.setHorizontalScrollBar(new JScrollBar(Adjustable.HORIZONTAL));
                    tableView.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
                    tableView.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
                    removeOutcomePanelContent();
                    m_outcomePanel.add(tableView, BorderLayout.CENTER);
                    m_progressLabel.setText("Preview results:");
                }
                // Only remove the monitor of this load operation.
                // Not in a finally block to allow cancelling if an exception slips through.
                if (!m_executionMonitor.compareAndSet(exec, null)) {
                    // This should never happen.
                    LOGGER.warn("The execution monitor has been replaced on a thred other than the EDT.");
                }
            }

            private DataPreviewResults getDataTable(final int cacheNoRows) {
                final DataPreviewResults results = new DataPreviewResults();
                try {
                    final SQLQuery limitQuery = m_session.getDialect().dataManipulation()
                        .createLimitQuery(m_queryStringProvider.getQuery(m_session), cacheNoRows);
                    try {
                        final DBReader reader = m_session.getAgent(DBReader.class);
                        final ReaderFunction<DataTable> function = rowOutput -> {
                            final DataContainer container = new DataContainer(rowOutput.getKNIMETableSpec());
                            long counter = 0;
                            while (rowOutput.hasNext() && counter < cacheNoRows) {
                                container.addRowToTable(rowOutput.next());
                                counter++;
                            }
                            container.close();
                            return container.getTable();
                        };
                        final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
                        results.m_results = reader.read(exec, fsf, function, limitQuery,
                            m_externalToKnimeSupplier.get());
                    } catch (final CanceledExecutionException canceledException) {
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("Preview data retrieval: " + canceledException.getMessage(),
                                canceledException);
                        }
                        results.m_query = limitQuery.getQuery();
                        results.m_errorMessage = "The preview evaluation has been canceled";
                    } catch (IOException | SQLException e) {
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("Preview data retrieval: " + e.getMessage(), e);
                        }
                        results.m_query = limitQuery.getQuery();
                        results.m_errorMessage = e.getMessage();
                    } catch (Error | RuntimeException error) {
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("Preview data retrieval: " + error.getMessage(), error);
                        }
                        throw error;
                    }
                } catch (final InvalidSettingsException e) {
                    results.m_errorMessage = e.getMessage();
                }
                return results;
            }
        }.execute();
    }

    private void removeOutcomePanelContent() {
        final JPanel outcomePanel = m_outcomePanel;
        outcomePanel.removeAll();
        outcomePanel.repaint();
        outcomePanel.validate();
    }

}
