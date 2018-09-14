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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.knime.core.data.DataType;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;

/**
 * Operator function interface for the Microsoft Access database.
 * 
 * @author Viktor Buria
 */
public interface MSAccessDBOperatorFunction extends DBOperatorFunction {

    @Override
    default String convertInputValue(final String inputValue, final DataType type) {
        final String value;
        if (LocalDateCellFactory.TYPE.equals(type)) {
            value = "#" + LocalDate.parse(inputValue).format(SQL_DATE) + "#";

        } else if (LocalDateTimeCellFactory.TYPE.equals(type)) {
            value = "#" + LocalDateTime.parse(inputValue).format(SQL_DATE_TIME) + "#";

        } else if (LocalTimeCellFactory.TYPE.equals(type)) {
            value = "#" + LocalTime.parse(inputValue).format(SQL_TIME) + "#";

        } else if (StringCell.TYPE.equals(type)) {
            value = "'" + inputValue + "'";
        } else {
            value = inputValue;
        }
        return value;
    }

}
