/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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
 *
 * History
 *   Created on 01.08.2014 by koetter
 */
package org.knime.bigdata.vertica.aggregation;

import org.knime.core.data.DoubleValue;
import org.knime.core.data.def.LongCell;
import org.knime.core.node.port.database.aggregation.SimpleDBAggregationFunction;

/**
 *
 * @author Tobias Koetter, KNIME.com, Zurich, Switzerland
 */
public final class SumFloatDBAggregationFunction extends SimpleDBAggregationFunction {

    private static volatile SumFloatDBAggregationFunction instance;

    private SumFloatDBAggregationFunction() {
        super("SUM_FLOAT", "Computes the sum of an expression over a group of rows. "
                + "It returns a DOUBLE PRECISION value for the expression, regardless of the expression type.",
                LongCell.TYPE, DoubleValue.class);
    }

    /**
     * Returns the only instance of this class.
     * @return the only instance
     */
    public static SumFloatDBAggregationFunction getInstance() {
        if (instance == null) {
            synchronized (SumFloatDBAggregationFunction.class) {
                if (instance == null) {
                    instance = new SumFloatDBAggregationFunction();
                }
            }
        }
        return instance;
    }
}
