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
 *   Apr 24, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.sampling;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataValue;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.webui.node.dialog.configmapping.ConfigMigration;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Migrate;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Migration;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.NodeSettingsMigration;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Persist;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.DefaultValueProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Label;
import org.knime.core.webui.node.dialog.defaultdialog.widget.NumberInputWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.OptionalWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ValueSwitchWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.ChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.column.CompatibleColumnsProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.BooleanReference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Effect;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Effect.EffectType;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Predicate;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.PredicateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.validation.NumberInputWidgetValidation;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * This class is a base to define common settings of DB sampling nodes. They can be implemented by nodes, while slight
 * modifications are possible via {@link Modification}.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
@SuppressWarnings("restriction")
public abstract class AbstractDBSamplingNodeSettings implements DefaultNodeSettings {

    /**
     * Default constructor.
     */
    protected AbstractDBSamplingNodeSettings() {
    }

    /**
     * Determines a class column from the context if possible.
     *
     * @param context to retrieve the data table spec from
     */
    protected AbstractDBSamplingNodeSettings(final DefaultNodeSettingsContext context) {
        final var firstCol = context.getPortObjectSpec(0).stream() //
            .flatMap(port -> ((DBDataPortObjectSpec)port).getDataTableSpec().stream())
            .filter(spec -> spec.getType().isCompatible(DataValue.class)).findFirst();
        if (firstCol.isPresent()) {
            this.m_classColumn = firstCol.get().getName();
        }
    }

    /**
     * The mode that determines the number of rows.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    enum CountMode {
            /**
             * Relative.
             */
            @Label("Relative (%)")
            RELATIVE, //
            /**
             * Absolute.
             */
            @Label("Absolute")
            ABSOLUTE;

        /**
         * Predicate if {@link CountModeRef} is Relative.
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        static final class IsRelative implements PredicateProvider {

            @Override
            public Predicate init(final PredicateInitializer init) {
                return init.getEnum(CountModeRef.class).isOneOf(CountMode.RELATIVE);
            }
        }

        /**
         * Predicate if {@link CountModeRef} is Absolute.
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        static final class IsAbsolute implements PredicateProvider {

            @Override
            public Predicate init(final PredicateInitializer init) {
                return init.getEnum(CountModeRef.class).isOneOf(CountMode.ABSOLUTE);
            }
        }

        /**
         * Reference for {@link CountMode} field.
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        interface CountModeRef extends Reference<CountMode> {
        }
    }

    /**
     * Output size type.
     */
    @Widget(title = "Output size type", description = """
            Defines how the size of the output is specified: as a percentage of total rows (relative) or \
            as an absolute number of rows.
            """)
    @ValueSwitchWidget
    @ValueReference(CountMode.CountModeRef.class)
    @Migration(PartitioningModeMigration.class)
    @Modification.WidgetReference(ModeWidgetRef.class)
    CountMode m_partitioningMode = CountMode.RELATIVE;

    /**
     * Relative size.
     */
    @Widget(title = "Relative size", description = """
            Specifies the percentage of rows in the database table to extract. Must be \
            between 0 and 100 (inclusive).
            """)
    @Effect(type = EffectType.SHOW, predicate = CountMode.IsRelative.class)
    @NumberInputWidget(minValidation = MinPercentageValidation.class, maxValidation = MaxPercentageValidation.class)
    @Persist(configKey = "fraction")
    @Modification.WidgetReference(PercentageWidgetRef.class)
    protected double m_percentage = 10;

    static final class MinPercentageValidation extends NumberInputWidgetValidation.MinValidation {

        @Override
        protected double getMin() {
            return AbstractDBSamplingNodeModel.MIN_PERCENTAGE;
        }
    }

    static final class MaxPercentageValidation extends NumberInputWidgetValidation.MaxValidation {

        @Override
        protected double getMax() {
            return AbstractDBSamplingNodeModel.MAX_PERCENTAGE;
        }
    }

    /**
     * Number of rows.
     */
    @Widget(title = "Number of rows", description = """
            Specifies the absolute number of rows to include in the output. If the input table contains \
            fewer rows than specified, all rows are placed in the output.
            """)
    @Effect(type = EffectType.SHOW, predicate = CountMode.IsAbsolute.class)
    @NumberInputWidget(minValidation = MinRowCountValidation.class)
    @Modification.WidgetReference(CountWidgetRef.class)
    int m_count = 100;

    static final class MinRowCountValidation extends NumberInputWidgetValidation.MinValidation {

