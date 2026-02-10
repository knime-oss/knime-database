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
 *   Mar 31, 2025 (Marc Bux, KNIME GmbH, Berlin, Germany): created
 */
package org.knime.database.function.aggregation.parameters;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataValue;
import org.knime.database.util.DataTableSpecExtractorService;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.widget.choices.ColumnChoicesProvider;
import org.knime.node.parameters.widget.choices.util.InputTableIndexHolder;

/**
 * Offers as options available columns from the input port at a given index. By default,
 * the first input table is used.
 *
 * In contrast to {@link org.knime.node.parameters.widget.choices.util.AllColumnsProvider}, this provider works on
 * any input port that can provide a data table spec -- if one is available.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.11
 */
public class InputColumnsProvider implements ColumnChoicesProvider, InputTableIndexHolder {

    @Override
    public List<DataColumnSpec> columnChoices(final NodeParametersInput context) {
        return columns(context, getInputTableIndex()).toList();
    }

    private static Stream<DataColumnSpec> columns(final NodeParametersInput context, final int idx) {
        return context.getInPortSpec(idx) //
            .map(spec ->
                DataTableSpecExtractorService.getInstance() //
                        .getDataTableSpec(spec) //
                        .map(dts -> dts.stream()) //
                        .orElse(Stream.empty())
            ).orElse(Stream.empty());
    }

    /**
     * All options of this provider <b>except</b> those matching the given predicate.
     *
     * @param exclusionPredicate predicate to exclude columns
     * @return valid options
     *
     * @since 5.11
     */
    public InputColumnsProvider except(final Predicate<? super DataColumnSpec> exclusionPredicate) {
        final var outer = this;
        return new InputColumnsProvider() {

            @Override
            public int getInputTableIndex() {
                return outer.getInputTableIndex();
            }

            @Override
            public void init(final StateProviderInitializer initializer) {
                outer.init(initializer);
            }

            @Override
            public List<DataColumnSpec> columnChoices(final NodeParametersInput context) {
                return outer.columnChoices(context).stream()
                    .filter(exclusionPredicate.negate())
                    .toList();
            }
        };
    }

    /**
     * All options from the input table at the given index.
     *
     * @param index the input table index
     * @return valid choices
     */
    public static InputColumnsProvider allAt(final int index) {
        return new InputColumnsProvider() {
            @Override
            public int getInputTableIndex() {
                return index;
            }
        };
    }

    /**
     * All options from {@link InputColumnsProvider} that are compatible with the given value class from the given
     * index.
     *
     * @param valueClass the value class to filter for
     * @param index the input table index
     * @return valid options
     */
    public static InputColumnsProvider compatibleWith(final Class<? extends DataValue> valueClass, final int index) {
        return new InputColumnsProvider() {

            @Override
            public int getInputTableIndex() {
                return index;
            }

            @Override
            public List<DataColumnSpec> columnChoices(final NodeParametersInput context) {
                return columns(context, getInputTableIndex())
                    .filter(colSpec -> colSpec.getType().isCompatible(valueClass))
                    .toList();
            }
        };
    }
}
