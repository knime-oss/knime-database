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
 *   19 Mar 2026 (Paul Baernreuther, KNIME GmbH, Germany): created
 */

package org.knime.database.node.manipulation.pivot;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.knime.base.node.preproc.groupby.Sections;
import org.knime.base.node.preproc.pivot.Pivot2NodeModel.ColNameOption;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.PersistArray;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.function.aggregation.parameters.InputColumnsProvider;
import org.knime.database.node.manipulation.ColumnNamePolicy;
import org.knime.database.node.manipulation.groupby.common.ManualAggregatorElement;
import org.knime.database.node.manipulation.groupby.common.ManualAggregatorsArrayPersistor;
import org.knime.database.node.util.AllDBColumnsProvider;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Before;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.migration.LoadDefaultsForAbsentFields;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.persistence.legacy.LegacyStringFilter;
import org.knime.node.parameters.persistence.legacy.LegacyStringFilter.ColumnBasedExclListProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.updates.util.BooleanReference;
import org.knime.node.parameters.widget.choices.ChoicesStateProvider;
import org.knime.node.parameters.widget.choices.ColumnChoicesProvider;
import org.knime.node.parameters.widget.choices.TypedStringChoice;
import org.knime.node.parameters.widget.message.TextMessage;
import org.knime.node.parameters.widget.message.TextMessage.MessageType;

/**
 * WebUI node parameters for the DB Pivot node.
 *
 * @author Paul Baernreuther, KNIME GmbH, Germany
 */
@LoadDefaultsForAbsentFields
@SuppressWarnings("restriction")
final class DBPivotNodeParameters implements NodeParameters {

    /* ===== Sections ===== */

    @Section(title = "Groups")
    interface GroupsSection {
    }

    @Section(title = "Pivots")
    @After(GroupsSection.class)
    @Before(Sections.Aggregation.class)
    interface PivotsSection {
    }

    /* ===== Parameter References ===== */

    interface GroupByColumnsRef extends ParameterReference<LegacyStringFilter> {
    }

    interface PivotColumnsRef extends ParameterReference<LegacyStringFilter> {
    }

    /* ===== DB Session Warning ===== */

    @TextMessage(NoDBSessionMessageProvider.class)
    Void m_noDBSessionMessage;

    /* ===== Group Columns ===== */

    @Persist(configKey = "groupByColumns")
    @Modification(GroupByColumnsModification.class)
    @ValueReference(GroupByColumnsRef.class)
    @Layout(GroupsSection.class)
    LegacyStringFilter m_groupByColumns = new LegacyStringFilter(new String[0], new String[0]);

    static class AllDBColumnsExclListProvider extends ColumnBasedExclListProvider {
        @Override
        public Class<? extends ChoicesStateProvider<TypedStringChoice>> getChoicesProviderClass() {
            return AllDBColumnsProvider.class;
        }
    }

    static final class GroupByAlwaysIncludeAllColumnsRef implements BooleanReference {
    }

    static final class GroupByColumnsModification extends LegacyStringFilter.LegacyStringFilterModification {
        GroupByColumnsModification() {
            super(false, "Group columns", """
                    Select one or more columns according to which the group rows are created.
                    """, "Group columns", "Available columns", AllDBColumnsProvider.class, null,
                AllDBColumnsExclListProvider.class, GroupByAlwaysIncludeAllColumnsRef.class, null);
        }
    }

    /* ===== Pivot Columns ===== */

    @Persist(configKey = "pivotColumns")
    @Modification(PivotColumnsModification.class)
    @ValueReference(PivotColumnsRef.class)
    @Layout(PivotsSection.class)
    LegacyStringFilter m_pivotColumns = new LegacyStringFilter(new String[0], new String[0]);

    static final class PivotInclListRef implements ParameterReference<String[]> {
    }

    static final class PivotExclListProvider extends AllDBColumnsExclListProvider {

        @Override
        protected Class<? extends ParameterReference<String[]>> getInclListRefClass() {
            return PivotInclListRef.class;
        }
    }

    /**
     * In contrast to the Pivot node, the DB Pivot node allows selecting group-by columns as pivot columns.
     */
    static final class PivotColumnsModification extends LegacyStringFilter.LegacyStringFilterModification {
        PivotColumnsModification() {
            super(false, "Pivot columns", """
                    Select one or more columns according to which the pivot columns are created.
                    """, "Pivot columns", "Available columns", AllDBColumnsProvider.class, null,
                PivotExclListProvider.class, PivotInclListRef.class);
        }
    }

    /* ===== Manual Aggregation ===== */

    @Layout(Sections.Aggregation.class)
    @Widget(title = "Aggregation", description = """
            Select one or more columns for aggregation from the available
            columns list. Change the aggregation method in the Aggregation
            column of the table. You can add the same column multiple
            times.
            """)
    @Modification(PivotManualAggregatorModification.class)
    @ArrayWidget(addButtonText = "Add aggregation",
        elementDefaultValueProvider = PivotDefaultManualAggregatorProvider.class)
    @PersistArray(ManualAggregatorsArrayPersistor.class)
    ManualAggregatorElement[] m_manualAggregators = new ManualAggregatorElement[0];

