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

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.webui.node.dialog.configmapping.ConfigMigration;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.layout.After;
import org.knime.core.webui.node.dialog.defaultdialog.layout.HorizontalLayout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Migration;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.NodeSettingsMigration;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Persist;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.PersistableSettings;
import org.knime.core.webui.node.dialog.defaultdialog.setting.columnfilter.ColumnFilter;
import org.knime.core.webui.node.dialog.defaultdialog.setting.columnfilter.LegacyColumnFilterMigration;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ArrayWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ChoicesWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Label;
import org.knime.core.webui.node.dialog.defaultdialog.widget.RadioButtonsWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.StringChoicesStateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ValueSwitchWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Effect;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Effect.EffectType;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Predicate;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.PredicateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.database.agent.joiner.DuplicateHandling;
import org.knime.database.agent.joiner.JoinType;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * The settings for the "DB Joiner" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBJoinNodeSettings implements DefaultNodeSettings {

    DBJoinNodeSettings() {

    }

    DBJoinNodeSettings(final DefaultNodeSettingsContext context) {
        final var leftTable = context.getPortObjectSpec(0);
        final var rightTable = context.getPortObjectSpec(1);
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
        public JoinType getJoinType() {
            return m_joinType;
        }
    }

    enum CompositionMode {
            @Label(value = "Match all of the following", description = """
                    A row of the top input table and a row of the bottom input table match if they match in all \
                    specified column pairs.
                    """)
            MATCH_ALL, //
            @Label(value = "Match any of the following", description = """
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
            @Label(value = "Append suffix (automatic)", description = """
                    Append a suffix to the duplicate column names from the bottom input table so that they also \
                    show up in the output table.
                    """)
            APPEND_SUFFIX_AUTOMATIC(DuplicateHandling.APPEND_SUFFIX_AUTOMATIC), //
            @Label(value = "Append custom suffix:", description = """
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

    @Section(title = "Output Columns")
    @After(JoinerSettingsSection.class)
    interface ColumnSelectionSection {
    }

    @Section
    @After(ColumnSelectionSection.class)
    interface RightColumnSelectionSection {
    }

    @Section
    @After(RightColumnSelectionSection.class)
    interface DuplicateSection {
    }

    @Section(title = "Joining Columns Handling")
    @After(DuplicateSection.class)
    interface JoinSection {
    }

    @Widget(title = "Join mode", description = """
            If a row from the top table cannot be joined with a row from the bottom table (and vice versa) there \
            are several options of handling this situation. After an <b>(INNER) JOIN</b> only matching rows will show \
            up in the output table. A <b>LEFT (OUTER) JOIN</b> will fill up the columns that come from the bottom \
            table with missing values if no matching row exists in the bottom table. Likewise, a \
            <b>RIGHT (OUTER) JOIN</b> will fill up the columns from the top table with missing values if no matching \
            row in the top table exists. A <b>FULL (OUTER) JOIN</b> will fill up columns from both the top and bottom \
            table with missing values if a row cannot be joined.
            """)
    @ValueSwitchWidget
    @Migration(JoinModeMigration.class)
    @Layout(JoinerSettingsSection.class)
    JoinMode m_joinModeType = JoinMode.INNER;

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
    @ArrayWidget(addButtonText = "Add matching criterion")
    @Migration(MatchingCriteriaMigration.class)
    MatchingCriterion[] m_matchingCriteria = new MatchingCriterion[]{};

    @Widget(title = "Top input ('left' table)",
        description = "Select the left columns for the select clause in the join statement.")
    @Layout(ColumnSelectionSection.class)
    @Migration(LeftLegacyColumnFilterMigration.class)
    @ChoicesWidget(choicesProvider = LeftTableChoices.class)
    ColumnFilter m_leftColumnSelectionConfig = new ColumnFilter();

    @Widget(title = "Bottom input ('right' table)",
        description = "Select the right columns for the select clause in the join statement.")
    @Layout(RightColumnSelectionSection.class)
    @Migration(RightLegacyColumnFilterMigration.class)
    @ChoicesWidget(choicesProvider = RightTableChoices.class)
    ColumnFilter m_rightColumnSelectionConfig = new ColumnFilter();

    @Widget(title = "Duplicate column handling", description = """
            The option allows you to change the behavior if the include lists of both input tables contain columns \
            with the same name.
            """)
    @RadioButtonsWidget
    @Migration(DuplicateHandlingModeMigration.class)
    @Layout(DuplicateSection.class)
    @ValueReference(DuplicateHandlingRef.class)
    DuplicateHandlingMode m_handlingMode = DuplicateHandlingMode.APPEND_SUFFIX_AUTOMATIC;

    @Widget(title = "Custom suffix", description = "The suffix to be added to the column name of the right table")
    @Effect(predicate = IsAppendSuffix.class, type = EffectType.SHOW)
    @Layout(DuplicateSection.class)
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

    static final class IsAppendSuffix implements PredicateProvider {
        @Override
        public Predicate init(final PredicateInitializer i) {
            return i.getEnum(DuplicateHandlingRef.class).isOneOf(DuplicateHandlingMode.APPEND_SUFFIX);
        }
    }

    interface DuplicateHandlingRef extends Reference<DuplicateHandlingMode> {
    }

    static class MatchingCriterion implements PersistableSettings, WidgetGroup {

        MatchingCriterion() {
            this("", "");
        }

        MatchingCriterion(final String leftColumnName, final String rightColumnName) {
            m_leftTableColumn = leftColumnName;
            m_rightTableColumn = rightColumnName;
        }

        MatchingCriterion(final DefaultNodeSettingsContext context) {
            final var leftTable = context.getPortObjectSpec(0);
            final var rightTable = context.getPortObjectSpec(1);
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

        @HorizontalLayout
        interface Horizontal {

        }

        @ChoicesWidget(choicesProvider = LeftTableChoices.class)
        @Widget(title = "Top input ('left' table)", description = """
                Select the column from the top input table that should be used to compare with the column \
                selected for the bottom input.
                """)
        @Layout(Horizontal.class)
        String m_leftTableColumn;

        @ChoicesWidget(choicesProvider = RightTableChoices.class)
        @Widget(title = "Bottom input ('right' table)", description = """
                Select the column from the bottom input table that should be used to compare with the column \
                selected for the top input.
                """)
        @Layout(Horizontal.class)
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

    abstract static class TableChoices implements StringChoicesStateProvider {

        abstract int getInputPortIndex();

        @Override
        public String[] choices(final DefaultNodeSettingsContext context) {
            final var spec = context.getPortObjectSpec(getInputPortIndex());
            if (spec.isEmpty()) {
                return new String[0];
            }
            if (spec.get() instanceof DBDataPortObjectSpec dbSpec) {
                return dbSpec.getData().getKNIMETableSpec().getColumnNames();
            } else {
                throw new IllegalArgumentException("PortObjectSpec is not an instance of DBDataPortObjectSpec");
            }
        }
    }

    static class LeftTableChoices extends TableChoices {
        @Override
        int getInputPortIndex() {
            return 0;
        }
    }

    static class RightTableChoices extends TableChoices {
        @Override
        int getInputPortIndex() {
            return 1;
        }
    }

    private static final class DuplicateHandlingModeMigration implements NodeSettingsMigration<DuplicateHandlingMode> {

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

    private static class MatchingCriteriaMigration implements NodeSettingsMigration<MatchingCriterion[]> {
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

    private static final class JoinModeMigration implements NodeSettingsMigration<JoinMode> {

        private static final String KEY = "joinMode";

        private static JoinMode load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var joinType = JoinType.forLabel(settings.getString(KEY, JoinType.INNER_JOIN.toString()));
            return JoinMode.fromJoinType(joinType);
        }

        @Override
        public List<ConfigMigration<JoinMode>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(JoinModeMigration::load) //
                    .withMatcher(settings -> settings.containsKey(KEY)) //
                    .withDeprecatedConfigPath(KEY) //
                    .build());
        }

    }

    private static final class CompositionModeMigration implements NodeSettingsMigration<CompositionMode> {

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
