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

package org.knime.database.dialect.groupby;

import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;

import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.model.impl.DefaultDBTable;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class GroupByParameters {

    private final SQLQuery m_query;

    private final DefaultDBTable m_tableName;

    private final List<String> m_groupByColumns;

    private final boolean m_addCountStar;

    private final String m_countStarColumnName;

    private final List<Pair<String, DBAggregationFunction>> m_aggregationValues;

    private final BiFunction<String, DBAggregationFunction, String> m_columnNameCreator;

    /**
     * Constructor for class GroupByParameters.
     *
     * @param query
     * @param tableName
     * @param groupByColumns
     * @param addCountStar
     * @param countStarColumnName
     * @param aggregationValues
     * @param columnNameCreator
     */
    public GroupByParameters(final SQLQuery query, final DefaultDBTable tableName, final List<String> groupByColumns,
        final boolean addCountStar, final String countStarColumnName,
        final List<Pair<String, DBAggregationFunction>> aggregationValues,
        final BiFunction<String, DBAggregationFunction, String> columnNameCreator) {

        m_query = query;
        m_tableName = tableName;
        m_groupByColumns = groupByColumns;
        m_addCountStar = addCountStar;
        m_countStarColumnName = countStarColumnName;
        m_aggregationValues = aggregationValues;
        m_columnNameCreator = Objects.requireNonNull(columnNameCreator, "columnNameCreator");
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
    public DefaultDBTable getTableName() {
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
     * Gets the {@linkplain BiFunction name creator} for columns that contain the results of function invocations.
     *
     * @return the {@linkplain BiFunction column name creator} to use when functions are applied.
     */
    public BiFunction<String, DBAggregationFunction, String> getColumnNameCreator() {
        return m_columnNameCreator;
    }

}
