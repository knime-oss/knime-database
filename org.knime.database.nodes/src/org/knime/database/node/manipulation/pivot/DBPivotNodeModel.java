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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.pivot;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.knime.base.node.preproc.pivot.Pivot2NodeModel.ColNameOption;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.MissingCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.database.aggregation.AggregationFunction;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.InvalidAggregationFunction;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.manipulation.ColumnNamePolicy;
import org.knime.database.node.manipulation.groupby.dialog.DBAggregationFunctionProvider;
import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for database pivot node.
 *
 * @author Mor Kalla
 */
final class DBPivotNodeModel extends DBNodeModel {

    private static final double STAGE_RETRIEVING_METADATA = 0.6;

    private static final double STAGE_CREATING_QUERY = 0.8;

    private static final double STAGE_RETRIEVING_RESULT = 0.9;

    /**
     * Config key for the manual aggregation methods applied to the columns.
     */
    static final String CFG_AGGREGATION_FUNCTIONS = "manualAggregationFunctions";

    private final DBPivotConfig m_config = new DBPivotConfig();

    private final SettingsModelDatabaseDataTypeMapping m_outputTypeMappingModel =
        new SettingsModelDatabaseDataTypeMapping("output_type_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME);

    private final List<DBColumnAggregationFunctionRow> m_aggregationFunction2Use = new LinkedList<>();

    private NodeSettings m_settings = null;

    /**
     * Constructor for class DBPivotNodeModel.
     */
    protected DBPivotNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws CanceledExecutionException, Exception {
        handleProgress(exec, STAGE_RETRIEVING_METADATA, "Retrieving metadata from database.");
        final DBDataPortObject dbObject = (DBDataPortObject)inData[0];
        final DBDataPortObjectSpec spec = createDbOutSpec(dbObject.getSpec(), exec);
        final DBDataPortObject outObject = new DBDataPortObject(spec.getSessionID(), spec.getData());
        return new PortObject[]{outObject};
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)inSpecs[0];
        final DataTableSpec tableSpec = dbSpec.getData().getKNIMETableSpec();
        final DBSession session = dbSpec.getDBSession();

        updateAggregationFunctions2Use(tableSpec, session);

        DBDataPortObjectSpec resultSpec;
        try {
            resultSpec = createDbOutSpec(dbSpec, new ExecutionMonitor());
        } catch (CanceledExecutionException e) {
            resultSpec = null;
        }
        return new PortObjectSpec[]{resultSpec};
    }

    private void updateAggregationFunctions2Use(final DataTableSpec tableSpec, final DBSession session)
        throws InvalidSettingsException {
        final DBAggregationFunctionProvider functionProvider =
            new DBAggregationFunctionProvider(session.getAggregationFunctions());

        final List<DBColumnAggregationFunctionRow> columnFunctions = DBColumnAggregationFunctionRow
            .loadFunctions(m_settings, DBPivotNodeModel.CFG_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);
        final ArrayList<DBColumnAggregationFunctionRow> invalidColAggrs = new ArrayList<>(1);

        m_aggregationFunction2Use.clear();
        for (DBColumnAggregationFunctionRow row : columnFunctions) {
            final DataColumnSpec columnSpec = row.getColumnSpec();
            final DataColumnSpec inputSpec = tableSpec.getColumnSpec(columnSpec.getName());
            final AggregationFunction function = row.getFunction();
            if (inputSpec == null || !inputSpec.getType().equals(columnSpec.getType())) {
                invalidColAggrs.add(row);
                continue;
            }

            validateAggregationFunction(function);

            if (function.hasOptionalSettings()) {
                try {
                    function.configure(tableSpec);
                } catch (InvalidSettingsException e) {
                    final String message =
                        String.format("Wrong aggregation function configuration '%s' of column '%s': %s",
                            function.getLabel(), row.getColumnSpec().getName(), e.getMessage());
                    throw new InvalidSettingsException(message, e);
                }
            }
            m_aggregationFunction2Use.add(row);
        }

        errorHandling(invalidColAggrs);
    }

