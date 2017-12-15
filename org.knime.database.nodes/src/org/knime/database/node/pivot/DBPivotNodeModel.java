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
package org.knime.database.node.pivot;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.knime.base.node.preproc.groupby.ColumnNamePolicy;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelFilterString;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.util.Pair;
import org.knime.database.aggregation.AggregationFunction;
import org.knime.database.aggregation.DBAggregationFunction;
import org.knime.database.aggregation.InvalidAggregationFunction;
import org.knime.database.api.DBAggregationFunctionRegistry;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBRowOutput;
import org.knime.database.api.DBSession;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DBTableSpec;
import org.knime.database.api.PivotColumnNameGenerator;
import org.knime.database.api.PivotParameters;
import org.knime.database.api.SQLQuery;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.groupby.dialog.DBAggregationFunctionProvider;
import org.knime.database.node.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBDataWithReadingPortObject;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 * The node model of the database pivot node
 *
 * @author Lara Gorini
 */
final class DBPivotNodeModel extends DBNodeModel {

    /**
     * Config key for the manual aggregation methods applied to the columns.
     */
    static final String CFG_AGGREGATION_FUNCTIONS = "manualAggregationFunctions";

    private final SettingsModelFilterString m_groupByCols = createGroupByModel();

    private final SettingsModelFilterString m_pivotCols = createPivotModel();

    private final SettingsModelString m_columnNamePolicy = createPolicyModel();

    private final List<DBColumnAggregationFunctionRow> m_aggregationFunction2Use = new LinkedList<>();

    private NodeSettings m_settings = null;

    /**
     * Creates a new database pivot node.
     */
    protected DBPivotNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    static SettingsModelFilterString createGroupByModel() {
        return new SettingsModelFilterString("groupByColumns");
    }

    static SettingsModelFilterString createPivotModel() {
        return new SettingsModelFilterString("pivotColumns");
    }

    static SettingsModelString createPolicyModel() {
        return new SettingsModelString("columnNamePolicy", ColumnNamePolicy.getDefault().getLabel());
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
        final DBDataWithReadingPortObject outObject =
            new DBDataWithReadingPortObject(spec.getSessionID(), spec.getData());
        return new PortObject[]{outObject};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)inSpecs[0];
        final DataTableSpec tableSpec = dbSpec.getData().getKNIMETableSpec();
        final DBSession dbSession = dbSpec.getDBSession();

        final DBAggregationFunctionRegistry functionRegistry = dbSession.getAggregationFunctionRegistry();
        final DBAggregationFunctionProvider functionProvider = new DBAggregationFunctionProvider(functionRegistry);

        final List<DBColumnAggregationFunctionRow> columnFunctions = DBColumnAggregationFunctionRow
            .loadFunctions(m_settings, DBPivotNodeModel.CFG_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);
        final ArrayList<DBColumnAggregationFunctionRow> invalidColAggrs = new ArrayList<>(1);
        final Set<String> usedColNames = new HashSet<>(tableSpec.getNumColumns());

