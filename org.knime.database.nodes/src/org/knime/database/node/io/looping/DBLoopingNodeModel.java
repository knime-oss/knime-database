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

package org.knime.database.node.io.looping;

import static org.knime.core.node.port.database.DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.collection.ListCell;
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
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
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
import org.knime.database.node.io.ParameterizedSQLStatementParser;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.webui.typemapping.DBInputTypeMappingParameters;
import org.knime.database.node.webui.typemapping.DBOutputTypeMappingParameters;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * The node model for the database looping node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBLoopingNodeModel extends DBNodeModel implements FlowVariableProvider {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBLoopingNodeModel.class);

    /**
     * Default SQL editor's text.
     */
    static final String DEFAULT_SQL_STATEMENT = "SELECT * FROM " + TABLE_PLACEHOLDER;

    /**
     * Default number of values per query.
     */
    static final int DEFAULT_NUMBER_OF_VALUES_PER_QUERY = 1;

    /**
     * Default error column name used in the error table.
     */
    private static final String DEF_ERROR_COL_NAME = "Error";

    private DBLoopingScriptingNodeParameters m_parameters;

    /**
     * Gets the default SQL statement with table alias.
     *
     * @param dialect the {@link DBSQLDialect} object
     * @return the default SQL statement with alias
     */
    public static String getDefaultSqlStatementWithAlias(final DBSQLDialect dialect) {
        return "SELECT * FROM " + dialect.asTable(TABLE_PLACEHOLDER, "table");
    }

    private final ParameterizedSQLStatementParser m_statementParser = new ParameterizedSQLStatementParser(this);

    private DataTableSpec m_outputErrorSpec;

    private List<String> m_dataColumns;

    private OutputConfig m_outputConfig = null;

    /**
     * Constructs the {@link DBLoopingNodeModel}.
     */
    DBLoopingNodeModel() {
        super(new PortType[]{BufferedDataTable.TYPE, DBDataPortObject.TYPE},
            new PortType[]{BufferedDataTable.TYPE, BufferedDataTable.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (m_parameters == null) {
            m_parameters = NodeParametersUtil.createSettings(DBLoopingScriptingNodeParameters.class, inSpecs);
        }

        final DataTableSpec tableSpec = DBNodeModelHelper.asDataTableSpec(inSpecs[0]);
        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[1]);
        final DBSession session = dbPortSpec.getDBSession();

        validateNumberOfValuesPerQuery(m_parameters.m_noValuesPerQuery);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> externalToKnime = dbPortSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(DBTypeMappingUtils.createInputMapping( //
                mappingService, //
                m_parameters.m_inputTypeMapping.m_byNameSettings, //
                m_parameters.m_inputTypeMapping.m_byTypeSettings //
            ));

        if (!externalToKnime.isValid()) {
            throw new InvalidSettingsException("The input data type mapping configuration is not valid.");
        }

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbPortSpec.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(DBTypeMappingUtils.createOutputMapping( //
                mappingService, //
                m_parameters.m_outputTypeMapping.m_byNameSettings, //
                m_parameters.m_outputTypeMapping.m_byTypeSettings //
            ));

        if (!knimeToExternal.isValid()) {
            throw new InvalidSettingsException("The output data type mapping configuration is not valid.");
        }

        final String inputQuery = dbPortSpec.getData().getQuery().getQuery();

        String sqlStatement = m_parameters.m_sql_statement;
        if (StringUtils.isBlank(sqlStatement)
                || sqlStatement.equals(DEFAULT_SQL_STATEMENT)) {
            sqlStatement = getDefaultSqlStatementWithAlias(session.getDialect());
        }

        final Pair<SQLQuery, List<String>> parsingResult =
            m_statementParser.parseSQLStatement(sqlStatement, tableSpec, inputQuery, m_parameters.m_noValuesPerQuery);
        m_dataColumns = parsingResult.getSecond();

        DataTableSpec outputTableSpec = null;
        if (session.getAttributeValues().get(DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED)) {
            final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);
            try {

                final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
                m_outputConfig = createOutputConfig(exec, fsf, session, knimeToExternal, externalToKnime, tableSpec,
                    parsingResult.getFirst(), m_parameters.m_noValuesPerQuery);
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
        final DBPortObject dbPortObject, final DataTableSpec tableSpec, final SQLQuery query,
        final int numberOfValuesPerQuery) throws CanceledExecutionException, InvalidSettingsException, SQLException {

        final DBSession session = dbPortObject.getDBSession();

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbPortObject.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(DBTypeMappingUtils.createOutputMapping( //
                mappingService, //
                m_parameters.m_outputTypeMapping.m_byNameSettings, //
                m_parameters.m_outputTypeMapping.m_byTypeSettings //
            ));

        final DataTypeMappingConfiguration<SQLType> externalToKnime = dbPortObject.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(DBTypeMappingUtils.createInputMapping( //
                mappingService, //
                m_parameters.m_inputTypeMapping.m_byNameSettings, //
                m_parameters.m_inputTypeMapping.m_byTypeSettings //
            ));

        return createOutputConfig(exec, fsf, session, knimeToExternal, externalToKnime, tableSpec, query,
            numberOfValuesPerQuery);
    }

    private OutputConfig createOutputConfig(final ExecutionMonitor exec, final FileStoreFactoryCreator fsf,
        final DBSession session, final DataTypeMappingConfiguration<SQLType> knimeToExternal,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final DataTableSpec tableSpec,
        final SQLQuery query, final int numberOfValuesPerQuery)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {

        final InputConfig inputConfig = createInputConfig(tableSpec, numberOfValuesPerQuery);
        return session.getAgent(DBReader.class).createOutputConfig(exec, fsf, inputConfig, knimeToExternal,
            externalToKnime, query);
    }

    private InputConfig createInputConfig(final DataTableSpec tableSpec, final int numberOfValuesPerQuery) {
        return new InputConfig( //
            m_parameters.m_appendInputColumns, //
            m_parameters.m_includeEmptyResults, //
            m_parameters.m_retainAllColumns, //
            m_parameters.m_failIfException, //
            tableSpec, //
            m_dataColumns, //
            m_parameters.m_aggregateByRow, //
            true, //
            numberOfValuesPerQuery //
        );
    }

    private static DataTableSpec createErrorDataTableSpec(final DataTableSpec inputDataSpec) {
        final DataColumnSpec[] newColumnSpecs = new DataColumnSpec[inputDataSpec.getNumColumns()];

        for (int i = 0; i < inputDataSpec.getNumColumns(); i++) {
            final DataColumnSpec dataColumnSpec = inputDataSpec.getColumnSpec(i);
            final DataColumnSpecCreator crSpec = new DataColumnSpecCreator(dataColumnSpec);
            crSpec.setType(ListCell.getCollectionType(dataColumnSpec.getType()));
            newColumnSpecs[i] = crSpec.createSpec();
        }
        final DataTableSpec newTableSpec = new DataTableSpec(newColumnSpecs);

        final UniqueNameGenerator errorGenerator = new UniqueNameGenerator(newTableSpec);
        final DataColumnSpec errorColSpec = errorGenerator.newColumn(DEF_ERROR_COL_NAME, StringCell.TYPE);

        return new DataTableSpec(newTableSpec, new DataTableSpec(errorColSpec));
    }

    @Override
    public InputPortRole[] getInputPortRoles() {
        return new InputPortRole[]{InputPortRole.NONDISTRIBUTED_STREAMABLE, InputPortRole.NONDISTRIBUTED_NONSTREAMABLE};
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return createOperator(m_parameters.m_noValuesPerQuery);
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {

        final BufferedDataTable dataTable = (BufferedDataTable)inData[0];
        final DataTableRowInput tableRowInput = new DataTableRowInput(dataTable);

        final DBDataPortObject dataObject = (DBDataPortObject)inData[1];
        final PortObjectInput dbPortObject = new PortObjectInput(dataObject);
        final DBSession session = dataObject.getDBSession();

        final DataTableSpec tableSpec = dataTable.getSpec();

        validateNumberOfValuesPerQuery(m_parameters.m_noValuesPerQuery);

        final String inputQuery = dataObject.getSpec().getData().getQuery().getQuery();

        var numberOfValuesPerQuery =
            m_parameters.m_readAll ? Math.toIntExact(dataTable.size()) : m_parameters.m_noValuesPerQuery;

        String sqlStatement = m_parameters.m_sql_statement;
        if (StringUtils.isBlank(sqlStatement)
                || sqlStatement.equals(DEFAULT_SQL_STATEMENT)) {
            sqlStatement = getDefaultSqlStatementWithAlias(session.getDialect());
        }

        final Pair<SQLQuery, List<String>> parsingResult =
                m_statementParser.parseSQLStatement(sqlStatement, tableSpec,
                    inputQuery, numberOfValuesPerQuery);
        m_dataColumns = parsingResult.getSecond();

        final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createFileStoreFactoryCreator(exec);
        m_outputConfig =
            createOutputConfig(exec, fsf, dataObject, tableSpec, parsingResult.getFirst(), numberOfValuesPerQuery);

        final BufferedDataTableRowOutput dataOutput =
            new BufferedDataTableRowOutput(exec.createDataContainer(m_outputConfig.getOutputDataSpec()));

        final BufferedDataTableRowOutput errorOutput =
            new BufferedDataTableRowOutput(exec.createDataContainer(m_outputErrorSpec));

        final PortOutput[] output = new PortOutput[]{dataOutput, errorOutput};

        createOperator(numberOfValuesPerQuery).runFinal(new PortInput[]{tableRowInput, dbPortObject}, output, exec);

        return new BufferedDataTable[]{dataOutput.getDataTable(), errorOutput.getDataTable()};
    }

    private StreamableOperator createOperator(final int numberOfValuesPerQuery) {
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
                final InputConfig inputConfig = createInputConfig(dataInput.getDataTableSpec(), numberOfValuesPerQuery);

                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbDataPortObject
                    .getKnimeToExternalTypeMapping().resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
                    .with(DBTypeMappingUtils.createOutputMapping( //
                        mappingService, //
                        m_parameters.m_outputTypeMapping.m_byNameSettings, //
                        m_parameters.m_outputTypeMapping.m_byTypeSettings //
                    ));

                exec.setMessage("Execute query...");
                reader.read(exec, inputConfig, knimeToExternal, dataInput, m_outputConfig, dataOutput, errorOutput);

                // close output ports
                dataOutput.close();
                errorOutput.close();
            }
        };
    }

    private static void validateNumberOfValuesPerQuery(final int numberOfValuesPerQuery)
        throws InvalidSettingsException {
        if (numberOfValuesPerQuery < 1) {
            throw new InvalidSettingsException("Number of values per query can not be less than 1.");
        }
    }

    @Override
    protected void resetInternal() {
        m_dataColumns = null;
        m_outputConfig = null;
        m_outputErrorSpec = null;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        var parameters = m_parameters == null //
            ? NodeParametersUtil.createSettings(DBLoopingScriptingNodeParameters.class) //
            : m_parameters;
        NodeParametersUtil.saveSettings(DBLoopingScriptingNodeParameters.class, parameters, settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        var parameters = NodeParametersUtil.loadSettings(settings, DBLoopingScriptingNodeParameters.class);
        validateNumberOfValuesPerQuery(parameters.m_noValuesPerQuery);
        DBInputTypeMappingParameters.validateByNameSettings(parameters.m_inputTypeMapping.m_byNameSettings);
        DBInputTypeMappingParameters.validateByTypeSettings(parameters.m_inputTypeMapping.m_byTypeSettings);
        DBOutputTypeMappingParameters.validateByNameSettings(parameters.m_outputTypeMapping.m_byNameSettings);
        DBOutputTypeMappingParameters.validateByTypeSettings(parameters.m_outputTypeMapping.m_byTypeSettings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_parameters = NodeParametersUtil.loadSettings(settings, DBLoopingScriptingNodeParameters.class);
    }
}
