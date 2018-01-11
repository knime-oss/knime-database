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

package org.knime.database.api.statement.groupby;

import java.util.List;

import org.knime.core.util.Pair;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.aggregation.DBAggregationFunction;
import org.knime.database.metadata.model.DBTableName;
import org.knime.database.statement.ColumnNamePolicy;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class GroupByParameters {

    private final SQLQuery m_query;

    private final DBTableName m_tableName;

    private final List<String> m_groupByColumns;

    private final boolean m_addCountStar;

    private final String m_countStarColumnName;

    private final List<Pair<String, DBAggregationFunction>> m_aggregationValues;

    private final ColumnNamePolicy m_columnNamePolicy;

    /**
     * Constructor for class GroupByParameters.
     *
     * @param query
     * @param tableName
     * @param groupByColumns
     * @param addCountStar
     * @param countStarColumnName
     * @param aggregationValues
     * @param columnNamePolicy
     */
    public GroupByParameters(final SQLQuery query, final DBTableName tableName, final List<String> groupByColumns, final boolean addCountStar,
        final String countStarColumnName, final List<Pair<String, DBAggregationFunction>> aggregationValues,
        final ColumnNamePolicy columnNamePolicy) {

        m_query = query;
        m_tableName = tableName;
        m_groupByColumns = groupByColumns;
        m_addCountStar = addCountStar;
        m_countStarColumnName = countStarColumnName;
        m_aggregationValues = aggregationValues;
        m_columnNamePolicy = columnNamePolicy;
    }

    /**
     * @return the query
     */
    public SQLQuery getQuery() {
        return m_query;
    }

    /**
     * @return the tableName
     */
    public DBTableName getTableName() {
        return m_tableName;
    }

    /**
     * @return the groupByColumns
     */
    public List<String> getGroupByColumns() {
        return m_groupByColumns;
    }

    /**
     * @return the countStar
     */
    public boolean isAddCountStar() {
        return m_addCountStar;
    }

    /**
     * @return the countStarColumnName
     */
    public String getCountStarColumnName() {
        return m_countStarColumnName;
    }

    /**
     * @return the aggregationValues
     */
    public List<Pair<String, DBAggregationFunction>> getAggregationValues() {
        return m_aggregationValues;
    }

    /**
     * @return the columnNamePolicy
     */
    public ColumnNamePolicy getColumnNamePolicy() {
        return m_columnNamePolicy;
    }

}
