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
import org.knime.core.data.DataValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.node.manipulation.filter.row2.parameters.DBFilterValueParameters;

/**
 * Abstract base class for single-value date/time filter parameters.
 *
 * Provides {@link #toStringValues()}, {@link #stash()}, and {@link #applyStash} for single-value comparison operators
 * (=, !=, &lt;, &lt;=, &gt;, &gt;=).
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("javadoc")
abstract class DateTimeValueParametersBase extends DateTimeParametersBase implements DBFilterValueParameters {

    /**
     * Gets the current parameter value as a cell.
     *
     * @return the current value
     */
    abstract DataCell toCell();

    /**
     * Sets the parameter value from a cell of type {@link #cellType()}.
     *
     * @param cell the cell to set as parameter value
     */
    abstract void setParameter(DataCell cell);

    @Override
    public String[] toStringValues() throws InvalidSettingsException {
        return DBFilterValueParameters.cellsToStrings(cellType(), toCell());
    }

    @Override
    public DataValue[] stash() {
        return new DataValue[]{new StringCell(cellToStashString(toCell()))};
    }

    @Override
    public void applyStash(final DataValue[] stashedValues) {
        if (stashedValues.length > 0 && stashedValues[0] instanceof StringValue sv) {
            final var cell = cellFromStashString(sv.getStringValue(), cellType());
            if (cell != null) {
                setParameter(cell);
            }
        }
    }
}
