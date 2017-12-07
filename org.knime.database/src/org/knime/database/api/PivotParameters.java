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

package org.knime.database.api;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.node.port.database.aggregation.DBAggregationFunction;
import org.knime.core.node.port.database.pivoting.PivotColumnNameGenerator;
import org.knime.core.util.Pair;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class PivotParameters {

    private final SQLQuery m_query;
    private final List<String> m_groupByColumns;
    private final Map<DataColumnSpec, Set<Object>> m_pivotElements;
    private final List<Pair<String, DBAggregationFunction>> m_aggregationValues;
    private final PivotColumnNameGenerator m_pivotColName;

    /**Constructor for class PivotParameters.
     * @param query
     * @param groupByColumns
     * @param pivotElements
     * @param aggregationValues
     * @param pivotColName
     */
    public PivotParameters(final SQLQuery query, final List<String> groupByColumns, final Map<DataColumnSpec, Set<Object>> pivotElements,
        final List<Pair<String, DBAggregationFunction>> aggregationValues, final PivotColumnNameGenerator pivotColName) {
        super();
        m_query = query;
        m_groupByColumns = groupByColumns;
        m_pivotElements = pivotElements;
        m_aggregationValues = aggregationValues;
        m_pivotColName = pivotColName;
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
     * @return the pivotColName
     */
    public PivotColumnNameGenerator getPivotColName() {
        return m_pivotColName;
    }





}
