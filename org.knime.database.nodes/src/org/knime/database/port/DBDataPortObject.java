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
 *   Oct 7, 2017 (Tobias): created
 */
package org.knime.database.port;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import org.knime.core.data.DataTable;
import org.knime.core.data.container.DataContainer;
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
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * {@link PortObject} implementation that contains {@link DBSessionInformation} to connect to a database and a
 * {@link DBDataObject} that represents a data object within the database.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDataPortObject extends AbstractDBPortObject implements PortObject {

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

    private final DBDataObject m_data;

    /**
     * Constructs a {@link DBDataPortObject}.
     *
     * @param portObject the {@link DBPortObject} object to copy all fields except data
     * @param data the {@link DBDataObject} object
     */
    public DBDataPortObject(final DBPortObject portObject, final DBDataObject data) {
        this(Objects.requireNonNull(portObject, "portObject").getSessionID(),
            portObject.getKnimeToExternalTypeMapping(), portObject.getExternalToKnimeTypeMapping(), data);
    }

    /**
     * Constructs a {@link DBDataPortObject}.
     *
     * @param sessionID {@link DBSessionID}
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @param data {@link DBDataObject}
     */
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
    public String getSummary() {
        return "Connection id " + getSessionInformation().getID();
    }

    @Override
    public DBDataPortObjectSpec getSpec() {
        return new DBDataPortObjectSpec(this, getData());
    }

    @Override
    public JComponent[] getViews() {
        return new JComponent[]{tablePreviewView(), new DBDataSpecificationView(m_data), new DBDataObjectView(m_data),
            getDBSessionInfoView()};
    }

    private JPanel tablePreviewView() {

        final JPanel panel = new JPanel(new BorderLayout());
        @SuppressWarnings("serial")
        final BufferedDataTableView dataView = new BufferedDataTableView(null) {
            @Override
            public String getName() {
                return "Table Preview";
            }
        };
        final JButton fetchButton = new JButton("Cache no. of rows: ");
        final JPanel upperPanel = new JPanel(new FlowLayout());
        final JTextField cacheRows = new JTextField("100");
        cacheRows.setMinimumSize(new Dimension(50, 20));
        cacheRows.setPreferredSize(new Dimension(50, 20));
        upperPanel.add(fetchButton);
        upperPanel.add(cacheRows);
        panel.setName(dataView.getName());
        panel.add(upperPanel, BorderLayout.NORTH);
        panel.add(dataView, BorderLayout.CENTER);
        //store the NodeContext to explicitly set the NodeContext when the fetch rows button is pressed
        final NodeContext nodeContext = NodeContext.getContext();
        fetchButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(final ActionEvent e) {
                //explicitly set the NodeContext to get the current workflow user that is used in Kerberos secured
                //db connection
                NodeContext.pushContext(nodeContext);
                try {
                    loadTablePreview(panel, upperPanel, cacheRows);
                } finally {
                    //remove the previously set NodeContext
                    NodeContext.removeLastContext();
                }
            }
        });

        return panel;
    }

    private void loadTablePreview(final JComponent panel, final JPanel upperPanel, final JTextField cacheRows) {
        final AtomicInteger value = new AtomicInteger(100);
        try {
            final int v = Integer.parseInt(cacheRows.getText().trim());
            value.set(v);
        } catch (NumberFormatException nfe) {
            cacheRows.setText(Integer.toString(value.get()));
        }
        panel.removeAll();
        panel.add(new JLabel("Fetching " + value.get() + " rows from database..."), BorderLayout.NORTH);
        panel.repaint();
        panel.revalidate();
        new SwingWorkerWithContext<DataTable, Void>() {
            @Override
            protected DataTable doInBackgroundWithContext() throws Exception {
                return getDataTable(value.get());
            }

            @Override
            protected void doneWithContext() {
                DataTable dt = null;
                String errorMessage = null;
                try {
                    dt = super.get();
                } catch (InterruptedException | ExecutionException e) {
                    errorMessage = "Error during fetching data from database, reason: " + e.getMessage();
                    LOGGER.warn(errorMessage, e);
                }

                panel.removeAll();

                if (errorHappened(errorMessage)) {
                    final JTextArea textArea = new JTextArea(errorMessage);
                    textArea.setLineWrap(true);
                    textArea.setEnabled(false);
                    textArea.setDisabledTextColor(Color.RED);
                    textArea.setOpaque(false);
                    panel.add(upperPanel, BorderLayout.NORTH);
                    panel.add(textArea, BorderLayout.CENTER);
                } else {
                    final BufferedDataTableView dataView = new BufferedDataTableView(dt) {
                        private static final long serialVersionUID = -5277482218273475032L;

                        @Override
                        public String getName() {
                            return "Table Preview";
                        }
                    };
                    dataView.setName("Table Preview");
                    panel.add(upperPanel, BorderLayout.NORTH);
                    panel.add(dataView, BorderLayout.CENTER);
                    panel.setName(dataView.getName());
                }

                panel.repaint();
                panel.revalidate();
            }

            private boolean errorHappened(final String errorMessage) {
                return errorMessage != null;
            }
        }.execute();
    }

    private DataTable getDataTable(final int cacheNoRows)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {
        final DBSession dbSession = getDBSession();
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
        final SQLQuery limitQuery =
            dbSession.getDialect().dataManipulation().createLimitQuery(getData().getQuery(), cacheNoRows);
        return reader.read(function, new ExecutionMonitor(), limitQuery,
            externalToKnime.resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbSession.getDBType()),
                DataTypeMappingDirection.EXTERNAL_TO_KNIME));
    }

}
