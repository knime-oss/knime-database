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
 *   Jul 27, 2018 (Gal Rubinstein): created
 */
package org.knime.database.node.component.sqleditor.fragment.preview;

import java.awt.Adjustable;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import org.knime.core.data.DataTable;
import org.knime.core.data.container.DataContainer;
import org.knime.core.internal.CorePlugin;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.tableview.TableView;
import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.session.DBSession;

/**
 * A panel that provides previewing the results of a query string.
 *
 * @author Gal Rubinstein
 */
public abstract class DBViewPreviewPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final String EVALUATE_BUTTON_LABEL = "Evaluate";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBViewPreviewPanel.class);

    private final PreviewQueryProvider m_queryStringProvider;

    private DBSession m_session;

    private DBDataTypeMappingConfigurationSupplier m_externalToKnimeSupplier;

    private final JLabel m_progressLabel;

    private final JPanel m_centerPanel;

    private final JButton m_evalButton;

    private boolean m_opened = false;

    /**
     * A Constructor for {@link DBViewPreviewPanel}.
     *
     * @param previewQueryProvider provider for query string
     *
     */
    public DBViewPreviewPanel(final PreviewQueryProvider previewQueryProvider) {
        this(previewQueryProvider, true);
    }

    /**
     * A Constructor for {@link DBViewPreviewPanel}.
     *
     * @param previewQueryProvider provider for query String
     * @param isDoubleBuffered is the underlying {@link JPanel} uses double buffer.
     */
    public DBViewPreviewPanel(final PreviewQueryProvider previewQueryProvider, final boolean isDoubleBuffered) {
        super(new BorderLayout(), isDoubleBuffered);
        m_queryStringProvider = previewQueryProvider;
        m_progressLabel = new JLabel("");
        m_evalButton = new JButton(EVALUATE_BUTTON_LABEL);
        m_evalButton.setToolTipText(EVALUATE_BUTTON_LABEL);
        m_centerPanel = createEvalPanel();
        add(m_centerPanel, BorderLayout.CENTER);
        initTitlePanel();
        setBorder(new EmptyBorder(10, 10, 10, 10));
    }

    /**
     * An interface to request the string for the preview.
     *
     * @author Gal Rubinstein
     */
    public interface PreviewQueryProvider {

        /**
         * Getter, or request, for the query to preview.
         *
         * @param session the current active DB Session
         * @return the current query text
         */
        SQLQuery getQuery(DBSession session);
    }

    /**
     * Sets the current session.
     *
     * @param session the current session or <code>null</code>
     */
    public void setDBSession(final DBSession session) {
        m_session = session;
    }

    /**
     * Sets the external to KNIME mapping configuration supplier.
     *
     * @param externalToKnimeSupplier the type mapping configuration supplier that contains the data type mapping rules
     */
    public void setDataTypeMapping(final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        m_externalToKnimeSupplier = externalToKnimeSupplier;
    }

    /**
     * Called when preview panel is being shown.
     */
    public abstract void onPreviewShow();

    private void initTitlePanel() {
        m_evalButton.addActionListener(ev -> {
            loadDataTable();
            if (!m_opened) {
                m_centerPanel.setVisible(true);
                onPreviewShow();
                m_opened = true;
            }
        });

        m_progressLabel.setPreferredSize(new Dimension(200, 20));
        m_progressLabel.setHorizontalAlignment(SwingConstants.CENTER);
        final JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBorder(new EmptyBorder(5, 5, 5, 5));
        titlePanel.add(new JLabel("Evaluate Statement"), BorderLayout.WEST);
        titlePanel.add(m_progressLabel, BorderLayout.CENTER);
        titlePanel.add(m_evalButton, BorderLayout.EAST);
        add(titlePanel, BorderLayout.NORTH);
    }

    private static JPanel createErrorPanel(final String query, final String errorMessage) {
        final JPanel errorPanel = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.weighty = 1;
        c.ipadx = 1;
        c.anchor = GridBagConstraints.LINE_START;
        c.fill = GridBagConstraints.BOTH;
        //errorPanel.setPreferredSize(new Dimension(700, 250));
        //statement panel part
        final JLabel stmtTitle = new JLabel("Parsed Statement");
        final Font titleFont = stmtTitle.getFont().deriveFont(stmtTitle.getFont().getStyle() | Font.BOLD);
        stmtTitle.setFont(titleFont);
        errorPanel.add(stmtTitle, c);
        c.gridy = 1;
        c.weighty = 3;
        final JLabel errorStatementLabel = new JLabel(wrapText(query));
        errorStatementLabel.setPreferredSize(new Dimension(450, 100));
        final JScrollPane stmtScrollPane = new JScrollPane(errorStatementLabel);
        stmtScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        stmtScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        stmtScrollPane.setBorder(BorderFactory.createEmptyBorder());
        stmtScrollPane.setPreferredSize(new Dimension(450, 250));
        errorPanel.add(stmtScrollPane, c);

        //error message part
        final JLabel errMessageTitle = new JLabel("Error Message");
        errMessageTitle.setFont(titleFont);
        final JLabel errMessageLabel = new JLabel(wrapText(errorMessage));
        errMessageLabel.setForeground(Color.RED);
        errMessageLabel.setPreferredSize(new Dimension(450, 100));
        final JPanel errMessageLabelPanel = new JPanel(new BorderLayout());
        errMessageLabelPanel.add(errMessageLabel, BorderLayout.CENTER);
        errMessageLabelPanel.setPreferredSize(new Dimension(450, 250));
        c.gridy = 0;
        c.gridx = 1;
        c.weighty = 1;
        errorPanel.add(errMessageTitle, c);
        final JScrollPane errScrollPane = new JScrollPane(errMessageLabel);
        errScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        errScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        errScrollPane.setBorder(BorderFactory.createEmptyBorder());
        errScrollPane.setPreferredSize(new Dimension(450, 250));
        c.gridy = 1;
        c.weighty = 3;
        errorPanel.add(errScrollPane, c);
        return errorPanel;
    }

    private static JPanel createEvalPanel() {
        final JPanel evalPanel = new JPanel(new BorderLayout());
        evalPanel.setBorder(new EmptyBorder(5, 5, 5, 5));
        //evalPanel.setPreferredSize(new Dimension(700, 100));
        evalPanel.setVisible(false);
        return evalPanel;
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
        m_evalButton.setEnabled(true);
        m_evalButton.setToolTipText(EVALUATE_BUTTON_LABEL);
    }

    private static String wrapText(final String text) {
        return String.format("<html><p>%s</p><html>", text);
    }

    private void loadDataTable() {
        m_progressLabel.setText("Fetching 10 rows from database...");
        m_progressLabel.revalidate();
        m_progressLabel.repaint();
        new SwingWorkerWithContext<DataPreviewResults, Void>() {

            @Override
            protected DataPreviewResults doInBackgroundWithContext() throws Exception {
                return getDataTable(10);
            }

            @Override
            protected void doneWithContext() {
                DataPreviewResults results;
                try {
                    results = super.get();
                } catch (ExecutionException | InterruptedException e) {
                    LOGGER.warn("Error during fetching data from database, reason: " + e.getMessage(), e);
                    results = new DataPreviewResults();
                    results.m_query = m_queryStringProvider.getQuery(m_session).getQuery();
                    results.m_errorMessage = "Error during fetching data from database";
                }
                if (results.m_results == null) {
                    m_centerPanel.removeAll();
                    m_centerPanel.add(createErrorPanel(results.m_query, results.m_errorMessage), BorderLayout.CENTER);
                    // m_centerPanel.setPreferredSize(new Dimension(700, 130));
                    m_centerPanel.revalidate();
                    m_centerPanel.repaint();
                } else {
                    @SuppressWarnings("serial")
                    final TableView tableView = new TableView(results.m_results) {
                        @Override
                        public String getName() {
                            return "Query Preview";
                        }
                    };

                    tableView.setWrapColumnHeader(CorePlugin.getInstance().isWrapColumnHeaderInTableViews());
                    tableView.getContentModel().setSortingAllowed(true);
                    tableView.registerNavigationActions();
                    tableView.setAutoscrolls(false);
                    tableView.setVerticalScrollBar(new JScrollBar(Adjustable.VERTICAL));
                    tableView.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
                    tableView.setHorizontalScrollBar(new JScrollBar(Adjustable.HORIZONTAL));
                    tableView.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
                    tableView.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
                    m_centerPanel.removeAll();
                    m_centerPanel.add(tableView, BorderLayout.CENTER);
                    m_centerPanel.setName(tableView.getName());
                    m_centerPanel.revalidate();
                    m_centerPanel.updateUI();
                }
                m_progressLabel.setText("Done");
                m_progressLabel.revalidate();
                m_progressLabel.repaint();
            }

        }.execute();
    }

    private DataPreviewResults getDataTable(final int cacheNoRows) throws Exception {
        final DataPreviewResults res = new DataPreviewResults();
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

            res.m_results = reader.read(function, new ExecutionMonitor(), limitQuery, m_externalToKnimeSupplier.get());
        } catch (SQLException e) {
            res.m_query = limitQuery.getQuery();
            res.m_errorMessage = e.getMessage();
        }
        return res;
    }

    private static class DataPreviewResults {

        private String m_query = null;

        private String m_errorMessage = null;

        private DataTable m_results = null;
    }

}
