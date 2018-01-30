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
 *   2018. jan. 18. (Mor_Kalla): created
 */
package org.knime.database.node.manipulation.groupby.dialog;

import java.util.Collection;
import java.util.LinkedList;

import javax.swing.table.TableModel;

import org.knime.base.data.aggregation.dialogutil.AbstractAggregationTableModel;
import org.knime.base.data.aggregation.dialogutil.AggregationFunctionRow;
import org.knime.core.data.DataType;
import org.knime.core.node.port.database.aggregation.AggregationFunction;
import org.knime.core.node.port.database.aggregation.AggregationFunctionProvider;

/**
 *
 * @author Mor_Kalla
 * @param <F> the {@link AggregationFunction} implementation that aggregation panel use
 * @param <R> the {@link AggregationFunctionRow} implementation this {@link TableModel} operates with
 */
public abstract class AbstractDBAggregationTableModel<F extends AggregationFunction,
        R extends AggregationFunctionRow<F>>
        extends AbstractAggregationTableModel<F, R>
        implements DBAggregationTableModel<F, R> {

    private static final long serialVersionUID = -2911426793618564643L;

    /**
     * @param colNames
     * @param colClasses
     * @param appendMissingCol
     * @param provider
     */
    public AbstractDBAggregationTableModel(final String[] colNames, final Class<?>[] colClasses,
        final boolean appendMissingCol, final AggregationFunctionProvider<F> provider) {
        super(colNames, colClasses, appendMissingCol, provider);
    }

    /**
     * @param type the type to check for compatibility
     * @return indices of all rows that are compatible with the given type or an empty collection if none is compatible
     */
    @Override
    public Collection<Integer> getCompatibleRowIndices(final DataType type) {
        return getRowIndices(true, type);
    }

    /**
     * @param type the type to check for compatibility
     * @return indices of all rows that are not compatible with the given type or an empty collection if all are
     *         compatible
     */
    @Override
    public Collection<Integer> getNotCompatibleRowIndices(final DataType type) {
        return getRowIndices(false, type);
    }

    /**
     * @param requireCompatibility whether check for compatible or not compatible rows
     * @param type the type to compatible or not compatible with
     * @return the row indexes
     */
    protected Collection<Integer> getRowIndices(final boolean requireCompatibility, final DataType type) {
        final Collection<Integer> result = new LinkedList<>();
        for (int i = 0, length = getRowCount(); i < length; i++) {
            if ((requireCompatibility && isCompatible(i, type)) || (!requireCompatibility && !isCompatible(i, type))) {
                result.add(Integer.valueOf(i));
            }
        }
        return result;
    }

    /**
     * @param row the index of the row to check
     * @param type the type to check for compatibility
     * @return <code>true</code> if the row contains a numerical column
     */
    protected abstract boolean isCompatible(final int row, final DataType type);

}
