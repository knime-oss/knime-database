/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.knime.core.data.DataTable;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.container.ContainerTable;
import org.knime.core.node.BufferedDataContainer;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.DefaultNodeProgressMonitor;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.Node;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeModel;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortObjectZipInputStream;
import org.knime.core.node.port.PortObjectZipOutputStream;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.PortTypeRegistry;
import org.knime.core.node.workflow.BufferedDataTableView;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.node.workflow.SingleNodeContainer;
import org.knime.core.node.workflow.virtual.parchunk.VirtualParallelizedChunkPortObjectInNodeFactory;
import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBRowOutput;
import org.knime.database.api.DBTableSpec;
import org.knime.database.api.agent.session.DBSessionID;
import org.knime.database.api.agent.session.DBSessionInformation;
import org.knime.database.api.metadata.model.DBColumn;
import org.knime.database.api.reader.DBReader;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 * {@link PortObject} implementation that contains {@link DBSessionInformation} to connect to a database and a
 * {@link DBDataObject} that represents a data object within the database.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDataPortObject extends DBSessionPortObject {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDataPortObject.class);

    /**
     * Database port type.
     */
    @SuppressWarnings("hiding")
    public static final PortType TYPE = PortTypeRegistry.getInstance().getPortType(DBDataPortObject.class);

    /**
     * Database type for optional ports.
     */
    @SuppressWarnings("hiding")
    public static final PortType TYPE_OPTIONAL =
        PortTypeRegistry.getInstance().getPortType(DBDataPortObject.class, true);

    /**
     * A serializer for {@link DBSessionPortObject}s.
     *
     * @author Tobias Koetter, KNIME
     * @noreference This class is not intended to be referenced by clients.
     */
    public static class Serializer extends PortObjectSerializer<DBDataPortObject> {

        /**
         * {@inheritDoc}
         */
        @Override
        public void savePortObject(final DBDataPortObject portObject, final PortObjectZipOutputStream out,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            //nothing to save
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DBDataPortObject loadPortObject(final PortObjectZipInputStream in, final PortObjectSpec spec,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)spec;
            return new DBDataPortObject(dbSpec.getSessionID(), dbSpec.getData());
        }

    }

    /**
     *
     */
    protected final DBDataObject m_data;

    /**
     * @param sessionID {@link DBSessionID}
     * @param data {@link DBDataObject}
     */
    public DBDataPortObject(final DBSessionID sessionID, final DBDataObject data) {
        super(sessionID);
        if (data == null) {
            throw new NullPointerException("data must not be null");
        }
        m_data = data;
    }

    /**
     * @return the data
     */
    public DBDataObject getData() {
        return m_data;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getSummary() {
        return "Connection id " + getSessionInformation().getID();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PortObjectSpec getSpec() {
        return new DBDataPortObjectSpec(getSessionID(), getData());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JComponent[] getViews() {
        return new JComponent[]{tablePreviewView(), getDBSessionInfoView(), new DBDataObjectView(m_data)};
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
        final JButton b = new JButton("Cache no. of rows: ");
        final JPanel p = new JPanel(new FlowLayout());
        final JTextField cacheRows = new JTextField("100");
        cacheRows.setMinimumSize(new Dimension(50, 20));
        cacheRows.setPreferredSize(new Dimension(50, 20));
        p.add(b);
        p.add(cacheRows);
        panel.setName(dataView.getName());
        panel.add(p, BorderLayout.NORTH);
        panel.add(dataView, BorderLayout.CENTER);
        //store the NodeContext to explicitly set the NodeContext when the fetch rows button is pressed
        final NodeContext nodeContext = NodeContext.getContext();
        b.addActionListener(new ActionListener() {
            /** {@inheritDoc} */
            @Override
            public void actionPerformed(final ActionEvent e) {
                //explicitly set the NodeContext to get the current workflow user that is used in Kerberos secured
                //db connection
                NodeContext.pushContext(nodeContext);
                try {
                    loadTablePreview(panel, p, cacheRows);
                } finally {
                    //remove the previously set NodeContext
                    NodeContext.removeLastContext();
                }
            }
        });

        return panel;
    }

    private void loadTablePreview(final JComponent panel, final JPanel p, final JTextField cacheRows) {
        final AtomicInteger value = new AtomicInteger(100);
        try {
            int v = Integer.parseInt(cacheRows.getText().trim());
            value.set(v);
        } catch (NumberFormatException nfe) {
            cacheRows.setText(Integer.toString(value.get()));
        }
        panel.removeAll();
        panel.add(new JLabel("Fetching " + value.get() + " rows from database..."), BorderLayout.NORTH);
        panel.repaint();
        panel.revalidate();
        new SwingWorkerWithContext<DataTable, Void>() {
            /** {@inheritDoc} */
            @Override
            protected DataTable doInBackgroundWithContext() throws Exception {
                return getDataTable(value.get());
            }

            /** {@inheritDoc} */
            @Override
            protected void doneWithContext() {
                DataTable dt = null;
                try {
                    dt = super.get();
                } catch (ExecutionException | InterruptedException e  ) {
                    LOGGER.warn("Error during fetching data from database, reason: " + e.getMessage(), e);
                }

                @SuppressWarnings("serial")
                final BufferedDataTableView dataView2 = new BufferedDataTableView(dt) {
                    /** {@inheritDoc} */
                    @Override
                    public String getName() {
                        return "Table Preview";
                    }
                };
                dataView2.setName("Table Preview");
                panel.removeAll();
                panel.add(p, BorderLayout.NORTH);
                panel.add(dataView2, BorderLayout.CENTER);
                panel.setName(dataView2.getName());
                panel.repaint();
                panel.revalidate();
            }
        }.execute();
    }

    /**
     * @return underlying data
     */
    private DataTable getDataTable(final int cacheNoRows) {
        try {
            final DBReader reader = getDBSession().getDBReader();
            final DBTypeConverterRegistry typeConverterRegistry = getDBSession().getTypeConverterRegistry();

            DBTableSpec dbTableSpec = getData().getDBTableSpec();
            DBColumn[] columns = dbTableSpec.getColumns();
            DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[columns.length];

            for (int i = 0; i < columns.length; i++) {

                DB2KNIMETypeConverterFactory db2KnimeConverter =
                    typeConverterRegistry.getDB2KnimeDefaultConverter(columns[i].getColumnType());

                converterFactories[i] = db2KnimeConverter;
            }

            @SuppressWarnings({"unchecked", "rawtypes"})
            NodeFactory<NodeModel> dummyFactory =
                (NodeFactory)new VirtualParallelizedChunkPortObjectInNodeFactory(new PortType[0]);
            ExecutionContext exec = new ExecutionContext(new DefaultNodeProgressMonitor(), new Node(dummyFactory),
                SingleNodeContainer.MemoryPolicy.CacheOnDisc, new HashMap<Integer, ContainerTable>());

            reader.readTable(new ExecutionMonitor(), getData().getQuery(), null, converterFactories);

            exec.setMessage("Execute query...");
            try (final DBRowOutput rowOutput =
                reader.readTable(exec, getData().getQuery(), new BinaryObjectCellFactory(exec), converterFactories);) {
                exec.setMessage("Reading rows from db...");
                final BufferedDataContainer container = exec.createDataContainer(rowOutput.getKNIMETableSpec());
                long counter = 0;
                while (rowOutput.hasNext() && counter < cacheNoRows) {
                    container.addRowToTable(rowOutput.next());
                    exec.setMessage(++counter + " rows read from db");
                }
                container.close();
                return container.getTable();
            }

        } catch (Throwable t) {
            LOGGER.error("Could not fetch data from database, reason: " + t.getMessage(), t);
            return null;
        }
    }

}
