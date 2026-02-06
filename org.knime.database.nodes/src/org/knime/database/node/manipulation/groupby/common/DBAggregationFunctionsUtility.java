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
 *   12 Jan 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.groupby.common;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.base.data.aggregation.parameters.AggregationFunctionsUtility;
import org.knime.base.data.aggregation.parameters.AggregationSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.DataTableSpecProvider;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.database.aggregation.AggregationFunctionProvider;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.impl.DefaultDBAggregationFunctionSet;
import org.knime.database.node.manipulation.groupby.dialog.DBAggregationFunctionProvider;
import org.knime.database.node.util.PortObjectSpecHelper;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * Utility for DB aggregation functions and their associated parameters classes.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
final class DBAggregationFunctionsUtility extends AggregationFunctionsUtility<DBAggregationFunction> {

    private final AggregationFunctionProvider<DBAggregationFunction> m_functions;

    private final Function<AggregationSpec, Optional<Class<? extends AggregationOperatorParameters>>> m_lookup;

    DBAggregationFunctionsUtility(final AggregationFunctionProvider<DBAggregationFunction> functions,
        final Function<AggregationSpec, Optional<Class<? extends AggregationOperatorParameters>>>
            parametersClassLookup) {
        m_lookup = parametersClassLookup;
        m_functions = functions;
    }

    /**
     * Gets the function utility from the given {@code null}able port object spec.
     *
     * @param spec {@code null}able port object spec
     * @return the function utility, or {@link Optional#empty()} if not available
     */
    static Optional<DBAggregationFunctionsUtility> fromPortObjectSpec(final PortObjectSpec spec) {
        return getDBDataPortObjectSpec(spec, true) //
            .map(dbSpec -> new DBAggregationFunctionsUtility(
                new DBAggregationFunctionProvider(dbSpec.getDBSession().getAggregationFunctions()),
                fun -> lookupFunctionById(
                    new DBAggregationFunctionProvider(dbSpec.getDBSession().getAggregationFunctions())::getFunction,
                    fun.id()).map(f -> f.getParametersClass())));
    }

    static DBAggregationFunctionsUtility empty() {
        return new DBAggregationFunctionsUtility( //
            new DBAggregationFunctionProvider(new DefaultDBAggregationFunctionSet(Map.of())), //
            f -> Optional.empty());
    }

    @Override
    protected DBAggregationFunction getFunction(final String id) {
        return m_functions.getFunction(id);
    }

    @Override
    public Stream<DBAggregationFunction> getCompatibleAggregationFunctions(final DataType type,
        final boolean sorted) {
        return m_functions.getCompatibleFunctions(type, sorted).stream();
    }

    @Override
    protected Stream<DBAggregationFunction> getFunctions(final boolean sorted) {
        return m_functions.getFunctions(sorted).stream();
    }

    @Override
    public Optional<Class<? extends AggregationOperatorParameters>>
        lookupParametersForFunction(final AggregationSpec fun) {
        return m_lookup.apply(fun);
    }

    /**
     * Gets the {@link DataTableSpec} from a {@link PortObjectSpec} if it is a {@link DBDataPortObjectSpec}.
     *
     * @param spec the non-{@code null} port object spec
     * @return the data table spec, or {@link Optional#empty()} if not available
     */
    static Optional<DataTableSpec> getDBPortDataTableSpec(final PortObjectSpec spec) {
        return getDBDataPortObjectSpec(spec, false).map(DataTableSpecProvider::getDataTableSpec);
    }

    /**
     * Gets the {@link DBDataPortObjectSpec} from a {@link PortObjectSpec} if possible.
     *
     * @param spec the {@code null}able port object spec
     * @param requireDBSession whether a valid DB session is required
     * @return the DB data port object spec, or {@link Optional#empty()} if not available or given spec is {@code null}
     */
    private static Optional<DBDataPortObjectSpec> getDBDataPortObjectSpec(final PortObjectSpec spec,
        final boolean requireDBSession) {
        return Optional.ofNullable(spec) //
            .map(nonNullSpec -> {
                try {
                    return PortObjectSpecHelper.asDBDataPortObjectSpec(nonNullSpec, true, requireDBSession);
                } catch (final InvalidSettingsException ex) { // NOSONAR we map to empty
                    return null;
                }
            });
    }

    @Override
    public Optional<DBAggregationFunction> getDefaultFunction(final DataType type) {
        return Optional.ofNullable(m_functions.getDefaultFunction(type));
    }
}
