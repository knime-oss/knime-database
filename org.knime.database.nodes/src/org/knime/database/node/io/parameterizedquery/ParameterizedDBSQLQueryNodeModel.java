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

package org.knime.database.node.io.parameterizedquery;

import static org.knime.core.node.port.database.DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.BufferedDataTableRowOutput;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.InputPortRole;
import org.knime.core.node.streamable.PartitionInfo;
import org.knime.core.node.streamable.PortInput;
import org.knime.core.node.streamable.PortObjectInput;
import org.knime.core.node.streamable.PortOutput;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.node.streamable.StreamableOperator;
import org.knime.core.util.Pair;
import org.knime.core.util.UniqueNameGenerator;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.agent.reader.InputConfig;
import org.knime.database.agent.reader.OutputConfig;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.io.ParameterizedSQLStatementParser;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * The node model for the parameterized database query node.
 *
 * @author Viktor Buria
 */
public class ParameterizedDBSQLQueryNodeModel extends DBNodeModel implements FlowVariableProvider {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ParameterizedDBSQLQueryNodeModel.class);

    /**
     * Default SQL editor's text.
     */
    public static final String DEFAULT_SQL_STATEMENT = "SELECT * FROM " + TABLE_PLACEHOLDER;

    /**
     * Default error column name used in the error table.
     */
    private static final String DEF_ERROR_COL_NAME = "Error";

    /**
     * A default value for the <em>Append input column</em> checkbox.
     */
    static final boolean DEFAULT_APPEND_INPUT_COLUMNS = true;

    /**
     * A default value value for the <em>Include empty results</em> checkbox.
     */
    static final boolean DEFAULT_INCLUDE_EMPTY_RESULTS = false;

    /**
     * A default value value for the <em>Retain all columns</em> checkbox.
     */
    static final boolean DEFAULT_RETAIN_ALL_COLUMNS = false;

    /**
     * A default value value for the <em>Fail on error</em> checkbox.
     */
    static final boolean DEFAULT_FAIL_IF_EXCEPTION = true;

    /**
     * A node settings key for the actual SQL query.
     */
    static final String CFG_SQL_STATEMENT = "sql_statement";

    /**
     * Gets the default SQL statement with table alias.
     *
     * @param dialect the {@link DBSQLDialect} object
     * @return the default SQL statement with alias
     */
    public static String getDefaultSqlStatementWithAlias(final DBSQLDialect dialect) {
        return "SELECT * FROM " + dialect.asTable(TABLE_PLACEHOLDER, "table");
    }

    private final SettingsModelBoolean m_appendInputColumnsModel = createAppendInputColsModel();

    private final SettingsModelBoolean m_includeEmptyResultsModel = createIncludeEmptyResultsModel();

    private final SettingsModelBoolean m_retainAllColumnsModel = createRetainAllColumnsModel();

    private final SettingsModelBoolean m_failIfExceptionModel = createFailIfExceptionModel();

    private final SettingsModelDatabaseDataTypeMapping m_knimeToExternal = createKnimeToExternalMapping();

    private final SettingsModelDatabaseDataTypeMapping m_externalToKnime = createExternalToKnimeMapping();

    private String m_sqlStatement = DEFAULT_SQL_STATEMENT;

    private final ParameterizedSQLStatementParser m_statementParser = new ParameterizedSQLStatementParser(this);

    private List<String> m_dataColumns;

    private OutputConfig m_outputConfig;

    private DataTableSpec m_outputErrorSpec;

    /**
     * Creates the "Append Input Columns" settings model.
     *
     * @return a settings model for the "Append Input Columns" checkbox
     */
    static SettingsModelBoolean createAppendInputColsModel() {
        return new SettingsModelBoolean("append_input_columns", DEFAULT_APPEND_INPUT_COLUMNS);
    }

    /**
     * Create data type mapping for input settings.
     *
     * @return data type mapping for input settings.
     */
    static SettingsModelDatabaseDataTypeMapping createKnimeToExternalMapping() {
        return new SettingsModelDatabaseDataTypeMapping("knime_to_external_mapping",
            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
    }

    /**
     * Create data type mapping for output settings.
     *
     * @return data type mapping for output settings.
     */
    static SettingsModelDatabaseDataTypeMapping createExternalToKnimeMapping() {
        return new SettingsModelDatabaseDataTypeMapping("external_to_knime_mapping",
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
    }

    /**
     * Creates the "Include Empty Results" settings model.
     *
     * @return a settings model for the "Include Empty Results" checkbox
     */
    static SettingsModelBoolean createIncludeEmptyResultsModel() {
        return new SettingsModelBoolean("include_empty_results", DEFAULT_INCLUDE_EMPTY_RESULTS);
    }

    /**
     * Creates the "Retain All Columns" settings model.
     *
     * @return a settings model for the "Retain All Columns" checkbox
     */
    static SettingsModelBoolean createRetainAllColumnsModel() {
        return new SettingsModelBoolean("retain_all_columns", DEFAULT_RETAIN_ALL_COLUMNS);
    }

    /**
     * Creates the "Fail If Exception" settings model.
     *
     * @return a settings model for the "Fail If Exception" checkbox
     */
    static SettingsModelBoolean createFailIfExceptionModel() {
        return new SettingsModelBoolean("fail_if_exception", DEFAULT_FAIL_IF_EXCEPTION);
    }

    /**
     * Constructs the {@link ParameterizedDBSQLQueryNodeModel}.
     */
    ParameterizedDBSQLQueryNodeModel() {
        super(new PortType[]{BufferedDataTable.TYPE, DBDataPortObject.TYPE},
            new PortType[]{BufferedDataTable.TYPE, BufferedDataTable.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DataTableSpec tableSpec = DBNodeModelHelper.asDataTableSpec(inSpecs[0]);

        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[1]);

        final DBSession session = dbPortSpec.getDBSession();

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> externalToKnime = dbPortSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(m_externalToKnime.getDataTypeMappingConfiguration(mappingService));

        if (!externalToKnime.isValid()) {
            throw new InvalidSettingsException("The input data type mapping configuration is not valid.");
        }

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbPortSpec.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(m_knimeToExternal.getDataTypeMappingConfiguration(mappingService));

        if (!knimeToExternal.isValid()) {
            throw new InvalidSettingsException("The output data type mapping configuration is not valid.");
        }

        if (m_sqlStatement.equals(DEFAULT_SQL_STATEMENT)) {
            m_sqlStatement = getDefaultSqlStatementWithAlias(session.getDialect());
        }
        final String inputQuery = dbPortSpec.getData().getQuery().getQuery();
        final Pair<SQLQuery, List<String>> parsingResult =
                m_statementParser.parseSQLStatement(m_sqlStatement, tableSpec, inputQuery);
        m_dataColumns = parsingResult.getSecond();


        DataTableSpec outputTableSpec = null;
        if (session.getAttributeValues().get(DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED)) {
            final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);
            try {
                final SQLQuery query = parsingResult.getFirst();
                final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
                m_outputConfig =
                    createOutputConfig(exec, fsf, session, knimeToExternal, externalToKnime, tableSpec, query);

                outputTableSpec = m_outputConfig.getOutputDataSpec();
            } catch (Exception e) {
                if (exec.isCanceled()) {
                    LOGGER.warn(e.getMessage());
                    // ignore
                    // Configuration should not fail but simply should behave like don't fetch metadata in configure.
                } else {
                    exec.taskDone();
                    throw e instanceof InvalidSettingsException ? (InvalidSettingsException)e
                        : new InvalidSettingsException(
                            "Cannot retrieve an output data specification. Caused by " + e.getMessage(), e);
                }
            }
            exec.taskDone();
        }

        m_outputErrorSpec = createErrorDataTableSpec(tableSpec);

        return new DataTableSpec[]{outputTableSpec, m_outputErrorSpec};
    }

    private OutputConfig createOutputConfig(final ExecutionMonitor exec, final FileStoreFactoryCreator fsf,
        final DBPortObject dbPortObject, final DataTableSpec paramsSpec, final SQLQuery query)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final DBSession session = dbPortObject.getDBSession();

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbPortObject.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(m_knimeToExternal.getDataTypeMappingConfiguration(mappingService));

        final DataTypeMappingConfiguration<SQLType> externalToKnime = dbPortObject.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(m_externalToKnime.getDataTypeMappingConfiguration(mappingService));

        return createOutputConfig(exec, fsf, session, knimeToExternal, externalToKnime, paramsSpec, query);
    }

    private OutputConfig createOutputConfig(final ExecutionMonitor exec, final FileStoreFactoryCreator fsf,
        final DBSession session, final DataTypeMappingConfiguration<SQLType> knimeToExternal,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final DataTableSpec paramsSpec,
        final SQLQuery query) throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final InputConfig inputConfig = new InputConfig(m_appendInputColumnsModel.getBooleanValue(),
            m_includeEmptyResultsModel.getBooleanValue(), m_retainAllColumnsModel.getBooleanValue(),
            m_failIfExceptionModel.getBooleanValue(), paramsSpec, m_dataColumns);
        return session.getAgent(DBReader.class).createOutputConfig(exec, fsf, inputConfig, knimeToExternal,
            externalToKnime, query);
    }

    private static DataTableSpec createErrorDataTableSpec(final DataTableSpec inputDataSpec) {
        final UniqueNameGenerator errorGenerator = new UniqueNameGenerator(inputDataSpec);
        final DataColumnSpec errorColSpec = errorGenerator.newColumn(DEF_ERROR_COL_NAME, StringCell.TYPE);

        return new DataTableSpec(inputDataSpec, new DataTableSpec(errorColSpec));
    }

    @Override
    public InputPortRole[] getInputPortRoles() {
        return new InputPortRole[]{InputPortRole.NONDISTRIBUTED_STREAMABLE, InputPortRole.NONDISTRIBUTED_NONSTREAMABLE};
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return createOperator();
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {

        final BufferedDataTable paramsTable = (BufferedDataTable)inData[0];
        final DataTableRowInput paramsData = new DataTableRowInput(paramsTable);

        final DBDataPortObject dataObject = (DBDataPortObject)inData[1];
        final PortObjectInput dbPortObject = new PortObjectInput(dataObject);

        if (m_outputConfig == null) {
            final DBSession session = dataObject.getDBSession();

            final DataTableSpec paramsSpec = paramsTable.getSpec();

            final String inputQuery = dataObject.getSpec().getData().getQuery().getQuery();

            if (DEFAULT_SQL_STATEMENT.equals(m_sqlStatement)) {
                m_sqlStatement = getDefaultSqlStatementWithAlias(session.getDialect());
            }

            final Pair<SQLQuery, List<String>> parsingResult =
                m_statementParser.parseSQLStatement(m_sqlStatement, paramsSpec, inputQuery);

            final SQLQuery query = parsingResult.getFirst();

            final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createFileStoreFactoryCreator(exec);
            m_outputConfig =
                createOutputConfig(exec, fsf, dataObject, paramsSpec, query);
        }

        final BufferedDataTableRowOutput dataOutput =
            new BufferedDataTableRowOutput(exec.createDataContainer(m_outputConfig.getOutputDataSpec()));

        final BufferedDataTableRowOutput errorOutput =
            new BufferedDataTableRowOutput(exec.createDataContainer(m_outputErrorSpec));

        final PortOutput[] output = new PortOutput[]{dataOutput, errorOutput};

        createOperator().runFinal(new PortInput[]{paramsData, dbPortObject}, output, exec);

        return new BufferedDataTable[]{dataOutput.getDataTable(), errorOutput.getDataTable()};
    }

    private StreamableOperator createOperator() {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputPorts, final PortOutput[] outputPorts,
                final ExecutionContext exec) throws Exception {

                assert inputPorts.length == 2 : "Two input ports must be provided.";

                LOGGER.debug("Preparing to read from database");

                final RowInput dataInput = (RowInput)inputPorts[0]; // data input port

                final PortObjectInput dbDataPortInput = (PortObjectInput)inputPorts[1]; // database data input port

                final DBDataPortObject dbDataPortObject = (DBDataPortObject)dbDataPortInput.getPortObject();
                final DBSession session = dbDataPortObject.getDBSession();

                final RowOutput dataOutput = (RowOutput)outputPorts[0]; // data output port

                final RowOutput errorOutput = (RowOutput)outputPorts[1]; // errors output port

                final DBReader reader = session.getAgent(DBReader.class);

                final InputConfig inputConfig = new InputConfig(m_appendInputColumnsModel.getBooleanValue(),
                    m_includeEmptyResultsModel.getBooleanValue(), m_retainAllColumnsModel.getBooleanValue(),
                    m_failIfExceptionModel.getBooleanValue(), dataInput.getDataTableSpec(), m_dataColumns);

                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbDataPortObject
                    .getKnimeToExternalTypeMapping().resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
                    .with(m_knimeToExternal.getDataTypeMappingConfiguration(mappingService));

                exec.setMessage("Execute query...");
                reader.read(exec, inputConfig, knimeToExternal, dataInput, m_outputConfig, dataOutput, errorOutput);

                // close output ports
                dataOutput.close();
                errorOutput.close();
            }
        };
    }

    @Override
    protected void resetInternal() {
        m_dataColumns = null;
        m_outputConfig = null;
        m_outputErrorSpec = null;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_appendInputColumnsModel.saveSettingsTo(settings);
        m_includeEmptyResultsModel.saveSettingsTo(settings);
        m_retainAllColumnsModel.saveSettingsTo(settings);
        m_failIfExceptionModel.saveSettingsTo(settings);
        m_knimeToExternal.saveSettingsTo(settings);
        m_externalToKnime.saveSettingsTo(settings);
        settings.addString(CFG_SQL_STATEMENT, m_sqlStatement);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_appendInputColumnsModel.validateSettings(settings);
        m_includeEmptyResultsModel.validateSettings(settings);
        m_retainAllColumnsModel.validateSettings(settings);
        m_failIfExceptionModel.validateSettings(settings);
        m_knimeToExternal.validateSettings(settings);
        m_externalToKnime.validateSettings(settings);
        if (StringUtils.isBlank(settings.getString(CFG_SQL_STATEMENT))) {
            throw new InvalidSettingsException("SQL Statement cannot be empty.");
        }
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_appendInputColumnsModel.loadSettingsFrom(settings);
        m_includeEmptyResultsModel.loadSettingsFrom(settings);
        m_retainAllColumnsModel.loadSettingsFrom(settings);
        m_failIfExceptionModel.loadSettingsFrom(settings);
        m_knimeToExternal.loadSettingsFrom(settings);
        m_externalToKnime.loadSettingsFrom(settings);
        m_sqlStatement = settings.getString(CFG_SQL_STATEMENT);
    }

}
