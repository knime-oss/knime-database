/*
 * ------------------------------------------------------------------------
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.rowfilter.function;

import static java.time.temporal.ChronoField.HOUR_OF_DAY;
import static java.time.temporal.ChronoField.MINUTE_OF_HOUR;
import static java.time.temporal.ChronoField.SECOND_OF_MINUTE;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;

import org.knime.base.data.filter.row.dialog.OperatorFunction;
import org.knime.core.data.DataType;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.database.dialect.DBSQLDialect;

/**
 * Common interface for all database operator's functions.
 *
 * @author Viktor Buria
 */
public interface DBOperatorFunction extends OperatorFunction<DBOperatorParameters, String> {

    /**
     * Local date to SQL date formatter.
     */
    DateTimeFormatter SQL_DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    /**
     * Local time to SQL time formatter.
     */
    DateTimeFormatter SQL_TIME = new DateTimeFormatterBuilder().appendValue(HOUR_OF_DAY, 2).appendLiteral(':')
        .appendValue(MINUTE_OF_HOUR, 2).appendLiteral(':').appendValue(SECOND_OF_MINUTE, 2).toFormatter();

    /**
     * Local date time to SQL date time formatter.
     */
    DateTimeFormatter SQL_DATE_TIME = new DateTimeFormatterBuilder().parseCaseInsensitive().append(SQL_DATE)
        .appendLiteral(' ').append(SQL_TIME).toFormatter();

    /**
     * Converts input value according to the provided data type.
     *
     * @param inputValue the input value
     * @param type the {@link DataType} of value
     * @return the converted value
     * @deprecated use {@link #convertInputValue(String, DataType, DBSQLDialect)} instead
     */
    @Deprecated
    default String convertInputValue(final String inputValue, final DataType type) {
        final String value;
        if (LocalDateCellFactory.TYPE.equals(type)) {
            value = "'" + LocalDate.parse(inputValue).format(SQL_DATE) + "'";

        } else if (LocalDateTimeCellFactory.TYPE.equals(type)) {
            value = "'" + LocalDateTime.parse(inputValue).format(SQL_DATE_TIME) + "'";

        } else if (LocalTimeCellFactory.TYPE.equals(type)) {
            value = "'" + LocalTime.parse(inputValue).format(SQL_TIME) + "'";

        } else if (StringCell.TYPE.equals(type)) {
            value = "'" + inputValue.replaceAll("'", "''") + "'";
        } else {
            value = inputValue;
        }
        return value;
    }

    /**
     * Converts input value according to the provided data type.
     *
     * @param inputValue the input value
     * @param type the {@link DataType} of value
     * @param dialect the {@link DBSQLDialect} to use
     * @return the converted value
     * @since 5.3
     */
    default String convertInputValue(final String inputValue, final DataType type, final DBSQLDialect dialect) {
        final String value;
        if (LocalDateCellFactory.TYPE.equals(type)) {
            value = "'" + LocalDate.parse(inputValue).format(SQL_DATE) + "'";

        } else if (LocalDateTimeCellFactory.TYPE.equals(type)) {
            value = "'" + LocalDateTime.parse(inputValue).format(SQL_DATE_TIME) + "'";

        } else if (LocalTimeCellFactory.TYPE.equals(type)) {
            value = "'" + LocalTime.parse(inputValue).format(SQL_TIME) + "'";

        } else if (StringCell.TYPE.equals(type)) {
            value = dialect.delimitStringValue(inputValue);
        } else {
            value = inputValue;
        }
        return value;
    }
}
