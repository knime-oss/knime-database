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

package org.knime.database.dialect.pivot;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.util.TriFunction;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class PivotParameters {

    private final SQLQuery m_query;

    private final List<String> m_groupByColumns;

    private final Map<DataColumnSpec, Set<Object>> m_pivotElements;

    private final List<Pair<String, DBAggregationFunction>> m_aggregationValues;

    private final TriFunction<String, DBAggregationFunction, List<Object>, String> m_columnNameCreator;

    /**
     * Constructor for class PivotParameters.
     *
     * @param query
     * @param groupByColumns
     * @param pivotElements
     * @param aggregationValues
     * @param columnNameCreator
     */
    public PivotParameters(final SQLQuery query, final List<String> groupByColumns,
        final Map<DataColumnSpec, Set<Object>> pivotElements,
        final List<Pair<String, DBAggregationFunction>> aggregationValues,
        final TriFunction<String, DBAggregationFunction, List<Object>, String> columnNameCreator) {
        m_query = query;
        m_groupByColumns = groupByColumns;
        m_pivotElements = pivotElements;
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
     * @return the groupByColumns
     */
    public List<String> getGroupByColumns() {
        return m_groupByColumns;
    }

    /**
     * @return the pivotElements
     */
    public Map<DataColumnSpec, Set<Object>> getPivotElements() {
        return m_pivotElements;
    }

    /**
     * @return the aggregationValues
     */
    public List<Pair<String, DBAggregationFunction>> getAggregationValues() {
        return m_aggregationValues;
    }

    /**
     * @return the {@linkplain TriFunction column name creator} to use.
     */
    public TriFunction<String, DBAggregationFunction, List<Object>, String> getColumnNameCreator() {
        return m_columnNameCreator;
    }

}
