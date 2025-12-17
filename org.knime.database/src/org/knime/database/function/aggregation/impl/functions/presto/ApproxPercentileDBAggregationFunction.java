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

package org.knime.database.function.aggregation.impl.functions.presto;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.Optional;
import java.util.function.Supplier;

import javax.swing.JPanel;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.DoubleValue;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentNumberEdit;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelDoubleBounded;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunctionFactory;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.updates.util.BooleanReference;
import org.knime.node.parameters.widget.number.NumberInputWidget;
import org.knime.node.parameters.widget.number.NumberInputWidgetValidation;

/**
 * This class adds support for the <CODE>APPROX_PERCENTILE</CODE> aggregation function.
 *
 * @author Ole Ostergaard, KNIME.com
 */
public class ApproxPercentileDBAggregationFunction implements DBAggregationFunction {

    private static final String ID = "APPROX_PERCENTILE";

    static final String CFG_USE_WEIGHT = "useWeight";

    static final String CFG_WEIGHT = "weightParameter";

    static final String CFG_PERCENTAGE = "percentageParameter";

    static final String CFG_USE_ACCURACY = "useAccuracy";

    static final String CFG_ACCURACY = "accuracyParameter";

    private final SettingsModelBoolean m_useWeightModel = new SettingsModelBoolean(CFG_USE_WEIGHT, false);

    private static final int DEFAULT_WEIGHT = 1;

    private final SettingsModelIntegerBounded m_weightModel =
        new SettingsModelIntegerBounded(CFG_WEIGHT, DEFAULT_WEIGHT, 1, Integer.MAX_VALUE);

    private final DialogComponentBoolean m_useWeightComponent =
        new DialogComponentBoolean(m_useWeightModel, "Weight: ");

    private final DialogComponentNumberEdit m_weightComponent = new DialogComponentNumberEdit(m_weightModel, "");

    private static final double DEFAULT_PERCENTAGE = 0.5;

    private final SettingsModelDoubleBounded m_percentageModel =
        new SettingsModelDoubleBounded(CFG_PERCENTAGE, DEFAULT_PERCENTAGE, 0, 1);

    private final DialogComponentNumberEdit m_percentageComponent =
        new DialogComponentNumberEdit(m_percentageModel, "Percentage: ");

    private final SettingsModelBoolean m_useAccuracyModel = new SettingsModelBoolean(CFG_USE_ACCURACY, false);

    private static final double DEFAULT_ACCURACY = 0.5;

    private final SettingsModelDoubleBounded m_accuracyModel =
        new SettingsModelDoubleBounded(CFG_ACCURACY, DEFAULT_ACCURACY, 0, 1);

    private final DialogComponentBoolean m_useAccuracyComponent =
        new DialogComponentBoolean(m_useAccuracyModel, "Accuracy: ");

    private final DialogComponentNumberEdit m_accuracyComponent = new DialogComponentNumberEdit(m_accuracyModel, "");

    /** Factory for the parent class. */
    public static final class Factory implements DBAggregationFunctionFactory {

        @Override
        public String getId() {
            return ID;
        }

        @Override
        public DBAggregationFunction createInstance() {
            return new ApproxPercentileDBAggregationFunction();
        }
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getLabel() {
        return getId();
    }

    @Override
    public boolean isCompatible(final DataType type) {
        return type.isCompatible(DoubleValue.class);
    }

    @Override
    public String getDescription() {
        return "Returns the approximate (optionally weighted) percentile for all input values using the optional "
            + "per-item weight, at the given percentage, with a maximum rank error of accuracy. "
            + "The weight must be an integer value of at least one. It is effectively a replication count "
            + "for the value in the percentile set. The percentage must be between zero and one and must be constant "
            + "for all input rows.";
    }

    @Override
    public boolean hasOptionalSettings() {
        return true;
    }

    @Override
    public Component getSettingsPanel() {
        final JPanel rootPanel = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.FIRST_LINE_START;
        c.gridx = 0;
        c.gridy = 0;
        m_useWeightModel.addChangeListener(new ChangeListener() {

            @Override
            public void stateChanged(final ChangeEvent e) {
                m_weightModel.setEnabled(m_useWeightModel.getBooleanValue());
                m_useAccuracyModel.setEnabled(m_useWeightModel.getBooleanValue());
                m_accuracyModel.setEnabled(m_useWeightModel.getBooleanValue());
            }
        });
        rootPanel.add(m_useWeightComponent.getComponentPanel(), c);
        c.gridx++;
        rootPanel.add(m_weightComponent.getComponentPanel(), c);

        c.gridx++;
        rootPanel.add(m_percentageComponent.getComponentPanel(), c);
        c.gridx++;
        m_useAccuracyModel.addChangeListener(new ChangeListener() {

            @Override
            public void stateChanged(final ChangeEvent e) {
                m_accuracyModel.setEnabled(m_useAccuracyModel.getBooleanValue());
            }
        });
        rootPanel.add(m_useAccuracyComponent.getComponentPanel(), c);
        c.gridx++;
        rootPanel.add(m_accuracyComponent.getComponentPanel(), c);
        return rootPanel;
    }

