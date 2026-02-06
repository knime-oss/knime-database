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
 *   23 Dec 2025 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.function.aggregation.impl.functions.custom;

import java.util.Optional;
import java.util.function.Supplier;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.internal.button.Icon;
import org.knime.core.webui.node.dialog.defaultdialog.internal.button.SimpleButtonWidget;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.function.aggregation.parameters.InputColumnsProvider;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.updates.ButtonReference;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.OptionalWidget;
import org.knime.node.parameters.widget.choices.ChoicesProvider;

/**
 * Parameters for {@link CustomDBAggregationFunction}.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@Persistor(CustomDBAggregationFunctionParameters.ParamsPersistor.class)
@SuppressWarnings("restriction") // webui
class CustomDBAggregationFunctionParameters implements AggregationOperatorParameters {

    @Widget(title = "Function call",
        description = "The custom aggregation function call to use. The place holder '"
            + CustomDBAggregationFuntionSettings.COLUMN_NAME + "' is replaced by the actual column name if present.")
    @ValueReference(CustomFunctionRef.class)
    @ValueProvider(AppendPlaceholder.class)
    String m_function = CustomDBAggregationFuntionSettings.DEFAULT_FUNCTION;

    @Widget(title = "Second column name",
            description = "The name of the optional second input column which replaces the placeholder '"
                + CustomDBAggregationFuntionSettings.SECOND_COLUMN_NAME + "' in the custom function call if present.")
    @OptionalWidget(defaultProvider = DefaultSecondColumnProvider.class)
    @ChoicesProvider(InputColumnsProvider.class)
    @ValueReference(SecondColumnRef.class)
    Optional<String> m_secondColumn = Optional.empty();

    // Workaround to depend on optional field presence with Effects
    @Persistor(NoOpPersistor.class)
    @ValueProvider(IsSecondColumnPresent.class)
    @ValueReference(IsSecondColumnPresent.class)
    boolean m_isSecondColumnPresent;

    static final class DefaultSecondColumnProvider implements OptionalWidget.DefaultValueProvider<String> {
        @Override
        public String computeState(final NodeParametersInput context) {
            final var columns = InputColumnsProvider.allAt(0).columnChoices(context);
            if (columns.isEmpty()) {
                return null;
            }
            return columns.get(columns.size() - 1).getName();
        }
    }

    @Widget(title = "Append placeholder", description = "Appends the placeholder string for the second column to the"
        + "function's argument list.")
    @SimpleButtonWidget(ref = AppendPlaceholder.class, icon = Icon.NONE)
    @Effect(type = Effect.EffectType.SHOW, predicate = ShowIfSecondColumnPresent.class)
    Void m_appendButton;

    @Widget(title = "Result column name", description = "The name of the result column.")
    String m_resultColumnName = "CUSTOM";

    CustomDBAggregationFunctionParameters() {
        // for framework
    }

    private CustomDBAggregationFunctionParameters(final String functionCall, final String resultColumnName,
        final String optionalSecondColumn) {
        m_function = functionCall;
        m_resultColumnName = resultColumnName;
        m_secondColumn = Optional.ofNullable(optionalSecondColumn);
    }

    interface CustomFunctionRef extends ParameterReference<String> {
    }

    interface SecondColumnRef extends ParameterReference<Optional<String>> {
    }

    static final class ShowIfSecondColumnPresent implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getBoolean(IsSecondColumnPresent.class).isTrue();
        }
    }

    static final class IsSecondColumnPresent implements StateProvider<Boolean>, ParameterReference<Boolean> {

        private Supplier<Optional<String>> m_secondColumnSupplier;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_secondColumnSupplier = initializer.computeFromValueSupplier(SecondColumnRef.class);
        }

        @Override
        public Boolean computeState(final NodeParametersInput context) throws StateComputationFailureException {
            return m_secondColumnSupplier.get().isPresent();
        }
    }

    static final class NoOpPersistor implements NodeParametersPersistor<Boolean> {

        @Override
        public Boolean load(final NodeSettingsRO settings) throws InvalidSettingsException {
            return false;
        }

        @Override
        public void save(final Boolean obj, final NodeSettingsWO settings) {
            // do nothing
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[0][0];
        }
    }

    static final class AppendPlaceholder implements StateProvider<String>, ButtonReference {

        private Supplier<String> m_currentFunction;

        @Override
        public void init(final StateProviderInitializer initializer) {
            // trigger
            initializer.computeOnButtonClick(AppendPlaceholder.class);

            // dependencies
            m_currentFunction = initializer.getValueSupplier(CustomFunctionRef.class);
        }

        @Override
        public String computeState(final NodeParametersInput parametersInput) throws StateComputationFailureException {
            return CustomDBAggregationFuntionSettingsPanel.appendSecondColumnPlaceholder(m_currentFunction.get());
        }
    }

    static final class ParamsPersistor implements NodeParametersPersistor<CustomDBAggregationFunctionParameters> {

        @Override
        public CustomDBAggregationFunctionParameters load(final NodeSettingsRO settings)
            throws InvalidSettingsException {
            final var s = new CustomDBAggregationFuntionSettings();
            s.validateSettings(settings);
            s.loadSettingsFrom(settings);
            return new CustomDBAggregationFunctionParameters( //
                s.getFunctionModel().getStringValue(), //
                s.getResultColumnNameModel().getStringValue(), //
                s.getSecondColumnModel().getStringValue());
        }

        @Override
        public void save(final CustomDBAggregationFunctionParameters param, final NodeSettingsWO settings) {
            final var s = new CustomDBAggregationFuntionSettings();
            s.getFunctionModel().setStringValue(param.m_function);
            s.getResultColumnNameModel().setStringValue(param.m_resultColumnName);
            s.getSecondColumnModel().setStringValue(param.m_secondColumn.orElse(null));
            s.saveSettingsTo(settings);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{ //
                new String[]{CustomDBAggregationFuntionSettings.CFG_CUSTOM_FUNCTION}, //
                new String[]{"columnName"}, //
                new String[]{"optionalSecondColumn"}};
        }

    }
}
