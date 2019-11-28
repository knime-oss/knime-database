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

package org.knime.database.node.io;

import static org.knime.core.data.DataTableSpec.getUniqueColumnName;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.inactive.InactiveBranchPortObject;
import org.knime.core.node.port.inactive.InactiveBranchPortObjectSpec;
import org.knime.core.node.streamable.BufferedDataTableRowOutput;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.InputPortRole;
import org.knime.core.node.streamable.PartitionInfo;
import org.knime.core.node.streamable.PortInput;
import org.knime.core.node.streamable.PortObjectInput;
import org.knime.core.node.streamable.PortObjectOutput;
import org.knime.core.node.streamable.PortOutput;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.node.streamable.StreamableOperator;
import org.knime.core.node.util.filter.NameFilterConfiguration.FilterResult;
import org.knime.core.node.util.filter.column.DataColumnSpecFilterConfiguration;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.WriterParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialect.DataManipulationLanguage;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Node model class for database manipulation nodes.
 *
 * @author Mor Kalla
 * @param <P> {@link WriterParameters} for {@link DBWriter} execution methods
 */
public abstract class DBManipulationNodeModel<P extends WriterParameters> extends DBNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBManipulationNodeModel.class);

    private final DBManipulationConfig m_config;

    private final String m_typeName;

    private DBDataPortObjectSpec m_dataPortOutputSpec;

    /**
     * Creates parameters for {@link DBWriter}.
     *
     * @param uiParameters the setting from UI
     * @param inputData the {@link InputData} object
     * @param setColumns the UI selected set columns
     * @param whereColumns the UI selected where columns
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @param statusListener the optional instance of {@link DMLStatusListener} to handle result of database
     *            manipulation
     * @return the created {@link WriterParameters} to work with {@link DBWriter}
     */
    protected abstract P createParameters(UIParameters uiParameters, InputData inputData, String[] setColumns,
        String[] whereColumns, DataTypeMappingConfiguration<SQLType> knimeToExternal, DMLStatusListener statusListener);

    /**
     * Executes {@link DBWriter} with the specific method.
     *
     * @param exec {@link ExecutionMonitor} from the node
     * @param session {@link DBSession}
     * @param writer {@link DBWriter} from the database session
     * @param params {@link WriterParameters} for writer execution
     * @param table {@link DefaultDBTable} a valid table name from database
     *
     * @return {@link DMLResult} result after execution
     * @throws Exception if {@link SQLException}, {@link CanceledExecutionException} or any unexpected issue happens
     */
    protected abstract DMLResult executeWriter(ExecutionMonitor exec, DBSession session, DBWriter writer, P params,
        DefaultDBTable table) throws Exception;

    /**
     * Constructs a {@link DBManipulationNodeModel} object.
     *
     * @param config the given {@link DBManipulationConfig} to help save load and validate data.
     * @param statusColumnPrefix prefix value for the additional columns (status + warning)
     *
     */
    public DBManipulationNodeModel(final DBManipulationConfig config, final String statusColumnPrefix) {
        super(new PortType[]{BufferedDataTable.TYPE, DBSessionPortObject.TYPE},
            new PortType[]{BufferedDataTable.TYPE, DBDataPortObject.TYPE});
        m_config = config;
        m_typeName = statusColumnPrefix;
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DataTableSpec tableSpec = DBNodeModelHelper.asDataTableSpec(inSpecs[0]);

        final DBSessionPortObjectSpec sessionSpec = DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[1]);

        final DBSession session = sessionSpec.getDBSession();

        //TODO AP-9266: add supports manipulation checking here.

        if (StringUtils.isBlank(m_config.getTableSelector().getTable())) {
            throw new InvalidSettingsException("Configure node and enter a valid table name.");
        }

        validateColumnsSettings(tableSpec);

        final DataTableSpec dataOutputSpec =
            isShowStatus() ? new DataTableSpec(tableSpec, createStatusAndErrorTableSpec(tableSpec)) : tableSpec;

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = sessionSpec.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(m_config.getKnimeToExternalMapping().getDataTypeMappingConfiguration(mappingService));

        if (!knimeToExternal.isValid()) {
            throw new InvalidSettingsException("The data type mapping configuration is not valid.");
        }

        final DataTypeMappingConfiguration<SQLType> externalToKnime = sessionSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);

        final PortObjectSpec dbDataOutputSpec;
        if (m_config.getDisableDbDataPort().getBooleanValue()) {
            dbDataOutputSpec = InactiveBranchPortObjectSpec.INSTANCE;
        } else {
            m_dataPortOutputSpec =
                    DBDataPortObjectSpec.create(exec, session.getID(),
                        DataTypeMappingConfigurationData.from(knimeToExternal),
                        DataTypeMappingConfigurationData.from(externalToKnime), () -> createDbDataObject(exec, session,
                            externalToKnime, m_config.getTableSelector().getSchema(),
                            m_config.getTableSelector().getTable()));
            dbDataOutputSpec = m_dataPortOutputSpec;
        }

        return new PortObjectSpec[]{dataOutputSpec, dbDataOutputSpec};
    }

    private boolean isShowStatus() {
        return m_config.getShowStatus().getBooleanValue();
    }

    /**
     * Method that returns the {@link DBDataObject}.
     *
     * @param exec {@link ExecutionMonitor} to provide progress or cancellation
     * @param session {@link DBSession}
     * @param externalToKnime database type to KNIME type mapping
     * @param schemaName optional schema name
     * @param tableName table name
     * @return {@link DBDataObject} that represents the database table
     * @throws CanceledExecutionException if the operation has been canceled
     * @throws InvalidSettingsException if a setting is not valid e.g. the table does not exist
     * @throws SQLException if an DB exception occurs
     */
    protected DBDataObject createDbDataObject(final ExecutionMonitor exec, final DBSession session,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final String schemaName, final String tableName)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {

        final DataManipulationLanguage dialect = session.getDialect().dataManipulation();

        final SQLQuery query = dialect.createSelectStatement(schemaName, tableName);

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, query, externalToKnime);
    }

    private DataTableSpec createStatusAndErrorTableSpec(final DataTableSpec dataSpec) {
        return new DataTableSpec(
            new DataColumnSpecCreator(getUniqueColumnName(dataSpec, m_typeName + "Status"), IntCell.TYPE).createSpec(),
            new DataColumnSpecCreator(getUniqueColumnName(dataSpec, m_typeName + "Error"), StringCell.TYPE)
                .createSpec());
    }

    /**
     * Validates column settings for the given data-table specification.
     *
     * @param tableSpec the given input {@link DataTableSpec}
     * @throws InvalidSettingsException if invalid input columns have been found
     */
    protected void validateColumnsSettings(final DataTableSpec tableSpec) throws InvalidSettingsException {

        final DataColumnSpecFilterConfiguration setCols;
        final FilterResult setFilters;
        if (m_config.isSetColumnsAllowed()) {
            setCols = m_config.getSetColumns();
            setFilters = setCols.applyTo(tableSpec);
        } else {
            setCols = null;
            setFilters = null;
        }

        final DataColumnSpecFilterConfiguration whereCols;
        final FilterResult whereFilters;
        if (m_config.isWhereColumnsAllowed()) {
            whereCols = m_config.getWhereColumns();
            whereFilters = whereCols.applyTo(tableSpec);
        } else {
            whereCols = null;
            whereFilters = null;
        }

        if (hasInvalidIncludedColumn(setCols, setFilters)) {
            throw new InvalidSettingsException("Set column list contains invalid column(s)!");
        }
        if (hasInvalidIncludedColumn(whereCols, whereFilters)) {
            throw new InvalidSettingsException("Where column list contains invalid column(s)!");
        }

        final List<String> includedSetColumns =
            setFilters != null ? Arrays.asList(setFilters.getIncludes()) : Collections.emptyList();
        if (setFilters != null && includedSetColumns.isEmpty()) {
            throw new InvalidSettingsException("No SET column selected!");
        }

        final List<String> includedWhereColumns =
            whereFilters != null ? Arrays.asList(whereFilters.getIncludes()) : Collections.emptyList();
        if (whereFilters != null && includedWhereColumns.isEmpty()) {
            throw new InvalidSettingsException("No WHERE column selected!");
        }

        if (hasDuplicateColumns(setFilters, includedSetColumns, whereFilters, includedWhereColumns)) {
            throw new InvalidSettingsException("SET and WHERE column list contains duplicate columns!");
        }
    }

    private static boolean hasInvalidIncludedColumn(final DataColumnSpecFilterConfiguration cols,
        final FilterResult filters) {
        if (cols == null || filters == null) {
            return false;
        }
        return cols.isEnforceInclusion() && filters.getRemovedFromIncludes().length != 0;
    }

    private static boolean hasDuplicateColumns(final FilterResult setFilters, final List<String> includedSetColumns,
        final FilterResult whereFilters, final List<String> includedWhereColumns) {
        return whereFilters != null && setFilters != null
            && !Collections.disjoint(includedSetColumns, includedWhereColumns);
    }

    @Override
    public InputPortRole[] getInputPortRoles() {
        return new InputPortRole[]{InputPortRole.NONDISTRIBUTED_STREAMABLE, InputPortRole.NONDISTRIBUTED_NONSTREAMABLE};
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputPorts, final PortOutput[] outputPorts,
                final ExecutionContext exec) throws Exception {
                assert inputPorts.length == 2 : "Two input ports must be provided.";
                LOGGER.debug("Preparing for a database manipulation");
                final RowInput rowInput = (RowInput)inputPorts[0]; // input data port
                final PortObjectInput sessionPortInput = (PortObjectInput)inputPorts[1]; // database session input port
                final RowOutput dataOutput = (RowOutput)outputPorts[0]; // output data port
                final PortObjectOutput dbDataOutput = (PortObjectOutput)outputPorts[1]; // output database data port
                final DBSessionPortObject sessionPortObject = (DBSessionPortObject)sessionPortInput.getPortObject();
                executeStreamable(rowInput, -1, sessionPortObject, dataOutput, false, dbDataOutput, exec);
            }
        };
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        final BufferedDataTable inTable = (BufferedDataTable)inData[0];
        final DataTableRowInput dataInput = new DataTableRowInput(inTable);
        final DataTableSpec tableSpec = dataInput.getDataTableSpec();
        final DBSessionPortObject sessionPort = (DBSessionPortObject)inData[1];
        final BufferedDataTableRowOutput dataOutput = isShowStatus()
            ? new BufferedDataTableRowOutput(exec.createDataContainer(createStatusAndErrorTableSpec(tableSpec))) : null;
        final PortObjectOutput dbDataOutput = new PortObjectOutput();
        executeStreamable(dataInput, inTable.size(), sessionPort, dataOutput, true, dbDataOutput, exec);
        return new PortObject[]{
            dataOutput == null ? inTable : exec.createJoinedTable(inTable, dataOutput.getDataTable(), exec),
            dbDataOutput.getPortObject()};
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadValidatedSettingsFrom(settings);
    }

    @Override
    protected void resetInternal() {
        m_dataPortOutputSpec = null;
    }

    private void addExistingWarningsToNode(final DMLResult result) {
        if (result.hasWarnings()) {
            final String warningMessage = String.join("\n", result.getWarnings());
            setWarningMessage(warningMessage);
        }
    }

    private void executeStreamable(final RowInput rowInput, final long size,
        final DBSessionPortObject sessionPortObject, final RowOutput dataOutput, final boolean statusOutputOnly,
        final PortObjectOutput dbDataOutput, final ExecutionMonitor exec) throws Exception {
        final DBSession session = sessionPortObject.getDBSession();

        final DefaultDBTable table =
            new DefaultDBTable(m_config.getTableSelector().getTable(), m_config.getTableSelector().getSchema());
        final DataTableSpec inSpec = rowInput.getDataTableSpec();
        final InputData inputData = new InputData(rowInput, size);
        final int batchSize = m_config.getBatchSize().getIntValue();
        final boolean failOnError = m_config.getFailOnError().getBooleanValue();
        final UIParameters uiParameters = new UIParameters(batchSize, failOnError);

        final String[] includedWhereColumns =
            m_config.isWhereColumnsAllowed() ? m_config.getWhereColumns().applyTo(inSpec).getIncludes() : new String[0];
        final String[] includedSetColumns =
            m_config.isSetColumnsAllowed() ? m_config.getSetColumns().applyTo(inSpec).getIncludes() : new String[0];

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = sessionPortObject.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(m_config.getKnimeToExternalMapping().getDataTypeMappingConfiguration(mappingService));

        final DMLStatusListener statusListener = dataOutput == null ? null // Forced line break.
            : isShowStatus() // Forced line break.
                ? statusOutputOnly // Forced line break.
                    ? StreamingDMLStatusListener.forStreamingStatusOnly(dataOutput)
                    : StreamingDMLStatusListener.forStreamingInputWithStatus(dataOutput)
                : StreamingDMLStatusListener.forStreamingUnchangedInput(dataOutput);

        final P params = createParameters(uiParameters, inputData, includedSetColumns, includedWhereColumns,
            knimeToExternal, statusListener);

        final DMLResult result = executeWriter(exec, session, session.getAgent(DBWriter.class), params, table);

        addExistingWarningsToNode(result);

        if (m_config.getDisableDbDataPort().getBooleanValue()) {
            dbDataOutput.setPortObject(InactiveBranchPortObject.INSTANCE);
        } else {
            final DBDataObject data = m_dataPortOutputSpec != null ? m_dataPortOutputSpec.getData()
                : createDbDataObject(exec, session,
                    sessionPortObject.getExternalToKnimeTypeMapping().resolve(mappingService,
                        DataTypeMappingDirection.EXTERNAL_TO_KNIME),
                    m_config.getTableSelector().getSchema(), m_config.getTableSelector().getTable());

            dbDataOutput.setPortObject(new DBDataPortObject(sessionPortObject, data));
        }

        if (dataOutput != null) {
            // close output port
            dataOutput.close();
        }
    }
}