        usedColNames.addAll(m_groupByCols.getIncludeList());
        usedColNames.addAll(m_pivotCols.getIncludeList());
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
                    throw new InvalidSettingsException(
                        "Wrong aggregation function configuration '" + function.getLabel() + "' of column '"
                            + row.getColumnSpec().getName() + "': " + e.getMessage(),
                        e);
                }
            }
            usedColNames.add(row.getColumnSpec().getName());
            m_aggregationFunction2Use.add(row);
        }

        errorHandling(invalidColAggrs);

        DBDataPortObjectSpec resultSpec;
        try {
            resultSpec = createDbOutSpec(dbSpec, new ExecutionMonitor());
        } catch (CanceledExecutionException e) {
            resultSpec = null;
        }
        return new PortObjectSpec[]{resultSpec};
    }

    private void errorHandling(final ArrayList<DBColumnAggregationFunctionRow> invalidColAggrs)
        throws InvalidSettingsException {

        if (m_aggregationFunction2Use.isEmpty()) {
            throw new InvalidSettingsException("No aggregation columns selected.");
        }

        if (m_groupByCols.getIncludeList().isEmpty()) {
            setWarningMessage("No grouping column included. Aggregate complete table");
        }

        if (m_pivotCols.getIncludeList().isEmpty()) {
            throw new InvalidSettingsException("No pivot columns selected.");
        }

        if (!invalidColAggrs.isEmpty()) {
            setWarningMessage(invalidColAggrs.size() + " aggregation functions ignored due to incompatible columns.");
        }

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

        final DBSession dbSession = inSpec.getDBSession();
        final DBDataObject data = inSpec.getData();

        try {
            String newQuery = createQuery(dbSession, data, exec);

            exec.setMessage("Retrieving result specification.");

            final DBMetaDataReader dbmetaDataReader = dbSession.getDBMetaDataReader();
            final DBDataObject newData = dbmetaDataReader.getDBDataObject(exec, new SQLQuery(newQuery));
            return new DBDataPortObjectSpec(dbSession.getID(), newData);
            //return new DatabasePortObject(new DatabasePortObjectSpec(newData.getKNIMETableSpec(), (ModelContentRO) null));
        } catch (SQLException | IOException e) {
            throw new InvalidSettingsException("Failure during query generation. Error: " + e.getMessage(), e);
        }
    }

    private String createQuery(final DBSession dbSession, final DBDataObject data, final ExecutionMonitor exec)
        throws SQLException, CanceledExecutionException, IOException {

        exec.setMessage("Getting pivot values.");

        final DBStatementGenerator statementGenerator = dbSession.getDBStatmentGenerator();
        final SQLQuery sqlQuery = data.getQuery();

        final Map<DataColumnSpec, Set<Object>> pivotElements = getPivotElements(dbSession, data, exec);

        exec.setProgress(0.8, "Getting aggregation methods and columns.");
        final List<String> groupByColumns = m_groupByCols.getIncludeList();
        final List<Pair<String, DBAggregationFunction>> aggregationValues = getAggregationValues(exec);

        final ColumnNamePolicy pivotColPolicy = ColumnNamePolicy.getPolicy4Label(m_columnNamePolicy.getStringValue());
        final PivotColumnNameGenerator pivotColName = new PivotColumnNameGeneratorImpl(pivotColPolicy);

        PivotParameters pivotParameters =
            new PivotParameters(sqlQuery, groupByColumns, pivotElements, aggregationValues, pivotColName);

        exec.setProgress(0.9, "Creating query.");
        exec.checkCanceled();

        return statementGenerator.createPivotStatement(pivotParameters).getQuery();
    }

    private Map<DataColumnSpec, Set<Object>> getPivotElements(final DBSession dbSession, final DBDataObject data,
        final ExecutionMonitor exec) throws CanceledExecutionException, SQLException, IOException {

        final DataTableSpec dataTableSpec = data.getKNIMETableSpec();
        final DBTableSpec dbTableSpec = data.getDBTableSpec();
        final SQLQuery sqlQuery = data.getQuery();
        final DBStatementManipulator statementManipulator = dbSession.getDBStatmentManipulator();
        final DBReader dbReader = dbSession.getDBReader();

        final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
        final ExecutionMonitor subExec = exec.createSubProgress(0.7);
        final List<String> pivotColumns = m_pivotCols.getIncludeList();
        int counter = 1;
        for (String pivotColumn : pivotColumns) {
            subExec.setProgress(counter / (double)pivotColumns.size(), "Fetching unique values for column "
                + pivotColumn + ". There are " + (pivotColumns.size() - counter) + " columns left.");
            DataColumnSpec columnSpec = dataTableSpec.getColumnSpec(pivotColumn);
            final String valueQueryString = "SELECT DISTINCT " + statementManipulator.quoteIdentifier(pivotColumn)
                + " FROM (" + sqlQuery.getQuery() + ") T";

            DBTypeConverterRegistry typeConverterRegistry = dbSession.getTypeConverterRegistry();
            DB2KNIMETypeConverterFactory[] converters = new DB2KNIMETypeConverterFactory[1];

            DBColumn[] columns = dbTableSpec.getColumns();

            for (int i = 0; i < columns.length; i++) {

                if (pivotColumn.equals(columns[i].getName())) {
                    DB2KNIMETypeConverterFactory db2KnimeConverter =
                        typeConverterRegistry.getDB2KnimeDefaultConverter(columns[i].getColumnType());

                    converters[0] = db2KnimeConverter;
                    break;
                }
            }

            SQLQuery valueQuery = new SQLQuery(valueQueryString);
            //TODO check this
            try (DBRowOutput rowOutput = dbReader.readTable(exec, valueQuery, null, converters)) {
                exec.checkCanceled();
                final Set<Object> vals = new HashSet<>();
                while (rowOutput.hasNext()) {
                    DataRow dataRow = rowOutput.next();
                    vals.add(dataRow.getCell(0).toString());
                }
                pivotElements.put(columnSpec, vals);
                counter++;
            }
        }
        return pivotElements;
    }

    private List<Pair<String, DBAggregationFunction>> getAggregationValues(final ExecutionMonitor exec)
        throws CanceledExecutionException {
        final List<Pair<String, DBAggregationFunction>> aggValues = new LinkedList<>();
        for (int i = 0; i < m_aggregationFunction2Use.size(); i++) {
            exec.checkCanceled();
            final DBColumnAggregationFunctionRow aggregationFunction = m_aggregationFunction2Use.get(i);
            String colName = aggregationFunction.getColumnSpec().getName();
            DBAggregationFunction function = aggregationFunction.getFunction();
            aggValues.add(new Pair<>(colName, function));
        }
        return aggValues;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        if (m_settings != null) {
            m_settings.copyTo(settings);
        } else {
            m_groupByCols.saveSettingsTo(settings);
            m_pivotCols.saveSettingsTo(settings);
            m_columnNamePolicy.saveSettingsTo(settings);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_groupByCols.validateSettings(settings);
        m_pivotCols.validateSettings(settings);

        SettingsModelString cloneSettings =
            (SettingsModelString)m_columnNamePolicy.createCloneWithValidatedValue(settings);

        String label = (cloneSettings).getStringValue();
        if (ColumnNamePolicy.getPolicy4Label(label) == null) {
            throw new InvalidSettingsException("Invalid column name policy");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_groupByCols.loadSettingsFrom(settings);
        m_pivotCols.loadSettingsFrom(settings);
        m_columnNamePolicy.loadSettingsFrom(settings);
        m_settings = new NodeSettings("copy");
        settings.copyTo(m_settings);
    }

    private static class PivotColumnNameGeneratorImpl implements PivotColumnNameGenerator {

        private final ColumnNamePolicy m_pivotColPolicy;

        /**
         * @param pivotColPolicy
         */
        public PivotColumnNameGeneratorImpl(final ColumnNamePolicy pivotColPolicy) {
            super();
            m_pivotColPolicy = pivotColPolicy;
        }

        @Override
        public String createColumnName(final String columnName, final DBAggregationFunction function,
            final List<Object> pivotValues) {
            String vals = "";
            Iterator<Object> iterator = pivotValues.iterator();
            while (iterator.hasNext()) {
                vals = vals + iterator.next() + "_";
            }
            vals = vals.substring(0, vals.length() - 1);
            String method = function.getColumnName();
            switch (m_pivotColPolicy) {
                case KEEP_ORIGINAL_NAME:
                    return vals + "+" + columnName;
                case AGGREGATION_METHOD_COLUMN_NAME:
                    return vals + "+" + method + "(" + columnName + ")";
                case COLUMN_NAME_AGGREGATION_METHOD:
                    return vals + "+" + columnName + " (" + method + ")";
                default:
                    throw new IllegalStateException("Unhandled column naming policy: " + m_pivotColPolicy);
            }
        }
    }

}
