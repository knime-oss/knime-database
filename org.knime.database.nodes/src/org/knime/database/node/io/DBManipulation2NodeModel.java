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
 *   Jun 16, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.io;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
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
import org.knime.core.webui.node.impl.WebUINodeConfiguration;
import org.knime.core.webui.node.impl.WebUINodeModel;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.WriterParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialect.DataManipulationLanguage;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.io.DBManipulation2NodeSettings.ActionOnDatabaseError;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils.FilterType;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;
import org.knime.node.parameters.widget.choices.filter.ColumnFilter;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @param <S> Node settings
 * @param <P> Writer parameters
 */
@SuppressWarnings("restriction")
public abstract class DBManipulation2NodeModel<S extends DBManipulation2NodeSettings, P extends WriterParameters>
    extends WebUINodeModel<S> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBManipulation2NodeModel.class);

    private DBDataPortObjectSpec m_dataPortOutputSpec;

    /**
     * @param configuration
     * @param modelSettingsClass
     */
    protected DBManipulation2NodeModel(final WebUINodeConfiguration configuration, final Class<S> modelSettingsClass) {
        super(configuration, modelSettingsClass);
    }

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
        DBTable table) throws Exception;

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final S modelSettings)
        throws InvalidSettingsException {
        final DataTableSpec tableSpec = DBNodeModelHelper.asDataTableSpec(inSpecs[0]);

        final DBSessionPortObjectSpec sessionSpec = DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[1]);

        final DBSession session = sessionSpec.getDBSession();

        if (StringUtils.isBlank(modelSettings.m_tableSelection.m_tableName)) {
            throw new InvalidSettingsException("Configure node and enter a valid table name.");
        }

        validateColumnsSettings(tableSpec, modelSettings);

        final DataTableSpec dataOutputSpec = getDataOutputSpec(modelSettings, tableSpec);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = sessionSpec.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(createOutputMapping(mappingService, modelSettings));

        if (!knimeToExternal.isValid()) {
            throw new InvalidSettingsException("The data type mapping configuration is not valid.");
        }

        final DataTypeMappingConfiguration<SQLType> externalToKnime = sessionSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);

        final PortObjectSpec dbDataOutputSpec;
        if (modelSettings.m_disablePort) {
            dbDataOutputSpec = InactiveBranchPortObjectSpec.INSTANCE;
        } else {
            m_dataPortOutputSpec = DBDataPortObjectSpec
                .create(exec, session.getID(), DataTypeMappingConfigurationData.from(knimeToExternal),
                    DataTypeMappingConfigurationData.from(externalToKnime),
                    () -> createDbDataObject(exec, session, externalToKnime,
                        new DefaultDBTable(modelSettings.m_tableSelection.m_tableName,
                            modelSettings.m_tableSelection.m_schemaName,
                            modelSettings.m_tableSelection.m_catalogName)));
            dbDataOutputSpec = m_dataPortOutputSpec;
        }

        return new PortObjectSpec[]{dataOutputSpec, dbDataOutputSpec};
    }

    private DataTableSpec getDataOutputSpec(final S modelSettings, final DataTableSpec tableSpec) {
        if (modelSettings.m_appendStatus && modelSettings.m_appendError) {
            return new DataTableSpec(tableSpec, StreamingDMLStatusListener
                .createStatusAndErrorTableSpec(modelSettings.m_statusColumn, modelSettings.m_errorColumn, tableSpec));
        } else if (modelSettings.m_appendStatus) {
            return new DataTableSpec(tableSpec,
                StreamingDMLStatusListener.createStatusTableSpec(modelSettings.m_statusColumn, tableSpec));
        } else if (modelSettings.m_appendError) {
            return new DataTableSpec(tableSpec,
                StreamingDMLStatusListener.createErrorTableSpec(modelSettings.m_errorColumn, tableSpec));
        } else {
            return tableSpec;
        }
    }

    private DataTypeMappingConfiguration<SQLType> createOutputMapping(
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService, final S settings)
        throws InvalidSettingsException {
        final var mapping = mappingService.createMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        final var nameSettings = settings.m_outputMapping.m_byNameSettings;
        for (int i = 0; i < nameSettings.length; i++) {
            mapping.addRule(nameSettings[i].getFromColName(), nameSettings[i].getFilterType() == FilterType.REGEX,
                nameSettings[i].getFromType(), nameSettings[i].getConsumptionPath(mappingService));
        }
        final var typeSettings = settings.m_outputMapping.m_byTypeSettings;
        for (int i = 0; i < typeSettings.length; i++) {
            mapping.addRule(typeSettings[i].getFromType(), typeSettings[i].getConsumptionPath(mappingService));
        }

        return mapping;
    }

    static ConsumptionPath getConsumptionPath(
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService, final DataType dataType,
        final String path) throws InvalidSettingsException {
        return mappingService.getConsumptionPathsFor(dataType).stream()
            .filter(cpath -> String.format("%s;%s", cpath.getConverterFactory().getIdentifier(),
                cpath.getConsumerFactory().getIdentifier()).equals(path))
            .findFirst()
            .orElseThrow(() -> new InvalidSettingsException(String.format("No consumption path found for %s", path)));
    }

    @Override
    public InputPortRole[] getInputPortRoles() {
        return new InputPortRole[]{InputPortRole.NONDISTRIBUTED_STREAMABLE, InputPortRole.NONDISTRIBUTED_NONSTREAMABLE};
    }

    @Override
    protected void reset() {
        m_dataPortOutputSpec = null;
    }

    @Override
    protected StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs, final S modelSettings) throws InvalidSettingsException {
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
                executeStreamable(rowInput, -1, sessionPortObject, dataOutput, dbDataOutput, exec, modelSettings,
                    false);
            }
        };
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec, final S modelSettings)
        throws Exception {
        final BufferedDataTable inTable = (BufferedDataTable)inObjects[0];
        final DataTableRowInput dataInput = new DataTableRowInput(inTable);
        final DataTableSpec tableSpec = dataInput.getDataTableSpec();
        final DBSessionPortObject sessionPort = (DBSessionPortObject)inObjects[1];
        final BufferedDataTableRowOutput dataOutput = getDataOutput(modelSettings, tableSpec, exec);
        final PortObjectOutput dbDataOutput = new PortObjectOutput();
        executeStreamable(dataInput, inTable.size(), sessionPort, dataOutput, dbDataOutput, exec, modelSettings, true);
        return new PortObject[]{
            dataOutput == null ? inTable : exec.createJoinedTable(inTable, dataOutput.getDataTable(), exec),
            dbDataOutput.getPortObject()};
    }

    private BufferedDataTableRowOutput getDataOutput(final S modelSettings, final DataTableSpec tableSpec,
        final ExecutionContext exec) {
        if (modelSettings.m_appendStatus && modelSettings.m_appendError) {
            return new BufferedDataTableRowOutput(exec.createDataContainer(StreamingDMLStatusListener
                .createStatusAndErrorTableSpec(modelSettings.m_statusColumn, modelSettings.m_errorColumn, tableSpec)));
        } else if (modelSettings.m_appendStatus) {
            return new BufferedDataTableRowOutput(exec.createDataContainer(
                StreamingDMLStatusListener.createStatusTableSpec(modelSettings.m_statusColumn, tableSpec)));
        } else if (modelSettings.m_appendError) {
            return new BufferedDataTableRowOutput(exec.createDataContainer(
                StreamingDMLStatusListener.createErrorTableSpec(modelSettings.m_errorColumn, tableSpec)));
        } else {
            return null;
        }
    }

    private void executeStreamable(final RowInput rowInput, final long size,
        final DBSessionPortObject sessionPortObject, final RowOutput dataOutput, final PortObjectOutput dbDataOutput,
        final ExecutionMonitor exec, final S modelSettings, final boolean outputOnly) throws Exception {
        final DBSession session = sessionPortObject.getDBSession();

        final DataTableSpec inSpec = rowInput.getDataTableSpec();
        final InputData inputData = new InputData(rowInput, size);
        final int batchSize = modelSettings.m_batchSize;
        final boolean failOnError = modelSettings.m_actionOnDBError == ActionOnDatabaseError.FAIL;
        final UIParameters uiParameters = new UIParameters(batchSize, failOnError);

        final String[] includedWhereColumns = modelSettings.m_allowWhereColumns
            ? modelSettings.m_whereDataColumns.filterFromFullSpec(inSpec) : new String[0];
        final String[] includedSetColumns =
            modelSettings.m_allowSetColumns ? modelSettings.m_setDataColumns.filterFromFullSpec(inSpec) : new String[0];

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = sessionPortObject.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(createOutputMapping(mappingService, modelSettings));

        final DMLStatusListener statusListener = getDMLStatusListener(modelSettings, dataOutput, outputOnly);

        final P params = createParameters(uiParameters, inputData, includedSetColumns, includedWhereColumns,
            knimeToExternal, statusListener);

        final DMLResult result = executeWriter(exec, session, session.getAgent(DBWriter.class), params,
            new DefaultDBTable(modelSettings.m_tableSelection.m_tableName, modelSettings.m_tableSelection.m_schemaName,
                modelSettings.m_tableSelection.m_catalogName));

        addExistingWarningsToNode(result);

        if (modelSettings.m_disablePort) {
            dbDataOutput.setPortObject(InactiveBranchPortObject.INSTANCE);
        } else {
            final DBDataObject data = m_dataPortOutputSpec != null ? m_dataPortOutputSpec.getData()
                : createDbDataObject(exec, session,
                    sessionPortObject.getExternalToKnimeTypeMapping().resolve(mappingService,
                        DataTypeMappingDirection.EXTERNAL_TO_KNIME),
                    new DefaultDBTable(modelSettings.m_tableSelection.m_tableName,
                        modelSettings.m_tableSelection.m_schemaName, modelSettings.m_tableSelection.m_catalogName));

            dbDataOutput.setPortObject(new DBDataPortObject(sessionPortObject, data));
        }

        if (dataOutput != null) {
            // close output port
            dataOutput.close();
        }
    }

    private DMLStatusListener getDMLStatusListener(final S modelSettings, final RowOutput dataOutput,
        final boolean outputOnly) {
        if (dataOutput == null) {
            return null;
        } else if (modelSettings.m_appendStatus && modelSettings.m_appendError) {
            return outputOnly ? StreamingDMLStatusListener.forStreamingStatusOnly(dataOutput)
                : StreamingDMLStatusListener.forStreamingInputWithStatus(dataOutput);
        } else if (modelSettings.m_appendStatus) {
            return outputOnly ? StreamingDMLStatusListener.forStreamingStatusOnlyWithoutError(dataOutput)
                : StreamingDMLStatusListener.forStreamingInputWithStatusWithoutError(dataOutput);
        } else if (modelSettings.m_appendError) {
            return outputOnly ? StreamingDMLStatusListener.forStreamingErrorOnlyWithoutStatus(dataOutput)
                : StreamingDMLStatusListener.forStreamingInputWithErrorWithoutStatus(dataOutput);
        } else {
            return StreamingDMLStatusListener.forStreamingUnchangedInput(dataOutput);
        }
    }

    /**
     * Method that returns the {@link DBDataObject}.
     *
     * @param exec {@link ExecutionMonitor} to provide progress or cancellation
     * @param session {@link DBSession}
     * @param externalToKnime database type to KNIME type mapping
     * @param table table to manipulate
     * @return {@link DBDataObject} that represents the database table
     * @throws CanceledExecutionException if the operation has been canceled
     * @throws InvalidSettingsException if a setting is not valid e.g. the table does not exist
     * @throws SQLException if an DB exception occurs
     */
    protected DBDataObject createDbDataObject(final ExecutionMonitor exec, final DBSession session,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final DBTable table)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {

        final DataManipulationLanguage dialect = session.getDialect().dataManipulation();

        final SQLQuery query = dialect.createSelectStatement(table);

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, query, externalToKnime);
    }

    private void validateColumnsSettings(final DataTableSpec tableSpec, final S modelSettings)
        throws InvalidSettingsException {

        final ColumnFilter setCols;
        final String[] setFilterColumns;
        if (modelSettings.m_allowSetColumns) {
            setCols = modelSettings.m_setDataColumns;
            setFilterColumns = setCols.filterFromFullSpec(tableSpec);
        } else {
            setCols = null;
            setFilterColumns = null;
        }

        final ColumnFilter whereCols;
        final String[] whereFilterColumns;
        if (modelSettings.m_allowWhereColumns) {
            whereCols = modelSettings.m_whereDataColumns;
            whereFilterColumns = whereCols.filterFromFullSpec(tableSpec);
        } else {
            whereCols = null;
            whereFilterColumns = null;
        }

        if (hasInvalidIncludedColumn(setCols, setFilterColumns, tableSpec)) {
            throw new InvalidSettingsException("Set column list contains invalid column(s)!");
        }
        if (hasInvalidIncludedColumn(whereCols, whereFilterColumns, tableSpec)) {
            throw new InvalidSettingsException("Where column list contains invalid column(s)!");
        }

        if (setFilterColumns != null && setFilterColumns.length == 0) {
            throw new InvalidSettingsException("No SET column selected!");
        }

        if (whereFilterColumns != null && whereFilterColumns.length == 0) {
            throw new InvalidSettingsException("No WHERE column selected!");
        }

        if (hasDuplicateColumns(setFilterColumns, whereFilterColumns)) {
            throw new InvalidSettingsException("SET and WHERE column list contains duplicate columns!");
        }
    }

    private static boolean hasInvalidIncludedColumn(final ColumnFilter cols, final String[] filters,
        final DataTableSpec spec) {
        if (cols == null || filters == null) {
            return false;
        }
        return cols.getMissingSelectedFromFullSpec(spec).length != 0;
    }

    private static boolean hasDuplicateColumns(final String[] setFilters, final String[] whereFilters) {
        if (whereFilters == null || setFilters == null) {
            return false;
        }
        final Set<String> where = Set.of(whereFilters);
        return Arrays.stream(setFilters).anyMatch(where::contains);
    }

    private void addExistingWarningsToNode(final DMLResult result) {
        if (result.hasWarnings()) {
            final String warningMessage = String.join("\n", result.getWarnings());
            setWarningMessage(warningMessage);
        }
    }

    @Override
    protected void validateSettings(final S settings) throws InvalidSettingsException {
        if (StringUtils.isBlank(settings.m_tableSelection.m_tableName)) {
            throw new InvalidSettingsException(SettingsModelDBMetadata.MSG_NO_TABLE_NAME);
        }
        final var nameSettings = settings.m_outputMapping.m_byNameSettings;
        for (final var nameSetting : nameSettings) {
            if (nameSetting.getFromType() == null) {
                throw new InvalidSettingsException("Source type cannot be empty");
            }
            if (StringUtils.isBlank(nameSetting.getToType())) {
                throw new InvalidSettingsException("Mapping to cannot be empty");
            }
        }
        final var typeSettings = settings.m_outputMapping.m_byTypeSettings;
        for (final var typeSetting : typeSettings) {
            if (typeSetting.getFromType() == null) {
                throw new InvalidSettingsException("From type cannot be empty");
            }
            if (StringUtils.isBlank(typeSetting.getToType())) {
                throw new InvalidSettingsException("To type cannot be empty");
            }
        }
    }

}
