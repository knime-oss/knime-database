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

package org.knime.database.api.aggregation;

import java.util.Collection;

import org.knime.database.aggregation.DBAggregationFunction;
import org.knime.database.aggregation.InvalidDBAggregationFunction;



/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public interface DBAggregationFunctionRegistry {


    /**
     * Returns a list if all aggregation functions that the current database supports.
     *
     * @return {@link Collection} of all supported {@link DBAggregationFunction}s
     * @since 2.11
     */
    public Collection<DBAggregationFunction> getAggregationFunctions();

    /**
     * Returns the aggregation function with the given id, if the current database supports it.
     * Otherwise a {@link InvalidDBAggregationFunction} is returned.
     *
     * @param id the id as returned by {@link DBAggregationFunction#getId()}
     * @return the {@link DBAggregationFunction} for the given name or an instance of the
     * {@link InvalidDBAggregationFunction} that has the given id
     * @since 2.11
     */
    public DBAggregationFunction getAggregationFunction(final String id);

}
