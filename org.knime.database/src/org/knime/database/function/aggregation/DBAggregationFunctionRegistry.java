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

package org.knime.database.function.aggregation;

import org.knime.database.DBType;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public interface DBAggregationFunctionRegistry {

    /**
     * Returns a list if all aggregation functions that the current database supports.
     *
     * @param dbType the database type to get compatible aggregation functions for.
     * @return the {@link DBAggregationFunctionSet} of all supported {@link DBAggregationFunction}s
     * @since 2.11
     */
    public DBAggregationFunctionSet getAggregationFunctions(final DBType dbType);

}
