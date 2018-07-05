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
 *   Jun 13, 2018 (Mor Kalla): created
 */
package org.knime.database.agent.rowfilter.filter.registry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.database.agent.rowfilter.filter.factory.BetweenConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.ConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.EqualConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.GreaterThanConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.GreaterThanOrEqualConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.IsNotNullConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.IsNullConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.LessThanConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.LessThanOrEqualConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.LikeConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.factory.NotEqualConditionFilterFactory;

/**
 * Condition connections for KNIME types in database project.
 *
 * @author Mor Kalla
 */
public class DatabaseConditionFilterRegistry implements ConditionFilterRegistry {

    private final Map<DataType, List<ConditionFilterFactory>> m_conditionsForTypes;

    private final List<ConditionFilterFactory> m_conditions;

    /**
     * Constructs a {@link DatabaseConditionFilterRegistry} object.
     */
    public DatabaseConditionFilterRegistry() {
        m_conditionsForTypes = new HashMap<>();
        m_conditions = new ArrayList<>();

        final EqualConditionFilterFactory equalFilter = new EqualConditionFilterFactory();
        final NotEqualConditionFilterFactory notEqualFilter = new NotEqualConditionFilterFactory();
        final LikeConditionFilterFactory likeFilter = new LikeConditionFilterFactory();
        final BetweenConditionFilterFactory betweenFilter = new BetweenConditionFilterFactory();
        final IsNullConditionFilterFactory isNullFilter = new IsNullConditionFilterFactory();
        final IsNotNullConditionFilterFactory isNotNullFilter = new IsNotNullConditionFilterFactory();
        final GreaterThanConditionFilterFactory greaterFilter = new GreaterThanConditionFilterFactory();
        final GreaterThanOrEqualConditionFilterFactory greaterOrEqualFilter =
            new GreaterThanOrEqualConditionFilterFactory();
        final LessThanConditionFilterFactory lessFilter = new LessThanConditionFilterFactory();
        final LessThanOrEqualConditionFilterFactory lessOrEqualFilter = new LessThanOrEqualConditionFilterFactory();

        m_conditions.add(equalFilter);
        m_conditions.add(notEqualFilter);
        m_conditions.add(likeFilter);
        m_conditions.add(betweenFilter);
        m_conditions.add(isNullFilter);
        m_conditions.add(isNotNullFilter);
        m_conditions.add(greaterFilter);
        m_conditions.add(greaterOrEqualFilter);
        m_conditions.add(lessFilter);
        m_conditions.add(lessOrEqualFilter);

        m_conditionsForTypes.put(DataType.getType(DataCell.class),
            Arrays.asList(new ConditionFilterFactory[]{equalFilter, notEqualFilter, isNullFilter, isNotNullFilter}));

        m_conditionsForTypes.put(DataType.getType(StringCell.class),
            Arrays.asList(new ConditionFilterFactory[]{likeFilter}));
        m_conditionsForTypes.put(DataType.getType(IntCell.class), Arrays.asList(new ConditionFilterFactory[]{
            betweenFilter, greaterFilter, greaterOrEqualFilter, lessFilter, lessOrEqualFilter}));
        m_conditionsForTypes.put(DataType.getType(DoubleCell.class), Arrays.asList(new ConditionFilterFactory[]{
            betweenFilter, greaterFilter, greaterOrEqualFilter, lessFilter, lessOrEqualFilter}));
        m_conditionsForTypes.put(DataType.getType(LongCell.class), Arrays.asList(new ConditionFilterFactory[]{
            betweenFilter, greaterFilter, greaterOrEqualFilter, lessFilter, lessOrEqualFilter}));

    }

    private List<ConditionFilterFactory> getDefaultFilters() {
        return m_conditionsForTypes.get(DataType.getType(DataCell.class));
    }

    @Override
    public List<ConditionFilterFactory> getTypeConditionFilterFactories(final DataType type) {

        final List<ConditionFilterFactory> defaultConditionFilters = getDefaultFilters();
        final List<ConditionFilterFactory> conditionFiltersForType = m_conditionsForTypes.get(type);

        final List<ConditionFilterFactory> filterFactories = new ArrayList<>();
        filterFactories.addAll(defaultConditionFilters);
        if (conditionFiltersForType != null) {
            filterFactories.addAll(conditionFiltersForType);
        }

        return filterFactories;
    }

    @Override
    public ConditionFilterFactory getConditionFilterFactoryByName(final String name) {
        final Optional<ConditionFilterFactory> conditionFilter =
            m_conditions.stream().filter(c -> c.getName().equals(name)).findFirst();
        if (conditionFilter.isPresent()) {
            return conditionFilter.get();
        } else {
            throw new IllegalArgumentException("Condition filter factory not found.");
        }

    }

}
