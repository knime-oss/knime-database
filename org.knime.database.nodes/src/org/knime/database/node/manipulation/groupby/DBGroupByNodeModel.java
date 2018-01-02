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

import org.knime.base.node.preproc.groupby.ColumnNamePolicy;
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
import org.knime.core.node.defaultnodesettings.SettingsModelFilterString;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.aggregation.AggregationFunction;
import org.knime.database.api.aggregation.DBAggregationFunction;
import org.knime.database.api.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.api.aggregation.InvalidAggregationFunction;
import org.knime.database.api.session.DBSession;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.manipulation.groupby.column.DBColumnAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.pattern.DBPatternAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.type.DBDataTypeAggregationFunctionRow;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * @author Tobias Koetter, KNIME AG, Zurich, Switzerland
 */
final class DBGroupByNodeModel extends DBNodeModel {

    /**
     * Config key for the add count star option.
     */
    static final String CFG_ADD_COUNT_STAR = "addCountStar";

    /**
     * Config key for the columns that will be grouped.
     */
    static final String CFG_GROUP_BY_COLUMNS = "groupByColumns";

    /**
     * Config key for the name policy of aggregated columns.
     */
    static final String CFG_COLUMN_NAME_POLICY = "columnNamePolicy";

    /**
     * Config key for the manual aggregation methods applied to the columns.
     */
    static final String CFG_AGGREGATION_FUNCTIONS = "manualAggregationFunctions";

    /**
     * Config key for the pattern based aggregation methods applied to the columns.
     */
    static final String CFG_PATTERN_AGGREGATION_FUNCTIONS = "patternAggregationFunctions";

    /**
     * Config key for the type based aggregation methods applied to the columns.
     */
    static final String CFG_TYPE_AGGREGATION_FUNCTIONS = "typeAggregationFunctions";

    private final SettingsModelBoolean m_addCountStar = new SettingsModelBoolean(CFG_ADD_COUNT_STAR, false);

    private final SettingsModelString m_countStarColName = createCountStarColNameModel();

    /**
     * @return the count star result column name
     */
    static SettingsModelString createCountStarColNameModel() {
        final SettingsModelString model = new SettingsModelString("countStarColName", "COUNT(*)");
        model.setEnabled(false);
        return model;
    }

    private final SettingsModelFilterString m_groupByCols = new SettingsModelFilterString(CFG_GROUP_BY_COLUMNS);

