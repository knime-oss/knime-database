/*
 * ------------------------------------------------------------------------
 *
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
 * ---------------------------------------------------------------------
 *
 * History
 *   26 Feb 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2.parameters.datetime;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdate.LocalDateValue;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeValue;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeValue;
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;

/**
 * Abstract base class for date/time filter value parameters providing the cell type and stash string utilities.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @see DateTimeValueParametersBase
 * @see DateTimeBetweenParametersBase
 */
@SuppressWarnings("javadoc")
abstract class DateTimeParametersBase {

    /**
     * Gets the cell type this parameter uses.
     *
     * @return the cell type this parameter uses
     */
    abstract DataType cellType();

    /**
     * Converts a date/time cell to a stash string using the same formatters as SQL generation.
     *
     * @param cell the cell to convert
     * @return the stash string
     */
    static String cellToStashString(final DataCell cell) {
        if (cell instanceof LocalDateValue ldv) {
            return ldv.getLocalDate().format(DBOperatorFunction.SQL_DATE);
        } else if (cell instanceof LocalDateTimeValue ldtv) {
            return ldtv.getLocalDateTime().format(DBOperatorFunction.SQL_DATE_TIME);
        } else if (cell instanceof LocalTimeValue ltv) {
            return ltv.getLocalTime().format(DBOperatorFunction.SQL_TIME);
        }
        return cell.toString();
    }

    /**
     * Parses a stash string back to a cell of the given target type using the same formatters as SQL generation.
     * Returns {@code null} if the string cannot be parsed or the target type is not a date/time type.
     *
     * @param value the stash string to parse
     * @param targetType the desired target cell type
     * @return the cell, or {@code null} on failure
     */
    static DataCell cellFromStashString(final String value, final DataType targetType) {
        try {
            if (LocalDateCellFactory.TYPE.equals(targetType)) {
                return LocalDateCellFactory.create(java.time.LocalDate.parse(value, DBOperatorFunction.SQL_DATE));
            } else if (LocalDateTimeCellFactory.TYPE.equals(targetType)) {
                return LocalDateTimeCellFactory
                    .create(java.time.LocalDateTime.parse(value, DBOperatorFunction.SQL_DATE_TIME));
            } else if (LocalTimeCellFactory.TYPE.equals(targetType)) {
                return LocalTimeCellFactory.create(java.time.LocalTime.parse(value, DBOperatorFunction.SQL_TIME));
            }
        } catch (final Exception e) { // NOSONAR: best-effort
        }
        return null;
    }
}
