/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 * ---------------------------------------------------------------------
 *
 * History
 *   2017. dec. 12. (Mor_Kalla): created
 */
package org.knime.database.statement.pivot;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.util.Pair;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.aggregation.DBAggregationFunction;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotColumnNameGenerator;
import org.knime.database.api.statement.pivot.PivotParameters;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;

/**
 * This class creates a SQL statement for pivoting using basic SQL. A SQL statement for pivoting is built as follows:
 *
 * SELECT outerSelectStatement innerStatement GROUP BY outerGroupByStatement
 *
 * The innerStatement combines the aggregation method with aggregation values and pivot values, respectively.
 *
 *
 * @author Mor_Kalla
 */
public class DefaultPivotStatementGenerator implements PivotStatementGenerator {

    /**
     * Constructor of DefaultPivotStatementGenerator
     */
    public DefaultPivotStatementGenerator() {

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPivotStatement(final DBStatementManipulator statementManipulator,
        final PivotParameters pivotParameters) {

        final SQLQuery query = pivotParameters.getQuery();
        final String queryString = query.getQuery();
        final List<String> groupByColumns = pivotParameters.getGroupByColumns();
        final Map<DataColumnSpec, Set<Object>> pivotElements = pivotParameters.getPivotElements();
        final List<Pair<String, DBAggregationFunction>> aggValues = pivotParameters.getAggregationValues();
        final PivotColumnNameGenerator pivotColGenerator = pivotParameters.getPivotColName();

        final List<PivotColumnData> pivotColumnDatas = getPivotDataQueries(statementManipulator, pivotElements);
        final String outerSelectStatement = createOuterSelectStatement(statementManipulator, queryString,
            groupByColumns, pivotColumnDatas, aggValues, pivotColGenerator);
        final StringBuilder innerStatement = createInnerStatement(statementManipulator, queryString, groupByColumns,
            pivotColumnDatas, aggValues, pivotColGenerator);
        final String outerGroupByStatement = createOuterGroupByStatement(statementManipulator, queryString,
            groupByColumns, pivotColumnDatas, aggValues, pivotColGenerator);
        return getResultStatement(outerSelectStatement, innerStatement, outerGroupByStatement).toString();

    }

    /**
     *
     * @param statementManipulator The {@link DBStatementManipulator} to use
     * @param pivotElements Columns and corresponding elements used as pivot
     * @return A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     */
    protected List<PivotColumnData> getPivotDataQueries(final DBStatementManipulator statementManipulator,
        final Map<DataColumnSpec, Set<Object>> pivotElements) {
        List<DataColumnSpec> columnSpecs = new LinkedList<>(pivotElements.keySet());
        final List<PivotColumnData> pivotColumnDatas = new LinkedList<>();
        getPivotColumnData(statementManipulator, pivotElements, columnSpecs, null, null, pivotColumnDatas);
        return pivotColumnDatas;
    }

    private void getPivotColumnData(final DBStatementManipulator statementManipulator,
        final Map<DataColumnSpec, Set<Object>> pivotElements, final List<DataColumnSpec> columnSpecs,
        final List<Object> parentVals, final List<DataColumnSpec> parentCols,
        final List<PivotColumnData> pivotColumnDatas) {

        final DataColumnSpec rootColumn = columnSpecs.get(0);
        final LinkedList<DataColumnSpec> restColNames = new LinkedList<>(columnSpecs);
        restColNames.remove(rootColumn);
        for (Object value : pivotElements.get(rootColumn)) {
            final List<Object> myVals = new LinkedList<>();
            final List<DataColumnSpec> myCols = new LinkedList<>();
            if (parentVals != null) {
                myVals.addAll(parentVals);
                myCols.addAll(parentCols);
            }
            myVals.add(value);
            myCols.add(rootColumn);
            if (!restColNames.isEmpty()) {
                getPivotColumnData(statementManipulator, pivotElements, restColNames, myVals, myCols, pivotColumnDatas);
            } else {
                pivotColumnDatas.add(new PivotColumnData(statementManipulator, myCols, myVals));
            }
        }
    }

    /**
     * @param statementManipulator The {@link DBStatementManipulator} to use
     * @param query Input query
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Outer SELECT statement
     */
    protected String createOuterSelectStatement(final DBStatementManipulator statementManipulator, final String query,
        final List<String> groupByColumnsList, final List<PivotColumnData> pivotColumnDatas,
        final List<Pair<String, DBAggregationFunction>> aggValues, final PivotColumnNameGenerator pivotColGenerator) {

        String groupbyColumns =
            groupByColumnsList.stream().map(columnName -> "T." + statementManipulator.quoteIdentifier(columnName))
                .collect(Collectors.joining(", "));

        StringBuilder outerSelectStatement = new StringBuilder(groupbyColumns);

        int idx = 1;
        for (PivotColumnData pivotColumnData : pivotColumnDatas) {
            String identifier = statementManipulator.quoteIdentifier("P_" + idx);
            int j = 1;
            for (Pair<String, DBAggregationFunction> pair : aggValues) {
                outerSelectStatement.append(", ");
                String pivotColName =
                    pivotColGenerator.createColumnName(pair.getFirst(), pair.getSecond(), pivotColumnData.getValues());
                String columnIdentifier = identifier + ".c" + j;
                outerSelectStatement.append(columnIdentifier).append(" ")
                    .append(statementManipulator.quoteIdentifier(pivotColName));
                j++;
            }
            idx++;
        }

        outerSelectStatement.append(" FROM (" + query + ") T");
        return outerSelectStatement.toString();
    }

    /**
     * delete the last comma if any from the given parameter
     *
     * @param outerSelectStatement
     */
    protected void deleteTheLastCommaFromStringBuilder(final StringBuilder outerSelectStatement) {
        if (outerSelectStatement.length() > 2) {
            outerSelectStatement.delete(outerSelectStatement.length() - 2, outerSelectStatement.length());
        }
    }

    /**
     * @param statementManipulator The {@link DBStatementManipulator} to use
     * @param query Input query
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Inner SQL statement
     */
    protected StringBuilder createInnerStatement(final DBStatementManipulator statementManipulator, final String query,
        final List<String> groupByColumnsList, final List<PivotColumnData> pivotColumnDatas,
        final List<Pair<String, DBAggregationFunction>> aggValues, final PivotColumnNameGenerator pivotColGenerator) {

        final StringBuilder aggregationValueBuilder = new StringBuilder();
        int idx = 1;
        for (Pair<String, DBAggregationFunction> entry : aggValues) {
            final String columnName = entry.getFirst();
            final String sqlFragment = entry.getSecond().getSQLFragment(statementManipulator, "A", columnName);
            aggregationValueBuilder.append(sqlFragment + " c" + idx + ", ");
            idx++;
        }
        deleteTheLastCommaFromStringBuilder(aggregationValueBuilder);

        StringBuilder columnsGroupBy = new StringBuilder();
        StringBuilder columnsGroupByOperator = new StringBuilder();
        ArrayList<String> columnsGroupByOuterSelection = new ArrayList<>(groupByColumnsList.size());

        idx = 1;
        for (final String columnName : groupByColumnsList) {
            final String quotedColumnName = statementManipulator.quoteIdentifier(columnName);
            columnsGroupBy.append(quotedColumnName + " g" + idx).append(", ");
            columnsGroupByOuterSelection.add("T." + quotedColumnName);
            columnsGroupByOperator.append(quotedColumnName).append(", ");
            idx++;
        }
        deleteTheLastCommaFromStringBuilder(columnsGroupByOperator);

        StringBuilder innerStatement = new StringBuilder();

        idx = 1;
        for (PivotColumnData pivotData : pivotColumnDatas) {
            innerStatement.append(" LEFT JOIN ");
            final String identifier = statementManipulator.quoteIdentifier("P_" + idx);

            innerStatement.append("(SELECT ").append(columnsGroupBy).append(aggregationValueBuilder).append(" FROM (")
                .append(query).append(") A WHERE ").append(pivotData.getQuery());

            if (columnsGroupByOperator.length() > 0) {
                innerStatement.append(" GROUP BY ").append(columnsGroupByOperator);
            }

            innerStatement.append(") ").append(identifier);
            idx++;
            StringBuilder onStatement = new StringBuilder();
            for (int i = 1; i < columnsGroupByOuterSelection.size() + 1; i++) {
                if (i != 1) {
                    onStatement.append(" AND ");
                }
                onStatement.append("(").append(columnsGroupByOuterSelection.get(i - 1)).append("=").append(identifier)
                    .append(".g").append(i).append(")");
            }
            if (onStatement.length() > 0) {
                innerStatement.append(" ON ").append(onStatement);
            }
        }

        return innerStatement;
    }

    /**
     * @param statementManipulator The {@link DBStatementManipulator} to use
     * @param query Input query
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Outer GROUP BY statement
     */
    protected String createOuterGroupByStatement(final DBStatementManipulator statementManipulator, final String query,
        final List<String> groupByColumnsList, final List<PivotColumnData> pivotColumnDatas,
        final List<Pair<String, DBAggregationFunction>> aggValues, final PivotColumnNameGenerator pivotColGenerator) {

        StringBuilder outerGroupByStatement = new StringBuilder();

        for (String columnName : groupByColumnsList) {
            final String quotedColumnName = "T." + statementManipulator.quoteIdentifier(columnName);
            outerGroupByStatement.append(quotedColumnName).append(", ");
        }

        for (int i = 1; i < pivotColumnDatas.size() + 1; i++) {
            String identifier = statementManipulator.quoteIdentifier("P_" + i);
            for (int j = 1; j < aggValues.size() + 1; j++) {
                outerGroupByStatement.append(identifier).append(".c").append(j).append(", ");
            }
        }
        deleteTheLastCommaFromStringBuilder(outerGroupByStatement);
        return outerGroupByStatement.toString();
    }

    private StringBuilder getResultStatement(final String outerSelectStatement, final StringBuilder innerStatement,
        final String outerGroupByStatement) {

        StringBuilder result = new StringBuilder();
        result.append(" SELECT " + outerSelectStatement);
        result.append(innerStatement);
        if (outerGroupByStatement.length() > 0) {
            result.append(" GROUP BY " + outerGroupByStatement);
        }
        return result;

    }

}
