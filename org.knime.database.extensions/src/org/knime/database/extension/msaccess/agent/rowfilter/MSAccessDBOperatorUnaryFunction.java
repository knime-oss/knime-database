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

package org.knime.database.extension.msaccess.agent.rowfilter;

import java.util.Objects;

import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.database.agent.rowfilter.function.DBOperatorParameters;
import org.knime.database.agent.rowfilter.function.DBOperatorUnaryFunction;

/**
 * <em>EQUAL, GREATER and LESS</em> functions for the Microsoft Access database operators.
 *
 * @author Viktor Buria
 */
public class MSAccessDBOperatorUnaryFunction extends DBOperatorUnaryFunction implements MSAccessDBOperatorFunction {

    @Override
    public String apply(final DBOperatorParameters parameters) {
        Objects.requireNonNull(parameters, "parameters");

        final ColumnSpec columnSpec = parameters.getColumnSpec();

        final String columnName = parameters.getDialect().delimit(columnSpec.getName());

        final String value = convertInputValue(parameters.getValues()[0], columnSpec.getType());

        return columnName + getOperatorAsSql(parameters.getOperator()) + value;
    }

}
