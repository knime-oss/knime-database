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

package org.knime.database.dialect.impl.pivot;

import java.util.Iterator;
import java.util.List;

import org.knime.database.dialect.impl.ColumnNamePolicy;
import org.knime.database.dialect.pivot.PivotColumnNameGenerator;
import org.knime.database.function.aggregation.DBAggregationFunction;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class DefaultPivotColumnNameGenerator implements PivotColumnNameGenerator {


    private final ColumnNamePolicy m_pivotColPolicy;

    /**
     * @param pivotColPolicy
     */
    public DefaultPivotColumnNameGenerator(final ColumnNamePolicy pivotColPolicy) {
        m_pivotColPolicy = pivotColPolicy;
    }

    @Override
    public String createColumnName(final String columnName, final DBAggregationFunction function,
        final List<Object> pivotValues) {
        String vals = "";
        Iterator<Object> iterator = pivotValues.iterator();
        while (iterator.hasNext()) {
            vals = vals + iterator.next() + "_";
        }
        vals = vals.substring(0, vals.length() - 1);
        String method = function.getColumnName();
        switch (m_pivotColPolicy) {
            case KEEP_ORIGINAL_NAME:
                return vals + "+" + columnName;
            case AGGREGATION_METHOD_COLUMN_NAME:
                return vals + "+" + method + "(" + columnName + ")";
            case COLUMN_NAME_AGGREGATION_METHOD:
                return vals + "+" + columnName + " (" + method + ")";
            default:
                throw new IllegalStateException("Unhandled column naming policy: " + m_pivotColPolicy);
        }
    }
}
