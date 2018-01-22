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
 *   2017. dec. 12. (Mor_Kalla): created
 */
package org.knime.database.statement.pivot;

import java.util.List;
import java.util.stream.Collectors;

import org.knime.core.util.Pair;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotColumnNameGenerator;
import org.knime.database.function.aggregation.DBAggregationFunction;

/**
 * This class creates a SQL statement for pivoting using CASE WHEN keyword. A SQL statement for pivoting is built as
 * follows:
 *
 * SELECT outerSelectStatement innerStatement GROUP BY outerGroupByStatement
 *
 * The innerStatement combines the aggregation method with aggregation values and pivot values, respectively.
 *
 * @author Mor_Kalla
 */
public class CasePivotStatementGenerator extends DefaultPivotStatementGenerator {

    /**
     * Constructor for class CasePivotStatementGenerator.
     */
    public CasePivotStatementGenerator() {
        super();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected String createOuterSelectStatement(final DBStatementManipulator statementManipulator, final String query,
        final List<String> groupByColumnsList, final List<PivotColumnData> pivotColumnDatas,
        final List<Pair<String, DBAggregationFunction>> aggValues, final PivotColumnNameGenerator pivotColGenerator) {

        final String outerSelectStatement =
            groupByColumnsList.stream().map(columnName -> "T." + statementManipulator.quoteIdentifier(columnName))
                .collect(Collectors.joining(", "));

        return outerSelectStatement;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected StringBuilder createInnerStatement(final DBStatementManipulator statementManipulator, final String query,
        final List<String> groupByColumnsList, final List<PivotColumnData> pivotColumnDatas,
        final List<Pair<String, DBAggregationFunction>> aggValues, final PivotColumnNameGenerator pivotColGenerator) {

        final StringBuilder innerStatementBuilder = new StringBuilder();
        for (final PivotColumnData pivotData : pivotColumnDatas) {
            final StringBuilder caseStatement = new StringBuilder();
            for (Pair<String, DBAggregationFunction> entry : aggValues) {
                String columnName = entry.getFirst();
                DBAggregationFunction aggMethod = entry.getSecond();
                caseStatement.append(", ");
                caseStatement.append(aggMethod.getSQLFragment4SubQuery(statementManipulator, "T", "CASE WHEN "
                    + pivotData.getQuery() + " THEN " + statementManipulator.quoteIdentifier(columnName) + " END"));
                caseStatement.append(" ");
                caseStatement.append(statementManipulator
                    .quoteIdentifier(pivotColGenerator.createColumnName(columnName, aggMethod, pivotData.getValues())));
            }
            innerStatementBuilder.append(caseStatement);
        }

        innerStatementBuilder.append(" FROM (" + query + ") T");
        return innerStatementBuilder;

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected String createOuterGroupByStatement(final DBStatementManipulator statementManipulator, final String query,
        final List<String> groupByColumnsList, final List<PivotColumnData> pivotColumnDatas,
        final List<Pair<String, DBAggregationFunction>> aggValues, final PivotColumnNameGenerator pivotColGenerator) {

        return createOuterSelectStatement(statementManipulator, query, groupByColumnsList, pivotColumnDatas, aggValues,
            pivotColGenerator);
    }

}
