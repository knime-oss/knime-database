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

package org.knime.database.port;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.knime.core.data.DataRow;
import org.knime.core.data.DataTable;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DirectAccessTable;
import org.knime.core.data.RowKey;
import org.knime.core.data.container.DataContainer;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortObjectZipInputStream;
import org.knime.core.node.port.PortObjectZipOutputStream;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.PortTypeRegistry;
import org.knime.core.node.workflow.BufferedDataTableView;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.DBSessionSummary;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * {@link PortObject} implementation that contains {@link DBSessionInformation} to connect to a database and a
 * {@link DBDataObject} that represents a data object within the database.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDataPortObject extends AbstractDBPortObject implements PortObject, DirectAccessTable {

    /**
     * A serializer for {@link DBSessionPortObject}s.
     *
     * @author Tobias Koetter, KNIME
     * @noreference This class is not intended to be referenced by clients.
     */
    public static class Serializer extends PortObjectSerializer<DBDataPortObject> {

        @Override
        public void savePortObject(final DBDataPortObject portObject, final PortObjectZipOutputStream out,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            //nothing to save
        }

        @Override
        public DBDataPortObject loadPortObject(final PortObjectZipInputStream in, final PortObjectSpec spec,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {

            final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)spec;

            return new DBDataPortObject(dbSpec, dbSpec.getData());
        }
    }

    private class PreviewPanel extends JPanel implements WindowListener {

        private static final long serialVersionUID = -3226620917581090775L;

        private static final String BUTTON_TEXT_CACHE_ROWS = "Cache no. of rows: ";

        private static final String BUTTON_TEXT_CANCEL = "Cancel the caching of rows";

        private final JTextField m_cacheRows;

        private final AtomicReference<ExecutionMonitor> m_executionMonitor = new AtomicReference<>();

        private final JButton m_fetchButton = new JButton(BUTTON_TEXT_CACHE_ROWS);

        private final JPanel m_upperPanel;

        private Window m_window;

        PreviewPanel() {
            super(new BorderLayout());
            @SuppressWarnings("serial")
            final BufferedDataTableView dataView = new BufferedDataTableView(null) {
                @Override
                public String getName() {
                    return "Table Preview";
                }
            };
            final JPanel upperPanel = new JPanel(new FlowLayout());
            final JTextField cacheRows = new JTextField("100");
            cacheRows.setMinimumSize(new Dimension(50, 20));
            cacheRows.setPreferredSize(new Dimension(50, 20));
            m_cacheRows = cacheRows;
            upperPanel.add(m_fetchButton);
            upperPanel.add(cacheRows);
            m_upperPanel = upperPanel;
            setName(dataView.getName());
            add(upperPanel, BorderLayout.NORTH);
            add(dataView, BorderLayout.CENTER);
            //store the NodeContext to explicitly set the NodeContext when the fetch rows button is pressed
            final NodeContext nodeContext = NodeContext.getContext();
            m_fetchButton.addActionListener(event -> {
                final ExecutionMonitor monitor = new ExecutionMonitor();
                if (m_executionMonitor.compareAndSet(null, monitor)) {
                    addWindowListener();
                    // explicitly set the NodeContext to get the current workflow user that is used in Kerberos secured
                    // db connection
                    NodeContext.pushContext(nodeContext);
                    boolean loadingInProgress = false;
                    try {
                        loadingInProgress = loadTablePreview(monitor);
                    } finally {
                        //remove the previously set NodeContext
                        NodeContext.removeLastContext();
                        if (!loadingInProgress) {
                            m_executionMonitor.compareAndSet(monitor, null);
                        }
                    }
                } else {
                    cancelFetching();
                }
            });
        }

        @Override
        public void windowActivated(final WindowEvent event) {
            //nothing to do
        }

        @Override
        public void windowClosed(final WindowEvent event) {
            //nothing to do
        }

        @Override
        public void windowClosing(final WindowEvent event) {
            cancelFetching();
        }

        @Override
        public void windowDeactivated(final WindowEvent event) {
            //nothing to do
        }

        @Override
        public void windowDeiconified(final WindowEvent event) {
            //nothing to do
        }

        @Override
        public void windowIconified(final WindowEvent event) {
            //nothing to do
        }

        @Override
        public void windowOpened(final WindowEvent event) {
            //nothing to do
        }

        private void addWindowListener() {
            if (!SwingUtilities.isEventDispatchThread()) {
                throw new UnsupportedOperationException("Must be run on the EDT.");
            }
            if (m_window == null) {
                final Window window = findParentWindow();
                if (window != null) {
                    window.addWindowListener(this);
                    m_window = window;
                }
            } else {
                // This logic could possibly also be implemented using an AncestorListener.
                final Window window = findParentWindow();
                if (window == null) {
                    LOGGER.debug("There is no window. The listener is going to be removed.");
                    m_window.removeWindowListener(this);
                    m_window = null;
                } else if (window != m_window) {
                    LOGGER.debug("The window has changed. The listener is going to be moved.");
                    m_window.removeWindowListener(this);
                    // For consistency.
                    m_window = null;
                    window.addWindowListener(this);
                    m_window = window;
                }
            }
        }

        private void cancelFetching() {
            if (!SwingUtilities.isEventDispatchThread()) {
                throw new UnsupportedOperationException("Must be run on the EDT.");
            }
            final ExecutionMonitor monitor = m_executionMonitor.getAndSet(null);
            if (monitor != null) {
                monitor.getProgressMonitor().setExecuteCanceled();
            }
            removeOutcomeContent();
            m_fetchButton.setText(BUTTON_TEXT_CACHE_ROWS);
            m_cacheRows.setEnabled(true);
        }

        private Window findParentWindow() {
            for (Container parent = getParent(); parent != null; parent = parent.getParent()) {
                if (parent instanceof Window) {
                    return (Window)parent;
                }
            }
            return null;
        }

        private boolean loadTablePreview(final ExecutionMonitor exec) {
            Objects.requireNonNull(exec, "monitor");
            if (m_window == null) {
                return false;
            }
            int value = 100;
            try {
                value = Integer.parseInt(m_cacheRows.getText().trim());
            } catch (final NumberFormatException ignored) {
                m_cacheRows.setText(Integer.toString(value));
            }
            removeOutcomeContent();
            final int rowLimit = value;
            m_fetchButton.setText(BUTTON_TEXT_CANCEL);
            m_cacheRows.setEnabled(false);
            final JLabel fetchingLabel = new JLabel("Fetching " + rowLimit + " rows from the database...");
            fetchingLabel.setHorizontalAlignment(SwingConstants.CENTER);
            fetchingLabel.setVerticalAlignment(SwingConstants.TOP);
            add(fetchingLabel, BorderLayout.CENTER);
            new SwingWorkerWithContext<DataTable, Void>() {
                @Override
                protected DataTable doInBackgroundWithContext() throws Exception {
                    return getDataTable(rowLimit);
                }

                @Override
                protected void doneWithContext() {
                    if (m_executionMonitor.get() != exec) {
                        // This is no longer the current operation. (It has been canceled.)
                        return;
                    }
                    DataTable dt = null;
                    String errorMessage = null;
                    try {
                        dt = super.get();
                    } catch (InterruptedException | ExecutionException e) {
                        errorMessage = "Error during fetching data from the database: " + e.getMessage();
                        LOGGER.warn(errorMessage, e);
                    }

                    removeOutcomeContent();
                    m_fetchButton.setText(BUTTON_TEXT_CACHE_ROWS);
                    m_cacheRows.setEnabled(true);
                    if (errorMessage != null) {
                        final JTextArea textArea = new JTextArea(errorMessage);
                        textArea.setEditable(false);
                        textArea.setForeground(Color.RED);
                        textArea.setLineWrap(true);
                        textArea.setOpaque(false);
                        add(textArea, BorderLayout.CENTER);
                    } else {
                        final BufferedDataTableView dataView = new BufferedDataTableView(dt) {
                            private static final long serialVersionUID = -5277482218273475032L;

                            @Override
                            public String getName() {
                                return "Table Preview";
                            }
                        };
                        dataView.setName("Table Preview");
                        add(dataView, BorderLayout.CENTER);
                        setName(dataView.getName());
                    }
                    // Only remove the monitor of this load operation.
                    // Not in a finally block to allow cancelling if an exception slips through.
                    if (!m_executionMonitor.compareAndSet(exec, null)) {
                        // This should never happen.
                        LOGGER.warn("The execution monitor has been replaced on a thred other than the EDT.");
                    }
                }

                private DataTable getDataTable(final int cacheNoRows)
                    throws CanceledExecutionException, InvalidSettingsException, IOException, SQLException {
                    final DBSession dbSession = getDBSession();
                    final SQLQuery limitQuery =
                        dbSession.getDialect().dataManipulation().createLimitQuery(getData().getQuery(), cacheNoRows);
                    final DBReader reader = dbSession.getAgent(DBReader.class);
                    final ReaderFunction<DataTable> function = rowOutput -> {
                        final DataContainer container = new DataContainer(rowOutput.getKNIMETableSpec());
                        int counter = 0;
                        while (rowOutput.hasNext() && counter < cacheNoRows) {
                            container.addRowToTable(rowOutput.next());
                            counter++;
                        }
                        container.close();
                        return container.getTable();
                    };
                    final DataTypeMappingConfigurationData externalToKnime = getExternalToKnimeTypeMapping();
                    try {
                        final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
                        return reader.read(exec, fsf, function, limitQuery,
                            externalToKnime.resolve(
                                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbSession.getDBType()),
                                DataTypeMappingDirection.EXTERNAL_TO_KNIME));
                    } catch (CanceledExecutionException | Error | InvalidSettingsException | IOException
                            | RuntimeException | SQLException error) {
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("Preview data retrieval: " + error.getMessage(), error);
                        }
                        throw error;
                    }
                }
            }.execute();
            return true;
        }

        private void removeOutcomeContent() {
            removeAll();
            add(m_upperPanel, BorderLayout.NORTH);
            repaint();
            validate();
        }

    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDataPortObject.class);

    /**
     * Database port type.
     */
    public static final PortType TYPE = PortTypeRegistry.getInstance().getPortType(DBDataPortObject.class);

    /**
     * Database type for optional ports.
     */
    public static final PortType TYPE_OPTIONAL =
        PortTypeRegistry.getInstance().getPortType(DBDataPortObject.class, true);

    private final DBDataObject m_data;

    /**
     * Constructs a {@link DBDataPortObject}.
     *
     * @param portObject the {@link DBPortObject} object to copy all fields except data
     * @param data the {@link DBDataObject} object
     */
    public DBDataPortObject(final DBPortObject portObject, final DBDataObject data) {
        super(portObject);

        m_data = Objects.requireNonNull(data, "data");
    }

    /**
     * Constructs a {@link DBDataPortObject}.
     *
     * @param session {@link DBSessionSummary}
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @param data {@link DBDataObject}
     * @since 4.4
     */
    public DBDataPortObject(final DBSessionSummary session, final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime, final DBDataObject data) {
        super(session, knimeToExternal, externalToKnime);

        m_data = Objects.requireNonNull(data, "data");
    }

    /**
     * Constructs a {@link DBDataPortObject}.
     *
     * @param sessionID {@link DBSessionID}
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @param data {@link DBDataObject}
     * @deprecated use {@link #DBDataPortObject(DBSessionSummary, DataTypeMappingConfigurationData,
     * DataTypeMappingConfigurationData, DBDataObject)} instead
     */
    @Deprecated
    public DBDataPortObject(final DBSessionID sessionID, final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime, final DBDataObject data) {
        super(sessionID, knimeToExternal, externalToKnime);

        m_data = Objects.requireNonNull(data, "data");
    }

    /**
     * Gets database data object.
     *
     * @return the {@link DBDataObject}
     */
    public DBDataObject getData() {
        return m_data;
    }

    @Override
    public DBDataPortObjectSpec getSpec() {
        return new DBDataPortObjectSpec(this, getData());
    }

    @Override
    public JComponent[] getViews() {
        return new JComponent[]{new PreviewPanel(), new DBDataSpecificationView(m_data), new DBDataObjectView(m_data),
            getDBSessionInfoView()};
    }

    /**
     * Returns a session port object that contains the same {@link DBSessionInformation} to connect to a database.
     *
     * @return a {@link DBSessionPortObject}.
     */
    public DBSessionPortObject toSessionPortObject() {
        return new DBSessionPortObject(this);
    }

    private DataTypeMappingConfiguration<SQLType> resolveDataTypeMappingConfiguration()
        throws InvalidSettingsException {
        return getExternalToKnimeTypeMapping().resolve(
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(getDBSession().getDBType()),
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
    }

    /////////// DirectTableAccess ///////////
    @Override
    public DataTableSpec getDataTableSpec() {
        return getData().getKNIMETableSpec();
    }

    @Override
    public List<DataRow> getRows(final long from, final int size, final ExecutionMonitor exec) {
        if (size < 0 || from + size < 0 || from < 0) {
            throw new IndexOutOfBoundsException("Length and/or offset can not be negative.");
        }
        final DBSession dbSession = getDBSession();
        SQLQuery limitQuery;
        final AtomicBoolean withOffset = new AtomicBoolean();
        try {
            limitQuery =
                dbSession.getDialect().dataManipulation().createLimitQueryWithOffset(getData().getQuery(), from, size);
            withOffset.set(true);
        } catch (UnsupportedOperationException e) {
            limitQuery = dbSession.getDialect().dataManipulation().createLimitQuery(getData().getQuery(), from + size);
            withOffset.set(false);
        }
        final DBReader reader = dbSession.getAgent(DBReader.class);
        try {
            final List<DataRow> chunk = new ArrayList<>();
            final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
            return reader.read(exec == null ? new ExecutionMonitor() : exec, fsf, dbRow -> {
                if (!withOffset.get()) {
                    //fall-back if a query with offset is not possible
                    //-> iterate manually till offset
                    for (int i = 0; i < from; i++) {
                        dbRow.skipNext();
                    }
                }
                int idx = 0;
                while (dbRow.hasNext()) {
                    final DataRow fixedRowKeyRow = new DefaultRow(RowKey.createRowKey(from + idx), dbRow.next());
                    chunk.add(fixedRowKeyRow);
                    idx++;
                }
                return chunk;
            }, limitQuery, resolveDataTypeMappingConfiguration());
        } catch (SQLException | InvalidSettingsException | CanceledExecutionException | IOException e) {
            throw new IllegalStateException("Problem reading data rows from " + from + " to " + (from + size - 1), e);
        }
    }

    @Override
    public long getRowCount() throws UnknownRowCountException {
        throw new UnknownRowCountException("No row count for db table available - might be too expensive to calculate");
    }
}
