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

package org.knime.database.function.aggregation.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.knime.core.node.NodeLogger;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunctionFactory;
import org.knime.database.function.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.impl.functions.AvgDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CountDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.FirstDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.LastDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MaxDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MinDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.SumDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.custom.CustomDBAggregationFunction;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class DefaultDBAggregationFunctionRegistry implements DBAggregationFunctionRegistry {

    private static final DBAggregationFunctionFactory[] DEFAULT_AGGREGATION_FUNCTIONS =
        new DBAggregationFunctionFactory[]{new AvgDBAggregationFunction.Factory(),
            new CountDBAggregationFunction.Factory(), new FirstDBAggregationFunction.Factory(),
            new LastDBAggregationFunction.Factory(), new MaxDBAggregationFunction.Factory(),
            new MinDBAggregationFunction.Factory(), new SumDBAggregationFunction.Factory()};

    private final Map<String, DBAggregationFunctionFactory> m_aggregationFunctions;

    /**
     * Constructor for class DefaultDBAggregationFunctionProvider.
     *
     * @param stmtManipulator
     * @param aggregationFunctions
     */
    public DefaultDBAggregationFunctionRegistry(final DBStatementManipulator stmtManipulator,
        final DBAggregationFunctionFactory... aggregationFunctions) {

        final DBAggregationFunctionFactory[] aggFunctions =
            aggregationFunctions != null ? aggregationFunctions : DEFAULT_AGGREGATION_FUNCTIONS;

        m_aggregationFunctions = new HashMap<>(aggFunctions.length);
        for (DBAggregationFunctionFactory function : aggFunctions) {
            final DBAggregationFunctionFactory duplicateFunction =
                m_aggregationFunctions.put(function.getId(), function);
            if (duplicateFunction != null) {
                NodeLogger.getLogger(DefaultDBAggregationFunctionRegistry.class)
                    .error("Duplicate aggregation function found for id: " + function.getId() + " class 1: "
                        + function.getClass().getName() + " class 2: " + duplicateFunction.getClass().getName());
            }
        }

        addTheCustomIfItDoesNotExists();

    }

    private void addTheCustomIfItDoesNotExists() {
        if (!m_aggregationFunctions.containsKey(CustomDBAggregationFunction.ID)) {
            final DBAggregationFunctionFactory customFunction = new CustomDBAggregationFunction.Factory();
            m_aggregationFunctions.put(customFunction.getId(), customFunction);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Collection<DBAggregationFunction> getAggregationFunctions() {
        final List<DBAggregationFunction> clone = new ArrayList<>(m_aggregationFunctions.size());
        for (DBAggregationFunctionFactory function : m_aggregationFunctions.values()) {
            clone.add(function.createInstance());
        }
        return clone;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBAggregationFunction getAggregationFunction(final String id) {
        final DBAggregationFunctionFactory function = m_aggregationFunctions.get(id);
        if (function != null) {
            return function.createInstance();
        }
        final String msg = "The function '" + id + "' is not supported by the current database.";
        return new InvalidDBAggregationFunction(id, msg, null);
    }

}
