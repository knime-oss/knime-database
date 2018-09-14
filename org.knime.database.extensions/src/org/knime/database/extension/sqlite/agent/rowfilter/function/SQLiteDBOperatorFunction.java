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

package org.knime.database.extension.sqlite.agent.rowfilter.function;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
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
 * Operator function interface for the SQLite database.
 * 
 * @author Viktor Buria
 */
public interface SQLiteDBOperatorFunction extends DBOperatorFunction {

    @Override
    default String convertInputValue(final String inputValue, DataType type) {
        final String value;
        if (LocalDateCellFactory.TYPE.equals(type)) {
            value = String.valueOf(Date.valueOf(LocalDate.parse(inputValue)).getTime());

        } else if (LocalDateTimeCellFactory.TYPE.equals(type)) {
            value = String.valueOf(Timestamp.valueOf(LocalDateTime.parse(inputValue)).getTime());

        } else if (LocalTimeCellFactory.TYPE.equals(type)) {
            value = String.valueOf(Time.valueOf(LocalTime.parse(inputValue)).getTime());

        } else if (StringCell.TYPE.equals(type)) {
            value = "'" + inputValue + "'";
        } else {
            value = inputValue;
        }
        return value;
    }

}