        @Override
        protected double getMin() {
            return 1;
        }
    }

    interface ModeWidgetRef extends Modification.Reference {
    }

    interface PercentageWidgetRef extends Modification.Reference {
    }

    interface CountWidgetRef extends Modification.Reference {
    }

    /**
     * Sampling strategy.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public enum SamplingMode {
            /**
             * Random.
             */
            @Label(value = "Random", description = """
                    Randomly selects rows from the input table if the connected database supports random sampling.
                    <b>Note that this method might be very slow for large database tables</b>.
                    """)
            RANDOM, //
            /**
             * Stratified.
             */
            @Label(value = "Stratified", description = """
                    Preserves the distribution of values in the selected group column.
                    """)
            STRATIFIED, //
            /**
             * First rows.
             */
            @Label(value = "First rows", description = """
                    Allows you to select the top-most rows of the input table.
                    <b>Note that the order of the rows depends on the connected database.</b>
                    """)
            FIRST_ROWS
    }

    /**
     * Sampling strategy.
     */
    @Widget(title = "Sampling strategy", description = """
            Determines how rows are selected for the output. Strategies include random, stratified, \
            and first rows (sequential).
            """)
    @ValueSwitchWidget
    @ValueReference(SamplingStrategyRef.class)
    @Migration(SamplingModeMigration.class)
    @Modification.WidgetReference(SamplingStrategyRef.class)
    public SamplingMode m_mode = SamplingMode.FIRST_ROWS;

    @ValueReference(IsSeedSupportedRef.class)
    @ValueProvider(IsSeedSupportedProvider.class)
    @Migrate(loadDefaultIfAbsent = true)
    boolean m_isSeedSupported;

    static final class IsSeedSupportedProvider implements StateProvider<Boolean> {

        private Supplier<Boolean> m_oldValue;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_oldValue = initializer.getValueSupplier(IsSeedSupportedRef.class);
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public Boolean computeState(final DefaultNodeSettingsContext context) throws StateComputationFailureException {
            final var spec = context.getPortObjectSpec(0);
            if (spec.isPresent() && spec.get() instanceof DBDataPortObjectSpec dbSpec && dbSpec.isSessionExists()) {
                return dbSpec.getDBSession().getAttributeValues()
                    .get(DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM_SEED);
            }
            return this.m_oldValue.get();
        }

    }

    interface IsSeedSupportedRef extends BooleanReference {
    };

    interface SamplingStrategyRef extends Reference<SamplingMode>, Modification.Reference {
    }

    static final class UseGroupColumn implements PredicateProvider {

        @Override
        public Predicate init(final PredicateInitializer i) {
            return i.getEnum(SamplingStrategyRef.class).isOneOf(SamplingMode.STRATIFIED);
        }
    }

    static final class UseSeed implements PredicateProvider {

        @Override
        public Predicate init(final PredicateInitializer i) {
            return i.getEnum(SamplingStrategyRef.class).isOneOf(SamplingMode.STRATIFIED, SamplingMode.RANDOM)
                .and(i.getBoolean(IsSeedSupportedRef.class).isTrue());
        }
    }

    static final class DataValueColumnChoicesProvider extends CompatibleColumnsProvider {

        protected DataValueColumnChoicesProvider() {
            super(DataValue.class);
        }

        @Override
        public List<DataColumnSpec> columnChoices(final DefaultNodeSettingsContext context) {
            return context.getPortObjectSpec(0).stream() //
                .flatMap(port -> ((DBDataPortObjectSpec)port).getDataTableSpec().stream().filter(this::isIncluded)) //
                .toList();
        }
    }

    /**
     * Group column.
     */
    @Widget(title = "Group column", description = """
            Specifies the column whose value distribution should be preserved in stratified sampling. Ensures both \
            selected and non-selected rows reflect the same distribution of values.
            """)
    @Effect(type = EffectType.SHOW, predicate = UseGroupColumn.class)
    @ChoicesProvider(DataValueColumnChoicesProvider.class)
    @Migrate(loadDefaultIfAbsent = true)
    @Modification.WidgetReference(ClassColumnRef.class)
    public String m_classColumn = "";

    private static final Long DEFAULT_SEED = 123456L;

    /**
     * Fixed random seed.
     */
    @Widget(title = "Fixed random seed", description = """
            Optional seed value for random or stratified sampling. Using a seed ensures the same rows are selected \
            each time the node is executed. Without a seed, a different random selection will occur each time.
            """)
    @Effect(type = EffectType.SHOW, predicate = UseSeed.class)
    @Migration(SeedMigration.class)
    @OptionalWidget(defaultProvider = SeedDefaultProvider.class)
    public Optional<Long> m_seed = Optional.of(DEFAULT_SEED);

    static final class SeedDefaultProvider implements DefaultValueProvider<Long> {
        @Override
        public Long computeState(final DefaultNodeSettingsContext context) throws StateComputationFailureException {
            return DEFAULT_SEED;
        }
    }

    interface ClassColumnRef extends Modification.Reference {
    }

    /**
     * Base class to use for modifications.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    protected abstract static class SamplingModification implements WidgetGroup.Modifier {

        /**
         * @param group to find reference in.
         * @return a modifier for the {@link Widget} annotation of the field.
         */
        protected AnnotationModifier getCountModeWidgetModifier(final WidgetGroupModifier group) {
            return group.find(ModeWidgetRef.class).modifyAnnotation(Widget.class);
        }

        /**
         * @param group to find reference in.
         * @return a modifier for the {@link Widget} annotation of the field.
         */
        protected AnnotationModifier getPercentageWidgetModifier(final WidgetGroupModifier group) {
            return group.find(PercentageWidgetRef.class).modifyAnnotation(Widget.class);
        }

        /**
         * @param group to find reference in.
         * @return a modifier for the {@link Widget} annotation of the field.
         */
        protected AnnotationModifier getRowCountWidgetModifier(final WidgetGroupModifier group) {
            return group.find(CountWidgetRef.class).modifyAnnotation(Widget.class);
        }

        /**
         * @param group to find reference in.
         * @return a modifier for the {@link Widget} annotation of the field.
         */
        protected AnnotationModifier getSamplingModeWidgetModifier(final WidgetGroupModifier group) {
            return group.find(SamplingStrategyRef.class).modifyAnnotation(Widget.class);
        }

        /**
         * @param group to find reference in.
         * @return a modifier for the {@link Widget} annotation of the field.
         */
        protected AnnotationModifier getClassColumnWidgetModifier(final WidgetGroupModifier group) {
            return group.find(ClassColumnRef.class).modifyAnnotation(Widget.class);
        }
    }

    static final class PartitioningModeMigration implements NodeSettingsMigration<CountMode> {

        private static final String KEY = "method";

        private static final String RELATIVE_VALUE = "RELATIVE";

        private static final String ABSOLUTE_VALUE = "ABSOLUTE";

        private static CountMode load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var value = settings.getString(KEY);
            return switch (value) {
                case RELATIVE_VALUE -> CountMode.RELATIVE;
                case ABSOLUTE_VALUE -> CountMode.ABSOLUTE;
                default -> throw new InvalidSettingsException(String.format("Unknown partitioning type: %s", value));
            };
        }

        @Override
        public List<ConfigMigration<CountMode>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(PartitioningModeMigration::load) //
                    .withDeprecatedConfigPath(KEY)//
                    .build());
        }
    }

    static final class SamplingModeMigration implements NodeSettingsMigration<SamplingMode> {

        private static final String METHOD_KEY = "samplingMethod";

        private static final String RANDOM_VALUE = "RANDOM";

        private static final String STRATIFIED_VALUE = "STRATIFIED";

        private static final String FIRST_VALUE = "FIRST";

        private static SamplingMode load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var value = settings.getString(METHOD_KEY, null);
            return switch (value) {
                case RANDOM_VALUE -> SamplingMode.RANDOM;
                case STRATIFIED_VALUE -> SamplingMode.STRATIFIED;
                case FIRST_VALUE -> SamplingMode.FIRST_ROWS;
                default -> throw new InvalidSettingsException(String.format("Unknown sampling strategy: %s", value));
            };
        }

        @Override
        public List<ConfigMigration<SamplingMode>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(SamplingModeMigration::load) //
                    .withDeprecatedConfigPath(METHOD_KEY)//
                    .build());
        }
    }

    static final class SeedMigration implements NodeSettingsMigration<Optional<Long>> {

        private static final String KEY = "seedingValue";

        private static Optional<Long> load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var value = settings.getString(KEY);
            if (StringUtils.isEmpty(value)) {
                return Optional.empty();
            }
            return Optional.of(Long.parseLong(value));
        }

        @Override
        public List<ConfigMigration<Optional<Long>>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(SeedMigration::load) //
                    .withDeprecatedConfigPath(KEY)//
                    .build());
        }
    }
}
