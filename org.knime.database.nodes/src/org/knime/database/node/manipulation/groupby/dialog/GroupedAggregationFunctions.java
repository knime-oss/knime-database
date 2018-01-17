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
 *   2018. jan. 16. (Mor_Kalla): created
 */
package org.knime.database.node.manipulation.groupby.dialog;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.database.aggregation.AggregationFunction;
import org.knime.database.api.aggregation.DBAggregationFunction;
import org.knime.database.api.aggregation.InvalidAggregationFunction;
import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.pattern.DBPatternAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.type.DBDataTypeAggregationFunctionRow;

/**
 *
 * @author Mor_Kalla
 */
public class GroupedAggregationFunctions {

    private final List<DBColumnAggregationFunctionRow> m_aggregationFunction2Use;

    private final Set<String> m_usedColNames;

    private DBColumnAggregationFunctionRow m_invalidColAggr;

    /**
     *
     */
    public GroupedAggregationFunctions() {
        m_aggregationFunction2Use = new LinkedList<>();
        m_usedColNames = new HashSet<>();
    }

    /**
     * @param tableSpec
     * @param settings based on parameters from group by node UI
     * @return the different aggregation functions
     * @throws InvalidSettingsException
     */
    public List<DBColumnAggregationFunctionRow> getGroupedAggregationFunctions(final DataTableSpec tableSpec,
        final GroupByUIAggregationFunctionParameters settings) throws InvalidSettingsException {

        m_aggregationFunction2Use.clear();
        m_usedColNames.clear();

        m_usedColNames.addAll(settings.getIncludedGroupByCols());

        addAggregationColumns(tableSpec, settings.getColumnFunctions());
        addPatternAggregationColumns(tableSpec, settings.getPatternFunctions());
        addTypeAggregationColumns(tableSpec, settings.getTypeFunctions());

        if (!isColumnSelected(settings.getIncludedGroupByCols(), settings.isAddCountStar())) {
            throwInvalidException("Please select at least one group or aggregation function or the COUNT(*) option.");
        }

        return m_aggregationFunction2Use;
    }

    private void addAggregationColumns(final DataTableSpec tableSpec,
        final List<DBColumnAggregationFunctionRow> columnFunctions) throws InvalidSettingsException {
        m_invalidColAggr = null;
        for (DBColumnAggregationFunctionRow row : columnFunctions) {
            final DataColumnSpec columnSpec = row.getColumnSpec();
            final DataColumnSpec inputSpec = tableSpec.getColumnSpec(columnSpec.getName());
            final AggregationFunction function = row.getFunction();

            if (!isCompitable(columnSpec, inputSpec)) {
                m_invalidColAggr = row;
                continue;
            }

            throwExceptionIfInvalid(function);
            configureAdditionalOptionsIfAny(tableSpec, row, function);

            m_usedColNames.add(row.getColumnSpec().getName());
            m_aggregationFunction2Use.add(row);
        }
    }

    /**
     * @return if minimum one aggregation column is ignored
     */
    public boolean isAggregationColumnIgnored() {
        return m_invalidColAggr != null;
    }

    private void throwExceptionIfInvalid(final AggregationFunction function) throws InvalidSettingsException {
        if (function instanceof InvalidAggregationFunction) {
            throwInvalidException(((InvalidAggregationFunction)function).getErrorMessage());
        }
    }

    private boolean isCompitable(final DataColumnSpec columnSpec, final DataColumnSpec inputSpec) {
        return inputSpec != null && inputSpec.getType().equals(columnSpec.getType());
    }

    private void configureAdditionalOptionsIfAny(final DataTableSpec tableSpec,
        final DBColumnAggregationFunctionRow row, final AggregationFunction function) throws InvalidSettingsException {
        if (function.hasOptionalSettings()) {
            try {
                function.configure(tableSpec);
            } catch (InvalidSettingsException e) {
                final String message = String.format("Exception in aggregation function %s of column %s: %s ",
                    function.getLabel(), row.getColumnSpec().getName(), e.getMessage());

                throwInvalidException(message);
            }
        }
    }

    private void addPatternAggregationColumns(final DataTableSpec tableSpec,
        final List<DBPatternAggregationFunctionRow> patternFunctions) throws InvalidSettingsException {

        if (tableSpec.getNumColumns() > m_usedColNames.size() && !patternFunctions.isEmpty()) {
            for (final DataColumnSpec spec : tableSpec) {
                if (!m_usedColNames.contains(spec.getName())) {
                    for (final DBPatternAggregationFunctionRow patternFunction : patternFunctions) {
                        final Pattern pattern = patternFunction.getRegexPattern();
                        final DBAggregationFunction function = patternFunction.getFunction();
                        if (isPatternCompatible(spec, pattern, function)) {

                            final DBColumnAggregationFunctionRow row =
                                new DBColumnAggregationFunctionRow(spec, patternFunction.getFunction());
                            m_aggregationFunction2Use.add(row);
                            m_usedColNames.add(spec.getName());
                        }
                    }
                }
            }
        }
    }

    private boolean isPatternCompatible(final DataColumnSpec spec, final Pattern pattern,
        final DBAggregationFunction function) {
        return pattern != null && pattern.matcher(spec.getName()).matches() && function.isCompatible(spec.getType());
    }

    private void addTypeAggregationColumns(final DataTableSpec tableSpec,
        final List<DBDataTypeAggregationFunctionRow> typeFunctions) throws InvalidSettingsException {

        if (tableSpec.getNumColumns() > m_usedColNames.size() && !typeFunctions.isEmpty()) {
            for (final DataColumnSpec spec : tableSpec) {
                if (!m_usedColNames.contains(spec.getName())) {
                    final DataType dataType = spec.getType();

                    typeFunctions.stream().filter(tr -> tr.isCompatibleType(dataType))
                        .map(tr -> new DBColumnAggregationFunctionRow(spec, tr.getFunction())).forEach(r -> {
                            m_aggregationFunction2Use.add(r);
                            m_usedColNames.add(spec.getName());
                        });
                }
            }
        }
    }

    private void throwInvalidException(final String message) throws InvalidSettingsException {
        throw new InvalidSettingsException(message);
    }

    private boolean isColumnSelected(final List<String> includedGroupByColumns, final boolean addCountStar) {
        return !includedGroupByColumns.isEmpty() || !m_aggregationFunction2Use.isEmpty() || addCountStar;
    }

}