    @Persist(configKey = ManualAggregatorsArrayPersistor.CFG_VALIDATE_AGGREGATION_COLUMNS)
    boolean m_validateAggregationColumns = true;

    static final class PivotManualAggregatorModification extends ManualAggregatorElement.SelectedColumnModifier {
        PivotManualAggregatorModification() {
            super(NonGroupNonPivotDBColumnsProvider.class);
        }
    }

    static final class PivotDefaultManualAggregatorProvider
        extends ManualAggregatorElement.DefaultManualAggregatorElementProvider {
        PivotDefaultManualAggregatorProvider() {
            super(NonGroupNonPivotDBColumnsProvider.class);
        }
    }

    /* ===== Advanced Settings / Output ===== */

    @Widget(title = "Column name", description = """
            The name of the resulting pivot column(s) depends on the selected naming schema.
            """)
    @Layout(Sections.Output.class)
    @Persistor(ColNameOptionPersistor.class)
    ColNameOption m_colNameOption = ColNameOption.PIV_FIRST_AGG_LAST;

    @Widget(title = "Aggregation name", description = """
            The name of the resulting aggregation column(s) depends on the selected naming schema.
            """)
    @Layout(Sections.Output.class)
    @Persistor(AggregationNamePolicyPersistor.class)
    ColumnNamePolicy m_aggregationNamePolicy = ColumnNamePolicy.getDefault();

    /* ===== Column Providers ===== */

    /**
     * All DB input columns except those selected as group-by or pivot columns.
     */
    static final class NonGroupNonPivotDBColumnsProvider implements ColumnChoicesProvider {

        private Supplier<LegacyStringFilter> m_groupBySupplier;

        private Supplier<LegacyStringFilter> m_pivotSupplier;

        @Override
        public void init(final StateProviderInitializer initializer) {
            ColumnChoicesProvider.super.init(initializer);
            m_groupBySupplier = initializer.computeFromValueSupplier(GroupByColumnsRef.class);
            m_pivotSupplier = initializer.computeFromValueSupplier(PivotColumnsRef.class);
        }

        @Override
        public List<DataColumnSpec> columnChoices(final NodeParametersInput context) {
            final var excluded =
                Arrays.stream(m_groupBySupplier.get().m_twinList.m_inclList).collect(Collectors.toSet());
            excluded.addAll(Arrays.asList(m_pivotSupplier.get().m_twinList.m_inclList));
            return InputColumnsProvider.allAt(0).except(col -> excluded.contains(col.getName())).columnChoices(context);
        }
    }

    /* ===== Persistors ===== */

    /**
     * Persists {@link ColNameOption} under the config key {@code "columnNamePolicy"}. Note: in DB Pivot, this key
     * stores the pivot column naming option, not the aggregation naming policy.
     */
    static final class ColNameOptionPersistor implements NodeParametersPersistor<ColNameOption> {

        private static final String CFG_KEY = "columnNamePolicy";

        @Override
        public ColNameOption load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var value = settings.getString(CFG_KEY, ColNameOption.PIV_FIRST_AGG_LAST.toString());
            return ColNameOption.getEnum(value);
        }

        @Override
        public void save(final ColNameOption param, final NodeSettingsWO settings) {
            settings.addString(CFG_KEY, param.toString());
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{CFG_KEY}};
        }
    }

    /**
     * Persists {@link ColumnNamePolicy} under the config key {@code "aggregationNamePolicy"}.
     */
    static final class AggregationNamePolicyPersistor implements NodeParametersPersistor<ColumnNamePolicy> {

        private static final String CFG_KEY = "aggregationNamePolicy";

        @Override
        public ColumnNamePolicy load(final NodeSettingsRO settings) throws InvalidSettingsException {
            return ColumnNamePolicy
                .getPolicy4Label(settings.getString(CFG_KEY, ColumnNamePolicy.getDefault().getLabel()));
        }

        @Override
        public void save(final ColumnNamePolicy param, final NodeSettingsWO settings) {
            settings.addString(CFG_KEY, param.getLabel());
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{CFG_KEY}};
        }
    }

    /**
     * Shows a warning when no live DB session is available.
     */
    private static final class NoDBSessionMessageProvider implements StateProvider<Optional<TextMessage.Message>> {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
        }

        @Override
        public Optional<TextMessage.Message> computeState(final NodeParametersInput context) {
            final var spec = context.getInPortSpec(0).orElse(null);
            if (spec == null) {
                return Optional.of(new TextMessage.Message("Live database connection required",
                    "To configure the node, a live database connection is required."
                        + " If the input port is not already connected, connect a DB Table port"
                        + " and execute the upstream nodes to establish a live database connection.",
                    MessageType.WARNING));
            }
            if (spec instanceof DBDataPortObjectSpec dbSpec && !dbSpec.isSessionExists()) {
                return Optional.of(new TextMessage.Message("No live database session available",
                    "The connected database session is not available. Execute the upstream nodes.",
                    MessageType.WARNING));
            }
            return Optional.empty();
        }
    }
}
