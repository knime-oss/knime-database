/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.statement.groupby;

import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.groupby.GroupByColumnNameGenerator;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.statement.ColumnNamePolicy;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class DefaultGroupByColumnNameGenerator implements GroupByColumnNameGenerator {

    private final ColumnNamePolicy m_pivotColPolicy;

    /**
     * @param pivotColPolicy
     */
    public DefaultGroupByColumnNameGenerator(final ColumnNamePolicy pivotColPolicy) {
        m_pivotColPolicy = pivotColPolicy;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createColumnName(final String columnName, final DBAggregationFunction function) {

        final String method = function.getColumnName();
        switch (m_pivotColPolicy) {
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
    public String createGroupByAggregationColumnName(final DBStatementManipulator manipulator, final String tableName,
        final String origName, final DBAggregationFunction function) {

        StringBuilder builder = new StringBuilder(function.getSQLFragment(manipulator, tableName, origName));
        builder.append(" AS ");
        builder.append(manipulator.quoteIdentifier(createColumnName(origName, function)));

        return builder.toString();
    }

}