    private final SettingsModelString m_columnNamePolicy =
        new SettingsModelString(CFG_COLUMN_NAME_POLICY, ColumnNamePolicy.getDefault().getLabel());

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
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        super.saveSettingsTo(settings);
        if (m_settings != null) {
            m_settings.copyTo(settings);
        } else {
            //initialize the node settings
            m_addCountStar.saveSettingsTo(settings);
            m_countStarColName.saveSettingsTo(settings);
            m_groupByCols.saveSettingsTo(settings);
            m_columnNamePolicy.saveSettingsTo(settings);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.validateSettings(settings);
        m_groupByCols.validateSettings(settings);
        final boolean addCountStar =
            ((SettingsModelBoolean)m_addCountStar.createCloneWithValidatedValue(settings)).getBooleanValue();
        final String colName =
            ((SettingsModelString)m_countStarColName.createCloneWithValidatedValue(settings)).getStringValue();
        if (addCountStar && (colName == null || colName.isEmpty())) {
            throw new IllegalArgumentException("Please specify the count(*) column name");
        }
        if (ColumnNamePolicy
            .getPolicy4Label(((SettingsModelString)m_columnNamePolicy.createCloneWithValidatedValue(settings))
                .getStringValue()) == null) {
            throw new InvalidSettingsException("Invalid column name policy");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadValidatedSettingsFrom(settings);
        m_addCountStar.loadSettingsFrom(settings);
        m_countStarColName.loadSettingsFrom(settings);
        m_groupByCols.loadSettingsFrom(settings);
        m_columnNamePolicy.loadSettingsFrom(settings);
        m_settings = new NodeSettings("copy");
        settings.copyTo(m_settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected final PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws CanceledExecutionException, Exception {
        exec.setMessage("Retrieving metadata from database");
        final DBDataPortObject dbObject = (DBDataPortObject)inData[0];
        final DBDataPortObjectSpec spec = createDbOutSpec((DBDataPortObjectSpec)dbObject.getSpec(), exec);
        final DBDataPortObject outObject = new DBDataPortObject(spec.getSessionID(), spec.getData());
        return new PortObject[]{outObject};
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

        final List<DBColumnAggregationFunctionRow> columnFunctions = DBColumnAggregationFunctionRow
            .loadFunctions(m_settings, DBGroupByNodeModel.CFG_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);
        final ArrayList<DBColumnAggregationFunctionRow> invalidColAggrs = new ArrayList<>(1);
        final Set<String> usedColNames = new HashSet<>(tableSpec.getNumColumns());
        usedColNames.addAll(m_groupByCols.getIncludeList());
        m_aggregationFunction2Use.clear();
        for (DBColumnAggregationFunctionRow row : columnFunctions) {
            final DataColumnSpec columnSpec = row.getColumnSpec();
            final DataColumnSpec inputSpec = tableSpec.getColumnSpec(columnSpec.getName());
            final AggregationFunction function = row.getFunction();
            if (inputSpec == null || !inputSpec.getType().equals(columnSpec.getType())) {
                invalidColAggrs.add(row);
                continue;
            }
            if (function instanceof InvalidAggregationFunction) {
                throw new InvalidSettingsException(((InvalidAggregationFunction)function).getErrorMessage());
            }
            if (function.hasOptionalSettings()) {
                try {
                    function.configure(tableSpec);
                } catch (InvalidSettingsException e) {
                    throw new InvalidSettingsException("Exception in aggregation function " + function.getLabel()
                        + " of column " + row.getColumnSpec().getName() + ": " + e.getMessage());
                }
            }
            usedColNames.add(row.getColumnSpec().getName());
            m_aggregationFunction2Use.add(row);
        }
        final List<DBPatternAggregationFunctionRow> patternFunctions = DBPatternAggregationFunctionRow
            .loadFunctions(m_settings, CFG_PATTERN_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);
        if (tableSpec.getNumColumns() > usedColNames.size() && !patternFunctions.isEmpty()) {
            for (final DataColumnSpec spec : tableSpec) {
                if (!usedColNames.contains(spec.getName())) {
                    for (final DBPatternAggregationFunctionRow patternFunction : patternFunctions) {
                        final Pattern pattern = patternFunction.getRegexPattern();
                        final DBAggregationFunction function = patternFunction.getFunction();
                        if (pattern != null && pattern.matcher(spec.getName()).matches()
                            && function.isCompatible(spec.getType())) {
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
            .loadFunctions(m_settings, CFG_TYPE_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);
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
        if (m_groupByCols.getIncludeList().isEmpty() && m_aggregationFunction2Use.isEmpty()
            && !m_addCountStar.getBooleanValue()) {
            throw new InvalidSettingsException(
                "Please select at least one group or aggregation function or the " + "COUNT(*) option.");
        }
        if (!invalidColAggrs.isEmpty()) {
            setWarningMessage(invalidColAggrs.size() + " aggregation functions ignored due to incompatible columns.");
        }
        //TODO boolean retrive
        DBDataPortObjectSpec resultSpec;
        try {
            resultSpec = createDbOutSpec(dbSpec, new ExecutionMonitor());
        } catch (CanceledExecutionException e) {
            resultSpec = null;
        }
        return new PortObjectSpec[]{resultSpec};
    }

    /**
     * @param inSpec Spec of the input database object
     * @param exec The {@link ExecutionMonitor}
     * @return Spec of the output database object
     * @throws InvalidSettingsException if the current settings are invalid
     * @throws CanceledExecutionException if execution is canceled
     */
    private DBDataPortObjectSpec createDbOutSpec(final DBDataPortObjectSpec inSpec, final ExecutionMonitor exec)
        throws InvalidSettingsException, CanceledExecutionException {

        // final boolean checkRetrieveMetadata

        final DBSession session = inSpec.getDBSession();
        final DBDataObject data = inSpec.getData();

        String newQuery = createQuery(data.getQuery().getQuery(), session.getDBStatmentManipulator());

        exec.setMessage("Retrieving result specification.");

        final DBDataObject newData = createOutSpec(inSpec, newQuery, true, exec);
        return new DBDataPortObjectSpec(session.getID(), newData);
        //return new DatabasePortObject(new DatabasePortObjectSpec(newData.getKNIMETableSpec(), (ModelContentRO) null));
    }

    /**
     * @param connection
     * @param query Query for the input table
     * @param manipulator Statement manipulator for the current database
     * @return SQL query that applies a group by to the input query
     */
    private String createQuery(final String query, final DBStatementManipulator manipulator) {
        final StringBuilder buf = new StringBuilder();
        //TODO DBReader.SQL_QUERY_SEPARATOR
        final String[] queries = query.split(";");
        for (int i = 0; i < queries.length - 1; i++) {
            buf.append(queries[i]);
            buf.append(";");
        }

        final String selectQuery = queries[queries.length - 1];
        // Build identifier for input table
        String tableName = "table_" + System.identityHashCode(this);
        final StringBuilder columnBuf = new StringBuilder();
        final List<String> groupByCols = m_groupByCols.getIncludeList();
        // Add group by columns
        for (int i = 0; i < groupByCols.size(); i++) {
            columnBuf.append(manipulator.quoteIdentifier(groupByCols.get(i)));
            if (i + 1 < groupByCols.size() || m_aggregationFunction2Use.size() > 0
                || m_addCountStar.getBooleanValue()) {
                columnBuf.append(", ");
            }
        }
        final ColumnNamePolicy columnNamePolicy = ColumnNamePolicy.getPolicy4Label(m_columnNamePolicy.getStringValue());
        if (m_addCountStar.getBooleanValue()) {
            columnBuf.append("COUNT(*) AS " + manipulator.quoteIdentifier(m_countStarColName.getStringValue()));
            if (!m_aggregationFunction2Use.isEmpty()) {
                columnBuf.append(", ");
            }
        }
        // Add aggregated columns
        for (int i = 0; i < m_aggregationFunction2Use.size(); i++) {
            final DBColumnAggregationFunctionRow row = m_aggregationFunction2Use.get(i);
            columnBuf.append(row.getSQLFragment(manipulator, tableName));
            columnBuf.append(" AS ");
            columnBuf.append(manipulator.quoteIdentifier(generateColumnName(columnNamePolicy, row)));
            if (i + 1 < m_aggregationFunction2Use.size()) {
                columnBuf.append(", ");
            }
        }
        //we add this hack since google big query requires the AS here but Oracle for example does not supports it
        //final boolean appendAs = connection.getDriver().toLowerCase().contains("googlebigquery");
        //TODO
        final boolean appendAs = true;

        buf.append("SELECT " + columnBuf.toString() + " FROM (" + selectQuery + ") ");
        if (appendAs) {
            buf.append("AS ");
        }
        buf.append(manipulator.quoteIdentifier(tableName));
        // build GROUP BY clause
        if (!groupByCols.isEmpty()) {
            buf.append(" GROUP BY ");
        }
        for (int i = 0; i < groupByCols.size(); i++) {
            buf.append(manipulator.quoteIdentifier(groupByCols.get(i)));
            if (i + 1 < groupByCols.size()) {
                buf.append(", ");
            }
        }
        return buf.toString();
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
        // Try get spec from database

        final DBSession session = inSpec.getDBSession();
        final DBStatementManipulator manipulator = session.getDBStatmentManipulator();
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
            // Otherwise guess spec
        }

        final List<DataColumnSpec> colSpecs = new ArrayList<>();
        // Add all group by columns
        for (String col : m_groupByCols.getIncludeList()) {
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec(col);
            if (columnSpec == null) {
                throw new InvalidSettingsException("Group column '" + col + "' not found in input table");
            }
            colSpecs.add(columnSpec);
        }
        if (m_addCountStar.getBooleanValue()) {
            //TODO
            //manipulator.getValidColumnName
            colSpecs.add(new DataColumnSpecCreator(m_countStarColName.getStringValue(), LongCell.TYPE).createSpec());
        }
        final ColumnNamePolicy columnNamePolicy = ColumnNamePolicy.getPolicy4Label(m_columnNamePolicy.getStringValue());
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
            //TODO
            //manipulator.getValidColumnName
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

}
