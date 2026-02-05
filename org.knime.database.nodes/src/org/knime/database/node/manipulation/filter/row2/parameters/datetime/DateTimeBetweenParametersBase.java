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
 *   18 Mar 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2.parameters.datetime;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.def.StringCell;
import org.knime.database.node.manipulation.filter.row2.parameters.BetweenParameters;

/**
 * Abstract base class for date/time {@code BETWEEN} filter parameters.
 *
 * Provides {@link BetweenParameters#getSpecificType()}, {@link #stash()}, and {@link #applyStash} for the
 * {@code BETWEEN} operator.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("javadoc")
abstract class DateTimeBetweenParametersBase extends DateTimeParametersBase implements BetweenParameters {

    /**
     * Applies the lower bound from a cell of type {@link #cellType()}.
     *
     * @param cell lower bound cell
     */
    abstract void applyLowerBound(DataCell cell);

    /**
     * Applies the upper bound from a cell of type {@link #cellType()}.
     *
     * @param cell upper bound cell
     */
    abstract void applyUpperBound(DataCell cell);

    @Override
    public DataType getSpecificType() {
        return cellType();
    }

    @Override
    public DataValue[] stash() {
        return new DataValue[]{new StringCell(cellToStashString(getLowerBound())),
            new StringCell(cellToStashString(getUpperBound()))};
    }

    @Override
    public void applyStash(final DataValue[] stashedValues) {
        if (stashedValues.length < 2) {
            return;
        }
        if (stashedValues[0] instanceof StringValue sv1 && stashedValues[1] instanceof StringValue sv2) {
            final var lo = cellFromStashString(sv1.getStringValue(), cellType());
            final var hi = cellFromStashString(sv2.getStringValue(), cellType());
            if (lo != null && hi != null) {
                applyLowerBound(lo);
                applyUpperBound(hi);
            }
        }
    }
}
