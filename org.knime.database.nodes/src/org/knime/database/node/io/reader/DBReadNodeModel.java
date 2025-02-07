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

package org.knime.database.node.io.reader;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.BufferedDataTableRowOutput;
import org.knime.core.node.streamable.PartitionInfo;
import org.knime.core.node.streamable.PortInput;
import org.knime.core.node.streamable.PortObjectInput;
import org.knime.core.node.streamable.PortOutput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.node.streamable.StreamableOperator;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * The {@code NodeModel} for the database reader node.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBReadNodeModel extends DBNodeModel {

    private static final int PROGRESS_ROW_COUNT = 100;

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBReadNodeModel.class);

    private DataTableSpec m_dataTableSpec;

    private ProductionPath[] m_productionPaths;

    private DBTableSpec m_dbTableSpec;

    /**
     * Default Constructor.
     */
    protected DBReadNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{BufferedDataTable.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);
        final DBTableSpec tableSpec = dbPortSpec.getData().getDBTableSpec();
        m_dbTableSpec = dbPortSpec.getData().getDBTableSpec();
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbPortSpec.getDBSession().getDBType());
        m_productionPaths = dbPortSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .getProductionPathsFor(tableSpec.toExternalDataTableSpec());
        m_dataTableSpec = DBMetaDataHelper.createKNIMETableSpec(tableSpec, m_productionPaths);

        return new PortObjectSpec[]{m_dataTableSpec};
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return createOperator();
    }

    private StreamableOperator createOperator() {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputPorts, final PortOutput[] outputPorts,
                final ExecutionContext exec) throws Exception {

                assert inputPorts.length == 1 : "An input port must be provided.";

                LOGGER.debug("Preparing to read from database");

                final RowOutput rowOutput = (RowOutput)outputPorts[0]; // data output port
                exec.setMessage("Execute query...");
                final ReaderFunction<RowOutput> function = output -> {
                    exec.setMessage("Reading rows from database...");
                    try {
                        long counter = 0;
                        while (output.hasNext()) {
                            rowOutput.push(output.next());
                            if (++counter % PROGRESS_ROW_COUNT == 0) {
                                //show progress only every 100 rows since it is expensive
                                exec.setMessage(counter + " row(s) have been read from the database.");
                            }
                        }
                        return rowOutput;
                    } catch (InterruptedException e) {
                        throw new CanceledExecutionException();
                    }
                };

                final PortObjectInput dbDataPortInput = (PortObjectInput)inputPorts[0]; // session data input port

                final DBDataPortObject dbDataPortObject = (DBDataPortObject)dbDataPortInput.getPortObject();

                final DBSession session = dbDataPortObject.getDBSession();
                //use the db table spec and production paths from configure also during execution in case they
                //have changed (see AP-10964)
                session.getAgent(DBReader.class).read(exec, FileStoreFactoryCreator.createFileStoreFactoryCreator(exec),
                    function, dbDataPortObject.getData().getQuery(), m_dbTableSpec, m_productionPaths);

                rowOutput.close();
            }
        };
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBDataPortObject dbObject = (DBDataPortObject)inObjects[0];
        final PortObjectInput dbPortObject = new PortObjectInput(dbObject);
        final BufferedDataTableRowOutput output =
            new BufferedDataTableRowOutput(exec.createDataContainer(m_dataTableSpec));
        createOperator().runFinal(new PortInput[]{dbPortObject}, new PortOutput[]{output}, exec);
        return new BufferedDataTable[]{output.getDataTable()};
    }

    @Override
    protected void resetInternal() {
        m_dataTableSpec = null;
        m_productionPaths = null;
        m_dbTableSpec = null;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        //nothing to save
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        //nothing to validate
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        //nothing to load
    }
}