    private static void validateAggregationFunction(final AggregationFunction function)
        throws InvalidSettingsException {
        if (function instanceof InvalidAggregationFunction) {
            throw new InvalidSettingsException(((InvalidAggregationFunction)function).getErrorMessage());
        }
    }

    private void errorHandling(final List<DBColumnAggregationFunctionRow> invalidColAggrs)
        throws InvalidSettingsException {

        if (m_aggregationFunction2Use.isEmpty()) {
            throw new InvalidSettingsException("No aggregation columns selected.");
        }

        if (m_config.getPivotCols().getIncludeList().isEmpty()) {
            throw new InvalidSettingsException("No pivot columns selected.");
        }

        if (m_config.getGroupByCols().getIncludeList().isEmpty()) {
            setWarningMessage("No grouping column included. Aggregate complete table");
        }

        if (!invalidColAggrs.isEmpty()) {
            setWarningMessage(invalidColAggrs.size() + " aggregation functions ignored due to incompatible columns.");
        }

    }

    private DBDataPortObjectSpec createDbOutSpec(final DBDataPortObjectSpec inSpec, final ExecutionMonitor exec)
        throws InvalidSettingsException, CanceledExecutionException {
        final DBSession session = inSpec.getDBSession();
        final DBDataObject data = inSpec.getData();
        try {
            handleProgress(exec, STAGE_CREATING_QUERY, "Creating query.");
            final SQLQuery newQuery = createQuery(session, data, exec);
            handleProgress(exec, STAGE_RETRIEVING_RESULT, "Retrieving result specification.");
            final DBDataObject newData = session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery,
                m_outputTypeMappingModel.getDataTypeMappingConfiguration());
            return new DBDataPortObjectSpec(session.getID(), newData);
        } catch (SQLException | IOException e) {
            throw new InvalidSettingsException("Failure during query generation. Error: " + e.getMessage(), e);
        }
    }

    private SQLQuery createQuery(final DBSession session, final DBDataObject data, final ExecutionMonitor exec)
        throws CanceledExecutionException, InvalidSettingsException, IOException, SQLException {

        final SQLQuery sqlQuery = data.getQuery();

        final Map<DataColumnSpec, Set<Object>> pivotElements = getPivotElements(session, data, exec);

        final List<String> groupByColumns = m_config.getGroupByCols().getIncludeList();
        final List<Pair<String, DBAggregationFunction>> aggregationValues = getAggregationValues(exec);

        final ColNameOption columnNamePolicy = ColNameOption.getEnum(m_config.getColumnNamePolicy().getStringValue());
        final ColumnNamePolicy aggregationNamePolicy =
            ColumnNamePolicy.getPolicy4Label(m_config.getAggregationNamePolicy().getStringValue());
        final PivotParameters pivotParameters = new PivotParameters(sqlQuery, groupByColumns, pivotElements,
            aggregationValues, (columnName, function, pivotValues) -> createColumnName(columnName, function,
                pivotValues, aggregationNamePolicy, columnNamePolicy));

        return session.getDialect().dataManipulation().createPivotStatement(pivotParameters);
    }

    private static void handleProgress(final ExecutionMonitor exec, final double progress, final String message)
        throws CanceledExecutionException {
        exec.setProgress(progress, message);
        exec.checkCanceled();
    }

    private Map<DataColumnSpec, Set<Object>> getPivotElements(final DBSession session, final DBDataObject data,
        final ExecutionMonitor exec)
        throws CanceledExecutionException, InvalidSettingsException, IOException, SQLException {

        final DataTableSpec dataTableSpec = data.getKNIMETableSpec();
        final SQLQuery sqlQuery = data.getQuery();
        final DBReader dbReader = session.getAgent(DBReader.class);

        final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
        final ExecutionMonitor subExec = exec.createSubProgress(0.7);
        final List<String> pivotColumns = m_config.getPivotCols().getIncludeList();
        int counter = 1;
        final int listSize = pivotColumns.size();
        final DBSQLDialect.DataManipulationLanguage dmlDialect = session.getDialect().dataManipulation();
        for (String pivotColumn : pivotColumns) {
            subExec.setProgress(counter / (double)listSize, "Fetching unique values for column " + pivotColumn
                + ". There are " + (listSize - counter) + " columns left.");

            final SQLQuery valueQuery = dmlDialect.createDistinctSelectFromQuery(sqlQuery, pivotColumn);

            final Set<Object> values = readDistinctValuesFromDatabase(exec, dbReader, valueQuery,
                m_outputTypeMappingModel.getDataTypeMappingConfiguration());
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec(pivotColumn);
            pivotElements.put(columnSpec, values);

            counter++;
        }
        return pivotElements;
    }

    private static Set<Object> readDistinctValuesFromDatabase(final ExecutionMonitor exec, final DBReader dbReader,
        final SQLQuery valueQuery, final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, InvalidSettingsException, IOException, SQLException {

        final ReaderFunction<Set<Object>> function = rowOutput -> {
            exec.checkCanceled();
            final Set<Object> values = new HashSet<>();
            while (rowOutput.hasNext()) {
                final DataRow dataRow = rowOutput.next();
                final DataCell cell = dataRow.getCell(0);
                values.add(cell instanceof MissingCell ? null : cell.toString());
            }

            return values;
        };

        return dbReader.readTable(function, exec, valueQuery, dataTypeMappingConfiguration);
    }

    private List<Pair<String, DBAggregationFunction>> getAggregationValues(final ExecutionMonitor exec)
        throws CanceledExecutionException {
        final List<Pair<String, DBAggregationFunction>> aggValues = new LinkedList<>();
        for (int i = 0; i < m_aggregationFunction2Use.size(); i++) {
            exec.checkCanceled();
            final DBColumnAggregationFunctionRow aggregationFunction = m_aggregationFunction2Use.get(i);
            final String colName = aggregationFunction.getColumnSpec().getName();
            final DBAggregationFunction function = aggregationFunction.getFunction();
            aggValues.add(new Pair<>(colName, function));
        }
        return aggValues;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        if (m_settings != null) {
            m_settings.copyTo(settings);
        } else {
            m_config.saveSettingsTo(settings);
            m_outputTypeMappingModel.saveSettingsTo(settings);
        }
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
        m_outputTypeMappingModel.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadValidatedSettingsFrom(settings);
        m_outputTypeMappingModel.loadSettingsFrom(settings);
        m_settings = new NodeSettings("copy");
        settings.copyTo(m_settings);
    }

    private static String createColumnName(final String columnName, final DBAggregationFunction function,
        final List<Object> pivotValues, final ColumnNamePolicy aggregationNamePolicy,
        final ColNameOption columnNamePolicy) {
        final String values = pivotValues.stream().map(value -> value == null ? "?" : value).map(Object::toString)
            .collect(Collectors.joining("_"));
        final String aggregationName = getAggregationName(columnName, function, aggregationNamePolicy);

        return columnNamePolicy.apply(values, aggregationName);
    }

    private static String getAggregationName(final String columnName, final DBAggregationFunction function,
        final ColumnNamePolicy aggregationNamePolicy) {
        final String method = function.getColumnName();
        switch (aggregationNamePolicy) {
            case KEEP_ORIGINAL_NAME:
                return columnName;
            case AGGREGATION_METHOD_COLUMN_NAME:
                return method + "(" + columnName + ")";
            case COLUMN_NAME_AGGREGATION_METHOD:
                return columnName + " (" + method + ")";
            default:
                throw new IllegalStateException("Unhandled aggregation naming policy: " + aggregationNamePolicy);
        }
    }
}
