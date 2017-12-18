/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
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
import org.knime.core.node.NodeModel;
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
import org.knime.database.api.metadata.model.DBColumn;
import org.knime.database.api.reader.DBReader;
import org.knime.database.api.session.DBSessionID;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class DBDataWithReadingPortObject extends DBDataPortObject {

    /**
     * Database port type.
     */
    @SuppressWarnings("hiding")
    public static final PortType TYPE = PortTypeRegistry.getInstance().getPortType(DBDataWithReadingPortObject.class);

    /**
     * Database type for optional ports.
     */
    @SuppressWarnings("hiding")
    public static final PortType TYPE_OPTIONAL =
        PortTypeRegistry.getInstance().getPortType(DBDataWithReadingPortObject.class, true);

    /**
     * Constructor for class DBDataWithReadingPortObject.
     *
     * @param sessionID
     * @param data
     */
    public DBDataWithReadingPortObject(final DBSessionID sessionID, final DBDataObject data) {
        super(sessionID, data);
    }

    /**
     * A serializer for {@link DBSessionPortObject}s.
     *
     * @author Tobias Koetter, KNIME
     * @noreference This class is not intended to be referenced by clients.
     */
    public static class Serializer extends PortObjectSerializer<DBDataWithReadingPortObject> {

        /**
         * {@inheritDoc}
         */
        @Override
        public void savePortObject(final DBDataWithReadingPortObject portObject, final PortObjectZipOutputStream out,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            //nothing to save
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DBDataWithReadingPortObject loadPortObject(final PortObjectZipInputStream in, final PortObjectSpec spec,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)spec;
            return new DBDataWithReadingPortObject(dbSpec.getSessionID(), dbSpec.getData());
        }

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JComponent[] getViews() {
        return new JComponent[]{firstPanel(), getDBSessionInfoView(), new DBDataObjectView(m_data)};
    }

    private JPanel firstPanel() {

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
                } catch (ExecutionException ee) {
                    //                    LOGGER.warn("Error during fetching data from "
                    //                        + "database, reason: " + ee.getMessage(), ee);
                } catch (InterruptedException ie) {
                    //                    LOGGER.warn("Error during fetching data from "
                    //                        + "database, reason: " + ie.getMessage(), ie);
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
            //            LOGGER.error("Could not fetch data from database, reason: "
            //                    + t.getMessage(), t);
            return null;
        }
    }

}