    @Override
    public void loadValidatedSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_useWeightModel.loadSettingsFrom(settings);
        m_weightModel.loadSettingsFrom(settings);

        m_percentageModel.loadSettingsFrom(settings);

        m_useAccuracyModel.loadSettingsFrom(settings);
        m_accuracyModel.loadSettingsFrom(settings);
    }

    @Override
    public void loadSettingsFrom(final NodeSettingsRO settings, final DataTableSpec spec)
        throws NotConfigurableException {
        final DataTableSpec[] specs = (new DataTableSpec[]{spec});
        m_useWeightComponent.loadSettingsFrom(settings, specs);
        m_weightComponent.loadSettingsFrom(settings, specs);
        m_weightModel.setEnabled(m_useWeightModel.getBooleanValue());
        m_percentageComponent.loadSettingsFrom(settings, specs);

        m_useAccuracyComponent.loadSettingsFrom(settings, specs);
        m_accuracyComponent.loadSettingsFrom(settings, specs);
        m_useAccuracyModel.setEnabled(m_useWeightModel.getBooleanValue());
        m_accuracyModel.setEnabled(m_useAccuracyModel.getBooleanValue() && m_useWeightModel.getBooleanValue());

    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_useWeightModel.saveSettingsTo(settings);
        m_weightModel.saveSettingsTo(settings);

        m_percentageModel.saveSettingsTo(settings);

        m_useAccuracyModel.saveSettingsTo(settings);
        m_accuracyModel.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_useWeightModel.validateSettings(settings);
        m_weightModel.validateSettings(settings);

        m_percentageModel.validateSettings(settings);

        m_useAccuracyModel.validateSettings(settings);
        m_accuracyModel.validateSettings(settings);
    }

    @Override
    public void validate() throws InvalidSettingsException {
        // nothing to do
    }

    @Override
    public void configure(final DataTableSpec spec) throws InvalidSettingsException {
        // nothing to do
    }

    @Override
    public DataType getType(final DataType originalType) {
        return DoubleCell.TYPE;
    }

    @Override
    public String getSQLFragment(final String tableName, final String columnName, final DBSQLDialect dialect) {
        final StringBuilder builder = new StringBuilder();
        builder.append(getLabel());
        builder.append("(" + dialect.delimit(tableName) + "." + dialect.delimit(columnName) + ", ");
        if (m_useWeightModel.getBooleanValue()) {
            builder.append(m_weightModel.getIntValue() + ", ");
        }
        builder.append(m_percentageModel.getDoubleValue());
        if (m_useAccuracyModel.getBooleanValue() && m_useWeightModel.getBooleanValue()) {
            builder.append(", " + m_accuracyModel.getDoubleValue());
        }
        builder.append(")");
        return builder.toString();
    }

    @Override
    public String getSQLFragment4SubQuery(final String tableName, final String subQuery, final DBSQLDialect dialect) {
        final StringBuilder builder = new StringBuilder();
        builder.append(getLabel());
        builder.append("((" + subQuery + "), ");
        if (m_useWeightModel.getBooleanValue()) {
            builder.append(m_weightModel.getIntValue() + ", ");
        }
        builder.append(m_percentageModel.getDoubleValue());
        if (m_useAccuracyModel.getBooleanValue() && m_useWeightModel.getBooleanValue()) {
            builder.append(", " + m_accuracyModel.getDoubleValue());
        }
        builder.append(")");
        return builder.toString();
    }

    @Override
    public String getColumnName() {
        return getId();
    }

    /**
     * Parameters class for APPROX_PERCENTILE aggregation function.
     */
    static final class ApproxPercentileParameters implements AggregationOperatorParameters {

        private static final class IsPositiveIntValidation extends NumberInputWidgetValidation.MinValidation {
            @Override
            protected double getMin() {
                return 1.0;
            }
        }

        private static final class ZeroToOneMinValidation extends NumberInputWidgetValidation.MinValidation {
            @Override
            protected double getMin() {
                return 0.0;
            }
        }

        private static final class ZeroToOneMaxValidation extends NumberInputWidgetValidation.MaxValidation {
            @Override
            protected double getMax() {
                return 1.0;
            }
        }

        /* Support classes for transient isWeightEnabled field. */
        interface Weight extends ParameterReference<Optional<Integer>> {
        }

