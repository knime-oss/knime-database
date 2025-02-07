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
 */

package org.knime.database.node.manipulation.groupby.dialog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.database.aggregation.AggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.InvalidAggregationFunction;
import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.pattern.DBPatternAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.type.DBDataTypeAggregationFunctionRow;

/**
 * This class gets aggregation functions for group by node based on {@link GroupByUIAggregationFunctionParameters}.
 *
 * @author Mor Kalla
 */
public class GroupedAggregationFunctions {

    /**
     *  Gets the {@link GroupedAggregationFunctionsResult} based on {@link GroupByUIAggregationFunctionParameters}.
     *
     * @param tableSpec {@link DataTableSpec}
     * @param settings based on parameters from group by node UI
     * @return the different aggregation functions
     * @throws InvalidSettingsException e.g. if no aggregation column is selected
     */
    public GroupedAggregationFunctionsResult getGroupedAggregationFunctions(final DataTableSpec tableSpec,
        final GroupByUIAggregationFunctionParameters settings) throws InvalidSettingsException {

        final Set<String> usedColNames = new HashSet<>();
        usedColNames.addAll(settings.getGroupByCols());

        final GroupedAggregationFunctionsResult result = new GroupedAggregationFunctionsResult();
        addAggregationColumns(result, usedColNames, tableSpec, settings.getColumnFunctions());
        addPatternAggregationColumns(result, usedColNames, tableSpec, settings.getPatternFunctions());
        addTypeAggregationColumns(result, usedColNames, tableSpec, settings.getTypeFunctions(),
            settings.useStrictTypeMatch());

        if (!isColumnSelected(settings.getGroupByCols(), result.getAggregationFunction2Use(),
            settings.isAddCountStar())) {
            throw new InvalidSettingsException(
                "Please select at least one group or aggregation function or the COUNT(*) option.");
        }

        return result;
    }

    private void addAggregationColumns(final GroupedAggregationFunctionsResult result, final Set<String> usedColNames,
        final DataTableSpec tableSpec, final List<DBColumnAggregationFunctionRow> columnFunctions)
        throws InvalidSettingsException {
        for (DBColumnAggregationFunctionRow row : columnFunctions) {
            final DataColumnSpec columnSpec = row.getColumnSpec();
            final DataColumnSpec inputSpec = tableSpec.getColumnSpec(columnSpec.getName());
            final AggregationFunction function = row.getFunction();

            if (!isCompitable(columnSpec, inputSpec)) {
                result.addInvalidColAggrs(row);
                continue;
            }

            validateAggregationFunction(function);
            configureAdditionalOptions(tableSpec, row, function);

            usedColNames.add(row.getColumnSpec().getName());
            result.addAggregationFunction2Use(row);
        }
    }

    private void validateAggregationFunction(final AggregationFunction function) throws InvalidSettingsException {
        if (function instanceof InvalidAggregationFunction) {
            throw new InvalidSettingsException(((InvalidAggregationFunction)function).getErrorMessage());
        }
    }

    private boolean isCompitable(final DataColumnSpec columnSpec, final DataColumnSpec inputSpec) {
        return inputSpec != null && inputSpec.getType().equals(columnSpec.getType());
    }

    private void configureAdditionalOptions(final DataTableSpec tableSpec, final DBColumnAggregationFunctionRow row,
        final AggregationFunction function) throws InvalidSettingsException {
        if (function.hasOptionalSettings()) {
            try {
                function.configure(tableSpec);
            } catch (InvalidSettingsException e) {
                final String message = String.format("Exception in aggregation function %s of column %s: %s ",
                    function.getLabel(), row.getColumnSpec().getName(), e.getMessage());

                throw new InvalidSettingsException(message);
            }
        }
    }

    private void addPatternAggregationColumns(final GroupedAggregationFunctionsResult result,
        final Set<String> usedColNames, final DataTableSpec tableSpec,
        final List<DBPatternAggregationFunctionRow> patternFunctions) {

        if (tableSpec.getNumColumns() <= usedColNames.size() || patternFunctions.isEmpty()) {
            return;
        }

        for (final DataColumnSpec spec : tableSpec) {
            if (!usedColNames.contains(spec.getName())) {

                for (final DBPatternAggregationFunctionRow patternFunction : patternFunctions) {
                    final Pattern pattern = patternFunction.getRegexPattern();
                    final DBAggregationFunction function = patternFunction.getFunction();
                    if (isPatternCompatible(spec, pattern, function)) {

                        final DBColumnAggregationFunctionRow row =
                            new DBColumnAggregationFunctionRow(spec, patternFunction.getFunction());
                        result.addAggregationFunction2Use(row);
                        usedColNames.add(spec.getName());
                    }
                }

            }
        }
    }

    private boolean isPatternCompatible(final DataColumnSpec spec, final Pattern pattern,
        final DBAggregationFunction function) {
        return pattern != null && pattern.matcher(spec.getName()).matches() && function.isCompatible(spec.getType());
    }

    private void addTypeAggregationColumns(final GroupedAggregationFunctionsResult result,
        final Set<String> usedColNames, final DataTableSpec tableSpec,
        final List<DBDataTypeAggregationFunctionRow> typeFunctions, final boolean strictTypeMatch) {

        if (tableSpec.getNumColumns() <= usedColNames.size() || typeFunctions.isEmpty()) {
            return;
        }

        for (final DataColumnSpec spec : tableSpec) {
            if (!usedColNames.contains(spec.getName())) {
                final DataType dataType = spec.getType();

                typeFunctions.stream().filter(tr -> tr.isCompatibleType(dataType, strictTypeMatch))
                    .map(tr -> new DBColumnAggregationFunctionRow(spec, tr.getFunction())).forEach(r -> {
                        result.addAggregationFunction2Use(r);
                        usedColNames.add(spec.getName());
                    });
            }
        }

    }

    private boolean isColumnSelected(final List<String> includedGroupByColumns,
        final List<DBColumnAggregationFunctionRow> aggregationFunction2Use, final boolean addCountStar) {
        return !includedGroupByColumns.isEmpty() || !aggregationFunction2Use.isEmpty() || addCountStar;
    }

    /**
     * Container class for result.
     *
     * @author Mor Kalla
     */
    public static class GroupedAggregationFunctionsResult {

        private final List<DBColumnAggregationFunctionRow> m_aggregationFunction2Use;

        private final List<DBColumnAggregationFunctionRow> m_invalidColAggrs;

        GroupedAggregationFunctionsResult() {
            m_aggregationFunction2Use = new ArrayList<>();
            m_invalidColAggrs = new ArrayList<>();
        }

        /**
         * @return the aggregationFunction2Use
         */
        public List<DBColumnAggregationFunctionRow> getAggregationFunction2Use() {
            return m_aggregationFunction2Use;
        }

        /**
         * @param aggregationFunction {@link DBColumnAggregationFunctionRow}
         */
        public void addAggregationFunction2Use(final DBColumnAggregationFunctionRow aggregationFunction) {
            m_aggregationFunction2Use.add(aggregationFunction);
        }

        /**
         * @return the invalidColAggrs
         */
        public List<DBColumnAggregationFunctionRow> getInvalidColAggrs() {
            return m_invalidColAggrs;
        }

        /**
         * @param invalidRow to add
         */
        public void addInvalidColAggrs(final DBColumnAggregationFunctionRow invalidRow) {
            m_invalidColAggrs.add(invalidRow);
        }

    }

}
