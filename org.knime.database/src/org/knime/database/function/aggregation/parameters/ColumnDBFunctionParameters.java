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
 *   13 Jan 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.function.aggregation.parameters;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.Modifier;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetReference;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.ColumnChoicesProvider;
import org.knime.node.parameters.widget.choices.TypedStringChoice;

/**
 * Parameters class for aggregation functions that have a single column name as parameter. If you need more parameters,
 * derive from this class and override your {@link DBAggregationFunction#getParametersClass()} to return your overriding
 * class.
 *
 * The column name parameter can be modified via the {@link ColumnNameRef}, e.g. to set a custom default and choices
 * provider.
 *
 * By default, all available columns from the first input port are provided as choices and the last choice is selected
 * as default. If you don't want any choices, pass a "no choices" provider via the modifier.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.11
 */
public final class ColumnDBFunctionParameters implements AggregationOperatorParameters {

    @Persist(configKey = "columnName")
    @WidgetReference(ColumnNameRef.class)
    @ChoicesProvider(InputColumnsProvider.class) // all by default, but modifiable via Modifier below
    @ValueReference(ColumnNameValueRef.class)
    @ValueProvider(DefaultColumnNameProvider.class) // automatically selects last column from choices
    String m_columnName;

    /**
     * Reference to be used for modifying the column name widget, most importantly to set a choices provider.
     */
    public interface ColumnNameRef extends Reference {
    }

    /**
     * Reference for value updates of the column name field.
     */
    interface ColumnNameValueRef extends ParameterReference<String> {
    }

    /**
     * Provider for the default column name.
     */
    public static class DefaultColumnNameProvider implements StateProvider<String> {

        private Supplier<String> m_presentValueSupplier;

        private Supplier<List<TypedStringChoice>> m_columnChoicesSupplier;

        private Class<? extends ColumnChoicesProvider> m_choicesProviderClass;

        /**
         * Constructor using the default choices provider.
         */
        protected DefaultColumnNameProvider() {
            // in case modification does not change this default class used in the annotation above
            m_choicesProviderClass = InputColumnsProvider.class;
        }

        /**
         * Constructor.
         *
         * @param choicesProviderClass choices class from which to draw the default value
         */
        protected DefaultColumnNameProvider(final Class<? extends ColumnChoicesProvider> choicesProviderClass) {
            m_choicesProviderClass = choicesProviderClass;
        }

        /**
         * Gets the choices provider class.
         *
         * @return choices provider class
         */
        protected final Class<? extends ColumnChoicesProvider> getChoicesProviderClass() {
            return m_choicesProviderClass;
        }

        @Override
        public final void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
            m_presentValueSupplier = initializer.getValueSupplier(ColumnNameValueRef.class);
            m_columnChoicesSupplier = initializer.computeFromProvidedState(getChoicesProviderClass());
        }

        /**
         * The default implementation chooses the last choice available.
         *
         * @param choices available choices
         * @return the chosen default
         */
        protected String choose(final List<TypedStringChoice> choices) {
            return choices.get(choices.size() - 1).id();
        }

        @Override
        public final String computeState(final NodeParametersInput context) throws StateComputationFailureException {
            final var currentValue = m_presentValueSupplier.get();
            if (currentValue != null) {
                throw new StateComputationFailureException();
            }
            final var choices = m_columnChoicesSupplier.get();
            if (choices.isEmpty()) {
                throw new StateComputationFailureException();
            }
            return choose(choices);
        }
    }

    /**
     * Default implementation that uses {@link InputColumnsProvider}.
     */
    static final class AllDefaultColumnNameProvider extends DefaultColumnNameProvider {
        AllDefaultColumnNameProvider() {
            super(InputColumnsProvider.class);
        }
    }

    /**
     * Modifier to set title, description and (optional) choices provider of the column name widget.
     *
     * <p><b>Example</b>
     *
     * If you need a custom list of choices and a different default among them, you need to pass a derived
     * {@link DefaultColumnNameProvider} that uses the {@link ColumnChoicesProvider} of your choice (pun intended)
     * and overrides the {@link DefaultColumnNameProvider#computeState(NodeParametersInput)} method to select
     * the desired default.
     *
     * <pre>
     * private static final class NumericColumnsProvider extends AllColumnsProvider {
     *     &#64;Override
     *     public List&lt;DataColumnSpec&gt; columnChoices(final NodeParametersInput context) {
     *         return AllColumnsProvider.compatibleWith(DoubleValue.class).columnChoices(context);
     *     }
     * }
     *
     * private static final class NumericColumnsDefault extends DefaultColumnNameProvider {
     *     NumericColumnsDefault() {
     *         super(NumericColumnsProvider.class);
     *     }
     *
     *     &#64;Override
     *     protected String choose(final List&lt;TypedStringChoice&gt; choices) {
     *         return choices.stream().map(TypedStringChoice::id).findFirst()
     *             .orElse(null);
     *     }
     * }
     *
     * &#64;SuppressWarnings("restriction") // webui
     * static final class ParametersModification implements Modifier {
     *     &#64;Override
     *     public void modify(final WidgetGroupModifier group) {
     *         new ColumnDBFunctionParameters.ColumnNameModifier("Second column",
     *             "Specify the second column for the correlation calculation",
     *             new NumericColumnsDefault()).modify(group);
     *     }
     * }
     * </pre>
     */
    public static class ColumnNameModifier implements Modifier {

        private final String m_title;

        private final String m_description;

        private final DefaultColumnNameProvider m_defaultProvider;

        /**
         * Creates a new modifier for the column name widget with custom choices and value providers.
         *
         * @param title widget title
         * @param description widget description
         * @param defaultValueProvider value provider for choices and automatic value selection
         */
        public ColumnNameModifier(final String title, final String description,
            final DefaultColumnNameProvider defaultValueProvider) {
            m_title = Objects.requireNonNull(title);
            m_description = Objects.requireNonNull(description);
            m_defaultProvider = defaultValueProvider;
        }

        /**
         * Creates a new modifier for the column name widget.
         *
         * @param title widget title
         * @param description widget description
         */
        public ColumnNameModifier(final String title, final String description) {
            m_title = Objects.requireNonNull(title);
            m_description = Objects.requireNonNull(description);
            m_defaultProvider = null;
        }

        @Override
        public void modify(final WidgetGroupModifier group) {
            group.find(ColumnNameRef.class) //
                .addAnnotation(Widget.class) //
                .withProperty("title", m_title) //
                .withProperty("description", m_description) //
                .modify();
            if (m_defaultProvider != null) {
                group.find(ColumnNameRef.class) //
                    .modifyAnnotation(ChoicesProvider.class) //
                    .withValue(m_defaultProvider.getChoicesProviderClass()) //
                    .modify();
                group.find(ColumnNameRef.class) //
                    .modifyAnnotation(ValueProvider.class) //
                    .withValue(m_defaultProvider.getClass()) //
                    .modify();
            }
        }
    }
}
