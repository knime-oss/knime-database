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

package org.knime.database.api.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.database.DatabaseUtility;
import org.knime.database.aggregation.DBAggregationFunction;
import org.knime.database.aggregation.DBAggregationFunctionFactory;
import org.knime.database.aggregation.InvalidDBAggregationFunction;
import org.knime.database.aggregation.function.AvgDBAggregationFunction;
import org.knime.database.aggregation.function.CountDBAggregationFunction;
import org.knime.database.aggregation.function.FirstDBAggregationFunction;
import org.knime.database.aggregation.function.LastDBAggregationFunction;
import org.knime.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.database.aggregation.function.MinDBAggregationFunction;
import org.knime.database.aggregation.function.SumDBAggregationFunction;
import org.knime.database.aggregation.function.custom.CustomDBAggregationFunction;
import org.knime.database.api.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.api.statement.DBStatementManipulator;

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

        final DBAggregationFunctionFactory[] f;
        if (aggregationFunctions != null) {
            f = aggregationFunctions;
        } else {
            f = DEFAULT_AGGREGATION_FUNCTIONS;
        }
        m_aggregationFunctions = new HashMap<>(f.length);
        for (DBAggregationFunctionFactory function : f) {
            final DBAggregationFunctionFactory duplicateFunction =
                m_aggregationFunctions.put(function.getId(), function);
            if (duplicateFunction != null) {
                NodeLogger.getLogger(DatabaseUtility.class)
                    .error("Duplicate aggregation function found for id: " + function.getId() + " class 1: "
                        + function.getClass().getName() + " class 2: " + duplicateFunction.getClass().getName());
            }
        }
        //add the custom function if it does not exists since it is of use to all databases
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
        //TODO
        final String dbIdentifier = "default";//getDatabaseIdentifier();
        String msg = "The function '" + id + "' is not supported by ";
        if (dbIdentifier != null) {
            msg += dbIdentifier + ".";
        } else {
            msg += "the current database.";
        }
        return new InvalidDBAggregationFunction(id, msg, dbIdentifier);
    }

}