        private static final class NoOpPersistor implements NodeParametersPersistor<Boolean> {

            @Override
            public Boolean load(final NodeSettingsRO settings) throws InvalidSettingsException {
                // no-op
                return Boolean.FALSE;
            }

            @Override
            public void save(final Boolean param, final NodeSettingsWO settings) {
                // no-op
            }

            @Override
            public String[][] getConfigPaths() {
                return new String[0][0];
            }

        }

        @SuppressWarnings("restriction") // webui
        static final class WeightEnabledProvider implements StateProvider<Boolean> {

            private Supplier<Optional<Integer>> m_isWeightEnabledSupplier;

            @Override
            public void init(final StateProviderInitializer initializer) {
                m_isWeightEnabledSupplier = initializer.computeFromValueSupplier(Weight.class);
            }

            @Override
            public Boolean computeState(final NodeParametersInput parametersInput)
                    throws StateComputationFailureException {
                return m_isWeightEnabledSupplier.get().isPresent();
            }

        }

        interface IsWeightEnabled extends BooleanReference {
        }

        static final class WeightIsEnabled implements EffectPredicateProvider {
            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i.getBoolean(IsWeightEnabled.class).isTrue();
            }
        }

        /* END support classes for transient isWeightEnabled field. */

        @Widget(title = "Weight",
            description = "The per-item weight. Must be an integer value of at least one. "
                + "It is effectively a replication count for the value in the percentile set.")
        @NumberInputWidget(minValidation = IsPositiveIntValidation.class)
        @Persistor(WeightPersistor.class)
        @ValueReference(Weight.class)
        Optional<Integer> m_weight = Optional.empty();

        /* UIEXT-3203:
         * We need to use a transient flag to indicate whether Optional (weight) has a checked checkbox or not. */
        @Persistor(NoOpPersistor.class)
        @ValueReference(IsWeightEnabled.class)
        @ValueProvider(WeightEnabledProvider.class)
        boolean m_isWeightEnabled;

        @Widget(title = "Percentage",
            description = "The percentage for the percentile calculation. Must be between zero and one "
                + "and must be constant for all input rows.")
        @NumberInputWidget(minValidation = ZeroToOneMinValidation.class, maxValidation = ZeroToOneMaxValidation.class)
        @Persist(configKey = CFG_PERCENTAGE)
        double m_percentage = DEFAULT_PERCENTAGE;

        @Widget(title = "Accuracy",
            description = "The maximum rank error of the approximation. Must be between zero and one. "
                + "Only available when weight is specified.")
        @NumberInputWidget(minValidation = ZeroToOneMinValidation.class, maxValidation = ZeroToOneMaxValidation.class)
        @Effect(predicate = WeightIsEnabled.class, type = EffectType.SHOW)
        @Persistor(AccuracyPersistor.class)
        Optional<Double> m_accuracy = Optional.empty();

        static final class WeightPersistor implements NodeParametersPersistor<Optional<Integer>> {

            @Override
            public Optional<Integer> load(final NodeSettingsRO settings) throws InvalidSettingsException {
                final var useWeight = settings.getBoolean(CFG_USE_WEIGHT);
                if (useWeight) {
                    return Optional.of(settings.getInt(CFG_WEIGHT));
                }
                return Optional.empty();
            }

            @Override
            public void save(final Optional<Integer> value, final NodeSettingsWO settings) {
                settings.addBoolean(CFG_USE_WEIGHT, value.isPresent());
                settings.addInt(CFG_WEIGHT, value.orElse(DEFAULT_WEIGHT));
            }

            @Override
            public String[][] getConfigPaths() {
                return new String[][]{{CFG_USE_WEIGHT}, {CFG_WEIGHT}};
            }
        }

        static final class AccuracyPersistor implements NodeParametersPersistor<Optional<Double>> {

            @Override
            public Optional<Double> load(final NodeSettingsRO settings) throws InvalidSettingsException {
                final var useAccuracy = settings.getBoolean(CFG_USE_ACCURACY);
                if (useAccuracy) {
                    return Optional.of(settings.getDouble(CFG_ACCURACY));
                }
                return Optional.empty();
            }

            @Override
            public void save(final Optional<Double> value, final NodeSettingsWO settings) {
                settings.addBoolean(CFG_USE_ACCURACY, value.isPresent());
                settings.addDouble(CFG_ACCURACY, value.orElse(DEFAULT_ACCURACY));
            }

            @Override
            public String[][] getConfigPaths() {
                return new String[][]{{CFG_USE_ACCURACY}, {CFG_ACCURACY}};
            }
        }
    }

    @Override
    public Class<? extends AggregationOperatorParameters> getParametersClass() {
        return ApproxPercentileParameters.class;
    }

}
