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

import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.function.aggregation.DBAggregationFunction;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public interface GroupByColumnNameGenerator {

    /**
     * @param manipulator
     * @param tableName
     * @param origName
     * @param function
     * @return column name with aggregation
     */
    public String createGroupByAggregationColumnName(final DBStatementManipulator manipulator, final String tableName,
        final String origName, final DBAggregationFunction function);

    /**
     * @param origName
     * @param function
     * @return the column name
     */
    public String createColumnName(final String origName, final DBAggregationFunction function);

}
