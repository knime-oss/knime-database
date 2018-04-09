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
 *   2018. febr. 22. (Viktor Buria): created
 */
package org.knime.database.node.io.parameterizedquery;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.database.DatabaseQueryConnectionSettings;
import org.knime.core.node.streamable.BufferedDataTableRowOutput;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.PartitionInfo;
import org.knime.core.node.streamable.PortInput;
import org.knime.core.node.streamable.PortOutput;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.node.streamable.StreamableOperator;
import org.knime.core.util.UniqueNameGenerator;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.parametrized.InputConfig;
import org.knime.database.agent.reader.parametrized.OutputConfig;
import org.knime.database.agent.reader.parametrized.ParametrizedReader;
import org.knime.database.agent.reader.parametrized.impl.DefaultParametrizedReader;
import org.knime.database.node.DBNodeModel;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * The node model for the parameterized database query node.
 *
 * @author Viktor Buria
 */
public class ParameterizedDBQueryNodeModel extends DBNodeModel implements FlowVariableProvider {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ParameterizedDBQueryNodeModel.class);

    private static final String TABLE_PLACEHOLDER = DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER;

    /**
     * Default SQL editor's text.
     */
    public static final String DEFAULT_SQL_STATEMENT = "SELECT * FROM " + TABLE_PLACEHOLDER;

    /**
     * Default error column name used in the error table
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

    private final SettingsModelBoolean m_appendInputColumnsModel = createAppendInputColsModel();

    private final SettingsModelBoolean m_includeEmptyResultsModel = createIncludeEmptyResultsModel();

    private final SettingsModelBoolean m_retainAllColumnsModel = createRetainAllColumnsModel();

    private final SettingsModelBoolean m_failIfExceptionModel = createFailIfExceptionModel();

    private String m_sqlStatement = DEFAULT_SQL_STATEMENT;

    private List<String> m_dataColumns = new ArrayList<>();

    private OutputConfig m_outputConfig;

    private DataTableSpec m_outputErrorSpec;

    static SettingsModelBoolean createAppendInputColsModel() {
        return new SettingsModelBoolean("append_input_columns", DEFAULT_APPEND_INPUT_COLUMNS);
    }

    static SettingsModelBoolean createIncludeEmptyResultsModel() {
        return new SettingsModelBoolean("include_empty_results", DEFAULT_INCLUDE_EMPTY_RESULTS);
    }

    static SettingsModelBoolean createRetainAllColumnsModel() {
        return new SettingsModelBoolean("retain_all_columns", DEFAULT_RETAIN_ALL_COLUMNS);
    }

    static SettingsModelBoolean createFailIfExceptionModel() {
        return new SettingsModelBoolean("fail_if_exception", DEFAULT_FAIL_IF_EXCEPTION);
    }

    /**
     * Constructor for {@code ParameterizedDBQueryNodeModel}.
     */
    protected ParameterizedDBQueryNodeModel() {
        super(new PortType[]{BufferedDataTable.TYPE, DBDataPortObject.TYPE},
            new PortType[]{BufferedDataTable.TYPE, BufferedDataTable.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DataTableSpec paramsSpec = (DataTableSpec)inSpecs[0];
        if (paramsSpec.getNumColumns() < 1) {
            throw new InvalidSettingsException("No column spec available.");
        }

        if ((inSpecs[1] == null) || !(inSpecs[1] instanceof DBDataPortObjectSpec)) {
            throw new InvalidSettingsException("No valid database connection available.");
        }

        final DBDataPortObjectSpec dataSpec = (DBDataPortObjectSpec)inSpecs[1];
        final DBSession session = dataSpec.getDBSession();

        if (session != null) {
            final ParametrizedReader reader = new DefaultParametrizedReader(session);

            final InputConfig inputConfig = new InputConfig(m_appendInputColumnsModel.getBooleanValue(),
                m_includeEmptyResultsModel.getBooleanValue(), m_retainAllColumnsModel.getBooleanValue(),
                m_failIfExceptionModel.getBooleanValue(), paramsSpec, m_dataColumns);

            final SQLQuery query = parseSQLStatement(paramsSpec, dataSpec.getData().getQuery().getQuery());

            try {
                m_outputConfig = reader.createDataOutputConfig(inputConfig, query);
            } catch (SQLException e) {
                throw new InvalidSettingsException("Can not retrieve an output data specification.", e);
            }
        }

        m_outputErrorSpec = createErrorDataTableSpec(paramsSpec);

        return new DataTableSpec[]{m_outputConfig.getOutputDataSpec(), m_outputErrorSpec};
    }

    private DataTableSpec createErrorDataTableSpec(final DataTableSpec inputDataSpec) {
        final UniqueNameGenerator errorGenerator = new UniqueNameGenerator(inputDataSpec);
        final DataColumnSpec errorColSpec = errorGenerator.newColumn(DEF_ERROR_COL_NAME, StringCell.TYPE);

        return new DataTableSpec(inputDataSpec, new DataTableSpec(errorColSpec));
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return createOperator((DataTableSpec)inSpecs[0], (DBDataPortObjectSpec)inSpecs[1]);
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {

        final BufferedDataTable paramsTable = (BufferedDataTable)inData[0];
        final DBDataPortObject dataObject = (DBDataPortObject)inData[1];
        final DataTableRowInput paramsData = new DataTableRowInput(paramsTable);

        final BufferedDataTableRowOutput dataOutput =
            new BufferedDataTableRowOutput(exec.createDataContainer(m_outputConfig.getOutputDataSpec()));

        final BufferedDataTableRowOutput errorOutput =
            new BufferedDataTableRowOutput(exec.createDataContainer(m_outputErrorSpec));

        final PortOutput[] output = new PortOutput[]{dataOutput, errorOutput};

        createOperator(paramsTable.getSpec(), dataObject.getSpec()).runFinal(new PortInput[]{paramsData}, output, exec);

        return new BufferedDataTable[]{dataOutput.getDataTable(), errorOutput.getDataTable()};
    }

    private StreamableOperator createOperator(final DataTableSpec dataSpec, final DBDataPortObjectSpec sessionSpec) {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputPorts, final PortOutput[] outputPorts,
                final ExecutionContext exec) throws Exception {

                final InputConfig inputConfig = new InputConfig(m_appendInputColumnsModel.getBooleanValue(),
                    m_includeEmptyResultsModel.getBooleanValue(), m_retainAllColumnsModel.getBooleanValue(),
                    m_failIfExceptionModel.getBooleanValue(), dataSpec, m_dataColumns);

                final DBSession session = sessionSpec.getDBSession();

                LOGGER.debug("Preparing to read from database");

                //TODO: AP-9135: the ParametrizedReader agent must be taken from the AgentRegistry in the nearest future
                final ParametrizedReader reader = new DefaultParametrizedReader(session);

                final RowInput dataInput = (RowInput)inputPorts[0]; // data input port

                final RowOutput dataOutput = (RowOutput)outputPorts[0]; // data output port

                final RowOutput errorOutput = (RowOutput)outputPorts[1]; // errors output port

                exec.setMessage("Execute query...");
                reader.readData(exec, inputConfig, dataInput, m_outputConfig, dataOutput, errorOutput);

                // close output ports
                dataOutput.close();
                errorOutput.close();
            }
        };
    }

    /**
     * Parses the given SQL query and resolves the table placeholder and variables.
     *
     * @param query the query used to replace the table placeholder (the incoming query from the Database Connector)
     */
    private SQLQuery parseSQLStatement(final DataTableSpec dataSpec, final String query) {

        // Replace the "#table#" placeholder with the input query
        String resultQuery = m_sqlStatement.replaceAll(TABLE_PLACEHOLDER, "(" + query + ")");

        // Replace the flowVariable placeholder with the actual value
        resultQuery = FlowVariableResolver.parse(resultQuery, this);

        // Parse the data column and replace with "?"
        resultQuery = parseDataColumns(dataSpec, resultQuery);

        return new SQLQuery(resultQuery);

    }

    /**
     * Parsed the given SQL query and resolves the column placeholder
     *
     * @param dataSpec the input {@link DataTableSpec}
     * @param query the query to parse
     * @return the parsed query
     */
    private String parseDataColumns(final DataTableSpec dataSpec, final String query) {
        m_dataColumns.clear();
        String command = query;
        int currentIndex = 0;
        do {
            currentIndex = command.indexOf("$", currentIndex);
            if (currentIndex < 0) {
                break;
            }

            // Not a special character
            if (currentIndex > 0 && command.charAt(currentIndex - 1) == '\\') {
                currentIndex++;
                continue;
            }

            int endIndex = command.indexOf("$", currentIndex + 1);
            if (endIndex < 0) {
                final String badVarName = command.substring(currentIndex + 1);
                throw new IllegalArgumentException("Variable identifier \"" + badVarName + "\" is not closed.");
            }

            // Find the endIndex
            while (command.charAt(endIndex - 1) == '\\') {
                endIndex = command.indexOf("$", endIndex + 1);
                if (endIndex < 0) {
                    final String badVarName = command.substring(currentIndex + 1);
                    throw new IllegalArgumentException("Variable identifier \"" + badVarName + "\" is not closed.");
                }
            }

            final String column = command.substring(currentIndex + 1, endIndex).replace("\\$", "$");
            if (dataSpec.containsName(column)) {
                m_dataColumns.add(column);
            } else {
                throw new IllegalArgumentException("Column " + column + " doesn't exist in the input table.");
            }

            final String var = command.substring(currentIndex, endIndex + 1);
            command = command.replace(var, "?");

        } while (true);

        LOGGER.debug("Query after resolving data columns: " + command);

        return command;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_appendInputColumnsModel.saveSettingsTo(settings);
        m_includeEmptyResultsModel.saveSettingsTo(settings);
        m_retainAllColumnsModel.saveSettingsTo(settings);
        m_failIfExceptionModel.saveSettingsTo(settings);
        settings.addString(CFG_SQL_STATEMENT, m_sqlStatement);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_appendInputColumnsModel.validateSettings(settings);
        m_includeEmptyResultsModel.validateSettings(settings);
        m_retainAllColumnsModel.validateSettings(settings);
        m_failIfExceptionModel.validateSettings(settings);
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
        m_sqlStatement = settings.getString(CFG_SQL_STATEMENT);
    }

}
