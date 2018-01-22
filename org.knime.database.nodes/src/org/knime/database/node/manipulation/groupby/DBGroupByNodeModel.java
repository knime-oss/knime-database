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
package org.knime.database.node.manipulation.groupby;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.def.LongCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.database.aggregation.AggregationFunction;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.model.DBTableName;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.groupby.GroupByColumnNameGenerator;
import org.knime.database.api.statement.groupby.GroupByParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.InvalidAggregationFunction;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.manipulation.groupby.dialog.DBAggregationFunctionProvider;
import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.pattern.DBPatternAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.type.DBDataTypeAggregationFunctionRow;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.database.statement.ColumnNamePolicy;
import org.knime.database.statement.groupby.DefaultGroupByColumnNameGenerator;

/**
 * @author Tobias Koetter, KNIME AG, Zurich, Switzerland
 */
final class DBGroupByNodeModel extends DBNodeModel {

    final DBGroupByConfig m_config = new DBGroupByConfig();

    private final List<DBColumnAggregationFunctionRow> m_aggregationFunction2Use = new LinkedList<>();

    private NodeSettings m_settings = null;

    /**
     * Creates a new database group by.
     */
    DBGroupByNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)inSpecs[0];
        final DataTableSpec tableSpec = dbSpec.getData().getKNIMETableSpec();
        final DBSession session = dbSpec.getDBSession();

        final DBAggregationFunctionRegistry aggregationFunctionRegistry = session.getAggregationFunctionRegistry();
        final DBAggregationFunctionProvider functionProvider =
            new DBAggregationFunctionProvider(aggregationFunctionRegistry);

        final List<String> includedGroupByCols = m_config.getGroupByCols().getIncludeList();

        final List<DBColumnAggregationFunctionRow> columnFunctions = DBColumnAggregationFunctionRow
            .loadFunctions(m_settings, DBGroupByConfig.CFG_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);
        DBColumnAggregationFunctionRow invalidColAggr = null;

        final Set<String> usedColNames = new HashSet<>(tableSpec.getNumColumns());
        usedColNames.addAll(includedGroupByCols);
        m_aggregationFunction2Use.clear();

        for (DBColumnAggregationFunctionRow row : columnFunctions) {
            final DataColumnSpec columnSpec = row.getColumnSpec();
            final DataColumnSpec inputSpec = tableSpec.getColumnSpec(columnSpec.getName());
            final AggregationFunction function = row.getFunction();

            if (!isCompitable(columnSpec, inputSpec)) {
                invalidColAggr = row;
                continue;
            }

            throwExceptionIfInvalid(function);
            configureAdditionalOptionsIfAny(tableSpec, row, function);

            usedColNames.add(row.getColumnSpec().getName());
            m_aggregationFunction2Use.add(row);
        }

        if (invalidColAggr != null) {
            setWarningMessage("Aggregation functions ignored due to incompatible columns.");
        }

        final List<DBPatternAggregationFunctionRow> patternFunctions = DBPatternAggregationFunctionRow
            .loadFunctions(m_settings, DBGroupByConfig.CFG_PATTERN_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);

        if (tableSpec.getNumColumns() > usedColNames.size() && !patternFunctions.isEmpty()) {
            for (final DataColumnSpec spec : tableSpec) {
                if (!usedColNames.contains(spec.getName())) {
                    for (final DBPatternAggregationFunctionRow patternFunction : patternFunctions) {
                        final Pattern pattern = patternFunction.getRegexPattern();
                        final DBAggregationFunction function = patternFunction.getFunction();
                        if (isPatternCompatible(spec, pattern, function)) {

                            final DBColumnAggregationFunctionRow row =
                                new DBColumnAggregationFunctionRow(spec, patternFunction.getFunction());
                            m_aggregationFunction2Use.add(row);
                            usedColNames.add(spec.getName());
                        }
                    }
                }
            }
        }

        final List<DBDataTypeAggregationFunctionRow> typeFunctions = DBDataTypeAggregationFunctionRow
            .loadFunctions(m_settings, DBGroupByConfig.CFG_TYPE_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);

        //check if some columns are left
        if (tableSpec.getNumColumns() > usedColNames.size() && !typeFunctions.isEmpty()) {
            for (final DataColumnSpec spec : tableSpec) {
                if (!usedColNames.contains(spec.getName())) {
                    final DataType dataType = spec.getType();
                    for (final DBDataTypeAggregationFunctionRow typeAggregator : typeFunctions) {
                        if (typeAggregator.isCompatibleType(dataType)) {
                            final DBColumnAggregationFunctionRow row =
                                new DBColumnAggregationFunctionRow(spec, typeAggregator.getFunction());
                            m_aggregationFunction2Use.add(row);
                            usedColNames.add(spec.getName());
                        }
                    }
                }
            }
        }

        if (!isColumnSelected(includedGroupByCols)) {
            throwInvalidException("Please select at least one group or aggregation function or the COUNT(*) option.");
        }

        DBDataPortObjectSpec resultSpec;
        try {
            resultSpec = createDbOutSpec(dbSpec, new ExecutionMonitor(), true);
        } catch (CanceledExecutionException e) {
            resultSpec = null;
        }
        return new PortObjectSpec[]{resultSpec};
    }

    private boolean isPatternCompatible(final DataColumnSpec spec, final Pattern pattern,
        final DBAggregationFunction function) {
        return pattern != null && pattern.matcher(spec.getName()).matches() && function.isCompatible(spec.getType());
    }

    private void configureAdditionalOptionsIfAny(final DataTableSpec tableSpec,
        final DBColumnAggregationFunctionRow row, final AggregationFunction function) throws InvalidSettingsException {
        if (function.hasOptionalSettings()) {
            try {
                function.configure(tableSpec);
            } catch (InvalidSettingsException e) {
                final String message = String.format("Exception in aggregation function %s of column %s: %s ",
                    function.getLabel(), row.getColumnSpec().getName(), e.getMessage());

                throwInvalidException(message);
            }
        }
    }

    private void throwExceptionIfInvalid(final AggregationFunction function) throws InvalidSettingsException {
        if (function instanceof InvalidAggregationFunction) {
            throwInvalidException(((InvalidAggregationFunction)function).getErrorMessage());
        }
    }

    private void throwInvalidException(final String message) throws InvalidSettingsException {
        throw new InvalidSettingsException(message);
    }

    private boolean isCompitable(final DataColumnSpec columnSpec, final DataColumnSpec inputSpec) {
        return inputSpec == null || !inputSpec.getType().equals(columnSpec.getType());
    }

    private boolean isColumnSelected(final List<String> includedGroupByCols) {

        return !includedGroupByCols.isEmpty() || !m_aggregationFunction2Use.isEmpty()
            || m_config.getAddCountStar().getBooleanValue();

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected final PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws CanceledExecutionException, Exception {
        exec.setMessage("Retrieving metadata from database");
        final DBDataPortObject dbObject = (DBDataPortObject)inData[0];
        final DBDataPortObjectSpec spec = createDbOutSpec((DBDataPortObjectSpec)dbObject.getSpec(), exec, false);
        final DBDataPortObject outObject = new DBDataPortObject(spec.getSessionID(), spec.getData());
        return new PortObject[]{outObject};
    }

    private DBDataPortObjectSpec createDbOutSpec(final DBDataPortObjectSpec inSpec, final ExecutionMonitor exec,
        final boolean checkRetrieveMetadata) throws InvalidSettingsException, CanceledExecutionException {

        final DBSession session = inSpec.getDBSession();
        final DBDataObject data = inSpec.getData();

        String newQuery =
            createQuery(data.getQuery(), session.getDBStatementManipulator(), session.getDBStatementGenerator(), exec);
        exec.setMessage("Retrieving result specification.");

        final DBDataObject newData = createOutSpec(inSpec, newQuery, checkRetrieveMetadata, exec);
        return new DBDataPortObjectSpec(session.getID(), newData);
    }

    private String createQuery(final SQLQuery query, final DBStatementManipulator manipulator,
        final DBStatementGenerator generator, final ExecutionMonitor exec) throws CanceledExecutionException {

        final SettingsModelBoolean addCountStar = m_config.getAddCountStar();
        DBTableName tableName = new DBTableName("table_" + System.identityHashCode(this));
        final List<String> groupByCols = m_config.getGroupByCols().getIncludeList();

        final ColumnNamePolicy columnNamePolicy =
            ColumnNamePolicy.getPolicy4Label(m_config.getColumnNamePolicy().getStringValue());

        final GroupByColumnNameGenerator columnNameGenerator = new DefaultGroupByColumnNameGenerator(columnNamePolicy);

        final List<Pair<String, DBAggregationFunction>> aggValues = m_aggregationFunction2Use.stream()
            .map(f -> new Pair<>(f.getColumnSpec().getName(), f.getFunction())).collect(Collectors.toList());

        final String countStarColumnName = m_config.getCountStarColName().getStringValue();
        final GroupByParameters parameters = new GroupByParameters(query, tableName, groupByCols,
            addCountStar.getBooleanValue(), countStarColumnName, aggValues, columnNameGenerator);

        return generator.createGroupByStatement(parameters).getQuery();
    }

    /**
     * @param inSpec Spec of the input table
     * @param manipulator
     * @param checkRetrieveMetadata
     * @return Spec of the output table
     * @throws InvalidSettingsException if settings do not match the input specification
     * @throws CanceledExecutionException
     */
    private DBDataObject createOutSpec(final DBDataPortObjectSpec inSpec, final String query,
        final boolean ignoreExceptions, final ExecutionMonitor exec)
        throws InvalidSettingsException, CanceledExecutionException {

        final DBSession session = inSpec.getDBSession();
        final DBAggregationFunctionRegistry functionRegistry = session.getAggregationFunctionRegistry();

        DataTableSpec dataTableSpec = inSpec.getData().getKNIMETableSpec();

        try {
            final DBDataObject resultSpecFromDB =
                session.getDBMetaDataReader().getDBDataObject(exec, new SQLQuery(query));
            return resultSpecFromDB;
        } catch (SQLException e) {
            NodeLogger.getLogger(getClass()).info("Could not determine table spec from database, trying to guess now",
                e);
            if (!ignoreExceptions) {
                throw new InvalidSettingsException("Error in automatically build sql statement: " + e.getMessage());
            }
        }

        final List<DataColumnSpec> colSpecs = new ArrayList<>();
        // Add all group by columns
        for (String col : m_config.getGroupByCols().getIncludeList()) {
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec(col);
            if (columnSpec == null) {
                throw new InvalidSettingsException("Group column '" + col + "' not found in input table");
            }
            colSpecs.add(columnSpec);
        }

        if (m_config.getAddCountStar().getBooleanValue()) {
            colSpecs.add(
                new DataColumnSpecCreator(m_config.getCountStarColName().getStringValue(), LongCell.TYPE).createSpec());
        }

        final ColumnNamePolicy columnNamePolicy =
            ColumnNamePolicy.getPolicy4Label(m_config.getColumnNamePolicy().getStringValue());

        // Add aggregated columns
        for (int i = 0; i < m_aggregationFunction2Use.size(); i++) {
            final DBColumnAggregationFunctionRow row = m_aggregationFunction2Use.get(i);
            final String col = row.getColumnSpec().getName();
            final String methodId = row.getFunction().getId();

            if (dataTableSpec.getColumnSpec(col) == null) {
                throw new InvalidSettingsException("Column '" + col + "' for aggregation function "
                    + row.getFunction().getLabel() + " does not exist");
            }

            final DBAggregationFunction function = functionRegistry.getAggregationFunction(methodId);

            // Get type of column after aggregation
            final DataType type = function.getType(dataTableSpec.getColumnSpec(col).getType());
            colSpecs.add(new DataColumnSpecCreator(generateColumnName(columnNamePolicy, row), type).createSpec());
        }

        dataTableSpec = new DataTableSpec(colSpecs.toArray(new DataColumnSpec[colSpecs.size()]));

        //TODO
        return new DBDataObject(new SQLQuery(query), dataTableSpec, null);
    }

    /**
     *
     * @param policy the {@link ColumnNamePolicy}
     * @param row {@link DBColumnAggregationFunctionRow}
     * @return New column name based on the naming policy
     */
    public static String generateColumnName(final ColumnNamePolicy policy, final DBColumnAggregationFunctionRow row) {
        final String columnName = row.getColumnSpec().getName();
        final String method = row.getFunction().getColumnName();
        switch (policy) {
            case KEEP_ORIGINAL_NAME:
                return columnName;
            case AGGREGATION_METHOD_COLUMN_NAME:
                return method + "(" + columnName + ")";
            case COLUMN_NAME_AGGREGATION_METHOD:
                return columnName + "(" + method + ")";
            default:
                return columnName;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        if (m_settings != null) {
            m_settings.copyTo(settings);
        } else {
            m_config.saveSettings(settings);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettings(settings);
        m_settings = new NodeSettings("copy");
        settings.copyTo(m_settings);
    }

}
