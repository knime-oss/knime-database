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
 *   Sep 06, 2018 (viktor): created
 */
package org.knime.core.node.rowfilter.validation;

import java.util.Optional;

import org.knime.core.data.DataType;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;

/**
 * Library of essential operand validations.
 *
 * @author Viktor Buria
 */
public final class OperandValidations {

    /**
     * Error message if empty value is not allowed.
     */
    private static final String ERROR_COLUMN_EMPTY_VALUE = "Value is empty";

    /**
     * Error message if value can not be converter to the integer type.
     */
    private static final String ERROR_CANNOT_CONVERT_TO_INTEGER = "Problem with types, cannot convert to integer";

    /**
     * Error message if value can not be converter to the long type.
     */
    private static final String ERROR_CANNOT_CONVERT_TO_LONG = "Problem with types, cannot convert to long";

    /**
     * Error message if value can not be converter to the double type.
     */
    private static final String ERROR_CANNOT_CONVERT_TO_DOUBLE = "Problem with types, cannot convert to double";

    /**
     * Checks that value is not {@code null} or empty.
     *
     * @param value the given value
     * @return an error message or {@link Optional}.empty()
     */
    public static Optional<String> notEmptyValue(final String value) {
        return value == null || value.isEmpty() ? Optional.of(ERROR_COLUMN_EMPTY_VALUE) : Optional.empty();
    }

    /**
     * Checks that value could be converted to {@link Integer}.
     *
     * @param type the {@link DataType} of value
     * @param value the given value
     * @return the error error message or an {@link Optional}.empty() when convertion is possible
     */
    public static Optional<String> canParseInteger(final DataType type, final String value) {
        if (IntCell.TYPE.equals(type)) {
            try {
                Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return Optional.of(ERROR_CANNOT_CONVERT_TO_INTEGER);
            }
        }
        return Optional.empty();
    }

    /**
     * Checks that value could be converted to {@link Long}.
     *
     * @param type the {@link DataType} of value
     * @param value the given value
     * @return the error error message or an {@link Optional}.empty() when convertion is possible
     */
    public static Optional<String> canParseLong(final DataType type, final String value) {
        if (LongCell.TYPE.equals(type)) {
            try {
                Long.parseLong(value);
            } catch (NumberFormatException e) {
                return Optional.of(ERROR_CANNOT_CONVERT_TO_LONG);
            }
        }
        return Optional.empty();
    }

    /**
     * Checks that value could be converted to {@link Double}.
     *
     * @param type the {@link DataType} of value
     * @param value the given value
     * @return the error error message or an {@link Optional}.empty() when convertion is possible
     */
    public static Optional<String> canParseDouble(final DataType type, final String value) {
        if (DoubleCell.TYPE.equals(type)) {
            try {
                Double.parseDouble(value);
            } catch (NumberFormatException e) {
                return Optional.of(ERROR_CANNOT_CONVERT_TO_DOUBLE);
            }
        }
        return Optional.empty();
    }

    private OperandValidations() {
        throw new UnsupportedOperationException();
    }

}
