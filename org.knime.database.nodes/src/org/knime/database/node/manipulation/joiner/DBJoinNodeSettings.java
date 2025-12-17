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
 *   Jan 28, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.joiner;

import java.util.List;
import java.util.stream.IntStream;

import org.knime.base.node.util.LegacyColumnFilterMigration;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.webui.node.dialog.defaultdialog.internal.layout.CheckboxesWithVennDiagram;
import org.knime.database.agent.joiner.DuplicateHandling;
import org.knime.database.agent.joiner.JoinType;
import org.knime.database.node.util.AllDBColumnsProvider;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.WidgetGroup;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.migration.ConfigMigration;
import org.knime.node.parameters.migration.Migration;
import org.knime.node.parameters.migration.NodeParametersMigration;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.persistence.Persistable;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.RadioButtonsWidget;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;
import org.knime.node.parameters.widget.choices.filter.ColumnFilter;
import org.knime.node.parameters.widget.choices.filter.ColumnFilterWidget;

/**
 * The settings for the "DB Joiner" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBJoinNodeSettings implements NodeParameters {

    DBJoinNodeSettings() {

    }

    DBJoinNodeSettings(final NodeParametersInput context) {
        final var leftTable = context.getInPortSpec(0);
        final var rightTable = context.getInPortSpec(1);
        if (leftTable.isPresent() && rightTable.isPresent() //
            && leftTable.get() instanceof DBDataPortObjectSpec leftDBSpec //
            && rightTable.get() instanceof DBDataPortObjectSpec rightDBSpec) {
            final var leftDBTableSpec = leftDBSpec.getData().getKNIMETableSpec();
            final var rightDBTableSpec = rightDBSpec.getData().getKNIMETableSpec();
            if (leftDBTableSpec.getNumColumns() > 0 && rightDBTableSpec.getNumColumns() > 0) {
                m_matchingCriteria = new MatchingCriterion[]{
                    new MatchingCriterion(leftDBTableSpec.getColumnNames()[0], rightDBTableSpec.getColumnNames()[0])};
            }
            m_leftColumnSelectionConfig = new ColumnFilter(leftDBTableSpec.getColumnNames());
            m_rightColumnSelectionConfig = new ColumnFilter(rightDBTableSpec.getColumnNames());
        }
    }

    @Deprecated
    enum JoinMode {
            @Label("JOIN")
            INNER(JoinType.INNER_JOIN), //
            @Label("LEFT JOIN")
            LEFT_OUTER(JoinType.LEFT_OUTER_JOIN), //
            @Label("RIGHT JOIN")
            RIGHT_OUTER(JoinType.RIGHT_OUTER_JOIN), //
            @Label("FULL JOIN")
            FULL_OUTER(JoinType.FULL_OUTER_JOIN); //

        private final JoinType m_joinType;

        JoinMode(final JoinType joinType) {
            this.m_joinType = joinType;
        }

        @Deprecated
        public static JoinMode fromJoinType(final JoinType joinType) {
            return switch (joinType) {
                case INNER_JOIN -> INNER;
                case LEFT_OUTER_JOIN -> LEFT_OUTER;
                case RIGHT_OUTER_JOIN -> RIGHT_OUTER;
                case FULL_OUTER_JOIN -> FULL_OUTER;
                default -> throw new IllegalArgumentException("Unknown JoinType: " + joinType.toString());
            };
        }

        /**
         * @return the joinType
         */
        @Deprecated
        public JoinType getJoinType() {
            return m_joinType;
        }
    }

    enum CompositionMode {
            @Label(value = "All of the following", description = """
                    A row of the top input table and a row of the bottom input table match if they match in all \
                    specified column pairs.
                    """)
            MATCH_ALL, //
            @Label(value = "Any of the following", description = """
                    A row of the top input table and a row of the bottom input table match if they match in at \
                    least one specified column pairs.
                    """)
            MATCH_ANY,
    }

    enum DuplicateHandlingMode {

            @Label(value = "Remove duplicates", description = """
                    Only the columns from the top input table will show up in the output table.
                    """)
            FILTER(DuplicateHandling.FILTER), //
            @Label(value = "Append automatic numeric suffix", description = """
                    Append a suffix to the duplicate column names from the bottom input table so that they also \
                    show up in the output table.
                    """)
            APPEND_SUFFIX_AUTOMATIC(DuplicateHandling.APPEND_SUFFIX_AUTOMATIC), //
            @Label(value = "Append custom suffix", description = """
                    Append a suffix to the duplicate column names from the bottom input table so that they also \
                    show up in the output table.
                    """)
            APPEND_SUFFIX(DuplicateHandling.APPEND_SUFFIX), //
            @Label(value = "Fail", description = """
                    Don't allow to execute this node if there are duplicate column names in the include lists.
                    """)
            DO_NOT_EXECUTE(DuplicateHandling.DO_NOT_EXECUTE); //

        private final DuplicateHandling m_handling;

        DuplicateHandlingMode(final DuplicateHandling handling) {
            this.m_handling = handling;
        }

        public static DuplicateHandlingMode fromDuplicateHandling(final DuplicateHandling handling) {
            return switch (handling) {
                case FILTER -> FILTER;
                case DO_NOT_EXECUTE -> DO_NOT_EXECUTE;
                case APPEND_SUFFIX -> APPEND_SUFFIX;
                case APPEND_SUFFIX_AUTOMATIC -> APPEND_SUFFIX_AUTOMATIC;
                default -> throw new IllegalArgumentException("Unknown DuplicateHandling: " + handling.name());
            };
        }

        /**
         * @return the handling
         */
        public DuplicateHandling getHandling() {
            return m_handling;
        }
    }

    @Section(title = "Matching Criteria")
    interface JoinerSettingsSection {
    }

    @Section(title = "Include in Output")
    @After(JoinerSettingsSection.class)
    interface IncludeInOutputSection {

        @CheckboxesWithVennDiagram
        interface WithVennDiagram {

            interface Matched {
            }

            @After(Matched.class)
            interface LeftUnmatched {
            }

            @After(LeftUnmatched.class)
            interface RightUnmatched {
            }
        }
    }

    @Section(title = "Output Columns")
    @After(IncludeInOutputSection.class)
    interface ColumnSelectionSection {
    }

    @Section(title = "Joining Columns Handling")
    @After(ColumnSelectionSection.class)
    interface JoinSection {
    }

    @Widget(title = "Left unmatched rows", description = """
            Include rows from the left input table for which no matching row in the right input table is found.
            """)
    @Layout(IncludeInOutputSection.WithVennDiagram.LeftUnmatched.class)
    @Migration(LeftIncludeMigration.class)
    boolean m_includeLeftUnmatchedInOutput;

    @Widget(title = "Right unmatched rows", description = """
            Include rows from the right input table for which no matching row in the left input table is found.
            """)
    @Layout(IncludeInOutputSection.WithVennDiagram.RightUnmatched.class)
    @Migration(RightIncludeMigration.class)
    boolean m_includeRightUnmatchedInOutput;

    @Widget(title = "Match", description = "Defines the logic for the matching criteria:")
    @ValueSwitchWidget
    @Layout(JoinerSettingsSection.class)
    @Migration(CompositionModeMigration.class)
    CompositionMode m_compositionMode = CompositionMode.MATCH_ALL;

    @Widget(title = "Joining columns", description = """
            Select the columns from the top input ('left' table) and the bottom input ('right' table) that should be \
            used for joining. You must make sure, that the type of selected columns matches.
            """)
    @Layout(JoinerSettingsSection.class)
    @ArrayWidget(addButtonText = "Add matching criterion", elementTitle = "Criterion")
    @Migration(MatchingCriteriaMigration.class)
    MatchingCriterion[] m_matchingCriteria = new MatchingCriterion[]{};

    @Widget(title = "Top input ('left' table)",
        description = "Select the left columns for the select clause in the join statement.")
    @Layout(ColumnSelectionSection.class)
    @Migration(LeftLegacyColumnFilterMigration.class)
    @ColumnFilterWidget(choicesProvider = LeftTableChoices.class)
    ColumnFilter m_leftColumnSelectionConfig = new ColumnFilter();

    @Widget(title = "Bottom input ('right' table)",
        description = "Select the right columns for the select clause in the join statement.")
    @Layout(ColumnSelectionSection.class)
    @Migration(RightLegacyColumnFilterMigration.class)
    @ColumnFilterWidget(choicesProvider = RightTableChoices.class)
    ColumnFilter m_rightColumnSelectionConfig = new ColumnFilter();

    @Widget(title = "If there are duplicate column names", description = """
            The option allows you to change the behavior if the include lists of both input tables contain columns \
            with the same name.
            """)
    @RadioButtonsWidget
    @Migration(DuplicateHandlingModeMigration.class)
    @Layout(ColumnSelectionSection.class)
    @ValueReference(DuplicateHandlingRef.class)
    DuplicateHandlingMode m_handlingMode = DuplicateHandlingMode.APPEND_SUFFIX_AUTOMATIC;

    @Widget(title = "Custom suffix", description = "The suffix to be added to the column name of the right table")
    @Effect(predicate = IsAppendSuffix.class, type = EffectType.SHOW)
    @Layout(ColumnSelectionSection.class)
    @Persist(configKey = "customSuffix")
    String m_suffix = " (Right)";

    @Widget(title = "Remove joining columns from top input ('left' table)", description = """
            The option allows filtering the top ('left' table) joining columns, i.e. the joining columns defined in \
            the Joiner Settings tab will not show up in the output table.
            """)
    @Layout(JoinSection.class)
    @Persist(configKey = "filterLeftJoinOnColumns")
    boolean m_filterJoinColumnsFromLeftTable;

    @Widget(title = "Remove joining columns from bottom input ('right' table)", description = """
            The option allows filtering the bottom ('right' table) joining columns, i.e. the joining columns \
            defined in the Joiner Settings tab will not show up in the output table.
            """)
    @Layout(JoinSection.class)
    @Persist(configKey = "filterRightJoinOnColumns")
    boolean m_filterJoinColumnsFromRightTable = true;

    static final class IsAppendSuffix implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getEnum(DuplicateHandlingRef.class).isOneOf(DuplicateHandlingMode.APPEND_SUFFIX);
        }
    }

    interface DuplicateHandlingRef extends ParameterReference<DuplicateHandlingMode> {
    }

    static class MatchingCriterion implements Persistable, WidgetGroup {

        MatchingCriterion() {
            this("", "");
        }

        MatchingCriterion(final String leftColumnName, final String rightColumnName) {
            m_leftTableColumn = leftColumnName;
            m_rightTableColumn = rightColumnName;
        }

        MatchingCriterion(final NodeParametersInput context) {
            final var leftTable = context.getInPortSpec(0);
            final var rightTable = context.getInPortSpec(1);
            if (leftTable.isPresent() && rightTable.isPresent() //
                && leftTable.get() instanceof DBDataPortObjectSpec leftDBSpec //
                && rightTable.get() instanceof DBDataPortObjectSpec rightDBSpec) {
                final var leftDBTableSpec = leftDBSpec.getData().getKNIMETableSpec();
                final var rightDBTableSpec = rightDBSpec.getData().getKNIMETableSpec();
                if (leftDBTableSpec.getNumColumns() > 0 && rightDBTableSpec.getNumColumns() > 0) {
                    m_leftTableColumn = leftDBTableSpec.getColumnNames()[0];
                    m_rightTableColumn = rightDBTableSpec.getColumnNames()[0];
                }
            }
        }

        @ChoicesProvider(LeftTableChoices.class)
        @Widget(title = "Top input ('left' table)", description = """
                Select the column from the top input table that should be used to compare with the column \
                selected for the bottom input.
                """)
        String m_leftTableColumn;

        @ChoicesProvider(RightTableChoices.class)
        @Widget(title = "Bottom input ('right' table)", description = """
                Select the column from the bottom input table that should be used to compare with the column \
                selected for the top input.
                """)
        String m_rightTableColumn;

        /**
         * @return the leftTableColumn
         */
        String getLeftTableColumn() {
            return m_leftTableColumn;
        }

        /**
         * @return the rightTableColumn
         */
        String getRightTableColumn() {
            return m_rightTableColumn;
        }

    }

    static class LeftTableChoices extends AllDBColumnsProvider {
    }

    static class RightTableChoices extends AllDBColumnsProvider {

        @Override
        public int getInputTableIndex() {
            return 1;
        }
    }

    private static final class DuplicateHandlingModeMigration
        implements NodeParametersMigration<DuplicateHandlingMode> {

        private static final String KEY = "duplicateHandling";

        private static DuplicateHandlingMode load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var joinType =
                DuplicateHandling.valueOf(settings.getString(KEY, DuplicateHandling.APPEND_SUFFIX_AUTOMATIC.name()));
            return DuplicateHandlingMode.fromDuplicateHandling(joinType);
        }

        @Override
        public List<ConfigMigration<DuplicateHandlingMode>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(DuplicateHandlingModeMigration::load) //
                    .withMatcher(settings -> settings.containsKey(KEY)) //
                    .withDeprecatedConfigPath(KEY) //
                    .build());
        }
    }

    private static final class MatchingCriteriaMigration implements NodeParametersMigration<MatchingCriterion[]> {
        private static final String LEFT_KEY = "leftJoinOnColumns";

        private static final String RIGHT_KEY = "rightJoinOnColumns";

        private static MatchingCriterion[] load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var leftArray = settings.getStringArray(LEFT_KEY, new String[0]);
            final var rightArray = settings.getStringArray(RIGHT_KEY, new String[0]);
            return IntStream.range(0, Math.min(leftArray.length, rightArray.length))
                .mapToObj(i -> new MatchingCriterion(leftArray[i], rightArray[i])).toArray(MatchingCriterion[]::new);
        }

        @Override
        public List<ConfigMigration<MatchingCriterion[]>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(MatchingCriteriaMigration::load) //
                    .withMatcher(settings -> settings.containsKey(LEFT_KEY)) //
                    .withDeprecatedConfigPath(LEFT_KEY) //
                    .withDeprecatedConfigPath(RIGHT_KEY) //
                    .build());
        }
    }

    abstract static class AbstractIncludeMigration implements NodeParametersMigration<Boolean> {

        private JoinType m_joinType;

        private JoinMode m_joinMode;

        protected AbstractIncludeMigration(final JoinType joinType, final JoinMode joinMode) {
            this.m_joinType = joinType;
            this.m_joinMode = joinMode;
        }

        /**
         * Config key before WebUI migration (before 5.5.0).
         */
        private static final String JOIN_MODE_CFG_KEY = "joinMode";

        /**
         * Config key after WebUI migration (5.5.0).
         */
        private static final String JOIN_MODE_TYPE_CFG_KEY = "joinModeType";

        private boolean loadFromType(final NodeSettingsRO settings) {
            final var joinType =
                JoinType.forLabel(settings.getString(JOIN_MODE_CFG_KEY, JoinType.INNER_JOIN.toString()));
            return joinType == this.m_joinType || joinType == JoinType.FULL_OUTER_JOIN;
        }

        private boolean loadFromMode(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var joinType = JoinMode.valueOf(settings.getString(JOIN_MODE_TYPE_CFG_KEY));
            return joinType == this.m_joinMode || joinType == JoinMode.FULL_OUTER;
        }

        @Override
        public List<ConfigMigration<Boolean>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(this::loadFromType) //
                    .withDeprecatedConfigPath(JOIN_MODE_CFG_KEY) //
                    .build(),
                ConfigMigration.builder(this::loadFromMode) //
                    .withDeprecatedConfigPath(JOIN_MODE_TYPE_CFG_KEY) //
                    .build());
        }

    }

    static final class LeftIncludeMigration extends AbstractIncludeMigration {

        LeftIncludeMigration() {
            super(JoinType.LEFT_OUTER_JOIN, JoinMode.LEFT_OUTER);
        }

    }

    static final class RightIncludeMigration extends AbstractIncludeMigration {

        RightIncludeMigration() {
            super(JoinType.RIGHT_OUTER_JOIN, JoinMode.RIGHT_OUTER);
        }

    }

    private static final class CompositionModeMigration implements NodeParametersMigration<CompositionMode> {

        private static final String KEY = "andComposition";

        private static CompositionMode load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var mode = settings.getBoolean(KEY);
            return mode ? CompositionMode.MATCH_ALL : CompositionMode.MATCH_ANY;
        }

        @Override
        public List<ConfigMigration<CompositionMode>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(CompositionModeMigration::load) //
                    .withMatcher(settings -> settings.containsKey(KEY)) //
                    .withDeprecatedConfigPath(KEY) //
                    .build());
        }
    }

    private static final class LeftLegacyColumnFilterMigration extends LegacyColumnFilterMigration {
        LeftLegacyColumnFilterMigration() {
            super("leftColumns");
        }
    }

    private static final class RightLegacyColumnFilterMigration extends LegacyColumnFilterMigration {
        RightLegacyColumnFilterMigration() {
            super("rightColumns");
        }
    }
}
