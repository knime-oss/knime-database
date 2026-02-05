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
 *   23 Feb 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2.parameters;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.node.parameters.Widget;

/**
 * Filter value parameters for the SQL {@code BETWEEN} operator.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.12
 */
public interface BetweenParameters extends DBFilterValueParameters {

    /**
     * Lower bound of the between range.
     *
     * @return the lower bound
     */
    DataCell getLowerBound();

    /**
     * Upper bound of the between range.
     *
     * @return the upper bound
     */
    DataCell getUpperBound();

    /**
     * Specific data type of the two filter values.
     *
     * @return the specific data type
     */
    DataType getSpecificType();

    @Override
    default String[] toStringValues() throws InvalidSettingsException {
        return DBFilterValueParameters.cellsToStrings(getSpecificType(), getLowerBound(), getUpperBound());
    }

    @Override
    default DataValue[] stash() {
        return new DataValue[]{
            new StringCell(getLowerBound().toString()),
            new StringCell(getUpperBound().toString())};
    }

    /**
     * Throws if lower bound is strictly greater than upper bound.
     *
     * @param lowerBound the lower bound
     * @param upperBound the upper bound
     * @param <T> comparable type
     * @throws InvalidSettingsException if lower bound &gt; upper bound
     */
    static <T extends Comparable<T>> void checkBounds(final T lowerBound, final T upperBound)
        throws InvalidSettingsException {
        if (lowerBound.compareTo(upperBound) > 0) {
            throw new InvalidSettingsException(
                "Lower bound must not be greater than upper bound, but \"%s\" > \"%s\"."
                    .formatted(lowerBound, upperBound));
        }
    }

    /**
     * Integer parameters for {@code BETWEEN}.
     */
    final class IntParameters implements BetweenParameters {

        @Widget(title = "Lower bound", description = "The lower bound of the range (inclusive).")
        int m_lowerBound;

        @Widget(title = "Upper bound", description = "The upper bound of the range (inclusive).")
        int m_upperBound;

        @Override
        public DataCell getLowerBound() {
            return new IntCell(m_lowerBound);
        }

        @Override
        public DataCell getUpperBound() {
            return new IntCell(m_upperBound);
        }

        @Override
        public DataType getSpecificType() {
            return IntCell.TYPE;
        }

        @Override
        public void validate() throws InvalidSettingsException {
            checkBounds(m_lowerBound, m_upperBound);
        }

        @Override
        public void applyStash(final DataValue[] stashedValues) {
            if (stashedValues.length < 2) {
                return;
            }
            if (stashedValues[0] instanceof StringValue sv1 && stashedValues[1] instanceof StringValue sv2) {
                try {
                    m_lowerBound = Integer.parseInt(sv1.getStringValue());
                    m_upperBound = Integer.parseInt(sv2.getStringValue());
                } catch (final NumberFormatException e) { // NOSONAR: best-effort, keep default
                }
            }
        }

    }

    /**
     * Long parameters for {@code BETWEEN}.
     *
     * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
     */
    final class LongParameters implements BetweenParameters {

        @Widget(title = "Lower bound", description = "The lower bound of the range (inclusive).")
        long m_lowerBound;

        @Widget(title = "Upper bound", description = "The upper bound of the range (inclusive).")
        long m_upperBound;

        @Override
        public DataCell getLowerBound() {
            return new LongCell(m_lowerBound);
        }

        @Override
        public DataCell getUpperBound() {
            return new LongCell(m_upperBound);
        }

        @Override
        public DataType getSpecificType() {
            return LongCell.TYPE;
        }

        @Override
        public void validate() throws InvalidSettingsException {
            checkBounds(m_lowerBound, m_upperBound);
        }

        @Override
        public void applyStash(final DataValue[] stashedValues) {
            if (stashedValues.length < 2) {
                return;
            }
            if (stashedValues[0] instanceof StringValue sv1 && stashedValues[1] instanceof StringValue sv2) {
                try {
                    m_lowerBound = Long.parseLong(sv1.getStringValue());
                    m_upperBound = Long.parseLong(sv2.getStringValue());
                } catch (final NumberFormatException e) { // NOSONAR: best-effort, keep default
                }
            }
        }
    }

    /**
     * Double parameters for {@code BETWEEN}.
     *
     * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
     */
    final class DoubleParameters implements BetweenParameters {

        @Widget(title = "Lower bound", description = "The lower bound of the range (inclusive).")
        double m_lowerBound;

        @Widget(title = "Upper bound", description = "The upper bound of the range (inclusive).")
        double m_upperBound;

        @Override
        public DataCell getLowerBound() {
            return new DoubleCell(m_lowerBound);
        }

        @Override
        public DataCell getUpperBound() {
            return new DoubleCell(m_upperBound);
        }

        @Override
        public DataType getSpecificType() {
            return DoubleCell.TYPE;
        }

        @Override
        public void validate() throws InvalidSettingsException {
            checkBounds(m_lowerBound, m_upperBound);
        }

        @Override
        public void applyStash(final DataValue[] stashedValues) {
            if (stashedValues.length < 2) {
                return;
            }
            if (stashedValues[0] instanceof StringValue sv1 && stashedValues[1] instanceof StringValue sv2) {
                try {
                    m_lowerBound = Double.parseDouble(sv1.getStringValue());
                    m_upperBound = Double.parseDouble(sv2.getStringValue());
                } catch (final NumberFormatException e) { // NOSONAR: best-effort, keep default
                }
            }
        }

    }

    /**
     * String parameters for {@code BETWEEN}.
     *
     * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
     */
    final class StringParameters implements BetweenParameters {

        @Widget(title = "Lower bound", description = "The lower bound of the range (inclusive).")
        String m_lowerBound = "";

        @Widget(title = "Upper bound", description = "The upper bound of the range (inclusive).")
        String m_upperBound = "";

        @Override
        public DataCell getLowerBound() {
            return new StringCell(m_lowerBound);
        }

        @Override
        public DataCell getUpperBound() {
            return new StringCell(m_upperBound);
        }

        @Override
        public DataType getSpecificType() {
            return StringCell.TYPE;
        }

        @Override
        public DataValue[] stash() {
            return new DataValue[]{new StringCell(m_lowerBound), new StringCell(m_upperBound)};
        }

        // No bounds validation: string ordering is DB collation-dependent, so any pair of bounds may be valid.

        @Override
        public void applyStash(final DataValue[] stashedValues) {
            if (stashedValues.length < 2) {
                return;
            }
            final var val1 = stashedValues[0];
            final var val2 = stashedValues[1];
            if (val1 != null && val2 != null //
                && val1 instanceof StringValue strv1 //
                && val2 instanceof StringValue strv2) {
                m_lowerBound = strv1.getStringValue();
                m_upperBound = strv2.getStringValue();
            }
        }

    }

}
