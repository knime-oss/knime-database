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
 *   28 Jan 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2;

import java.util.Optional;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.node.manipulation.common.NoLiveDBSessionMessageProvider;
import org.knime.database.node.manipulation.filter.DBFilterOperatorRegistry;
import org.knime.database.node.manipulation.filter.operators.FilterOperators;
import org.knime.database.node.manipulation.filter.parameters.DBFilterValueParameters;
import org.knime.database.node.util.AllDBColumnsProvider;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.experimental.dynamic.DynamicParameters;
import org.knime.node.parameters.experimental.persistence.booleanhelpers.DoNotPersistBoolean;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.HorizontalLayout;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;
import org.knime.node.parameters.widget.message.TextMessage;

/**
 * Node parameters for the DB Row Filter.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction") // webui
final class DBFilterRow2NodeParameters implements NodeParameters {

    @TextMessage(NoLiveDBSessionMessageProvider.class)
    Void m_noInputSpecMessage;

    DBFilterRow2NodeParameters() {
        m_predicates = new FilterCriterion[0];
    }

    DBFilterRow2NodeParameters(final NodeParametersInput context) {
        m_predicates = defaultPredicates(context);
    }

    private static FilterCriterion[] defaultPredicates(final NodeParametersInput context) {
        final var defaultCriterion = new FilterCriterion(context);
        return defaultCriterion.m_column == null ? new FilterCriterion[0] : new FilterCriterion[]{defaultCriterion};
    }

    @Override
    public void validate() throws InvalidSettingsException {
        for (final var criterion : m_predicates) {
            criterion.validate();
        }
    }

    enum Criteria {
            /** Match row if all criteria are satisfied. */
            @Label("All criteria")
            AND, //
            /** Match row if any criterion is satisfied. */
            @Label("Any criterion")
            OR;

        boolean isAnd() {
            return this == AND;
        }
    }

    @Widget(title = "Match row if matched by", description = """
            Match the row if all or any criteria match:
            <ul>
                <li><b>All criteria</b>: a row is matched if <i>all</i> of the criteria match
                (intersection of matches)</li>
                <li><b>Any criterion</b>: a row is matched if <i>at least one</i> of the
                criteria matches (union of matches)</li>
            </ul>
            """)
    @Effect(predicate = HasMultipleFilterConditions.class, type = EffectType.SHOW)
    @ValueSwitchWidget
    Criteria m_matchCriteria = Criteria.AND;

    static class FilterCriterion implements NodeParameters, DBRowFilterUtil.DBFilterCriterionSpec {

        /** Section for column+operator. */
        @HorizontalLayout
        interface ColumnOperator {
        }

        /** Actual value input. */
        @After(ColumnOperator.class)
        interface ValueInput {
        }

        @TextMessage(TypeMismatchMessageProvider.class)
        @Effect(predicate = DBRowFilterUtil.TypeMismatchDismissed.class, type = EffectType.HIDE)
        Void m_typeMismatchMessage;

        static final class TypeMismatchMessageProvider extends DBRowFilterUtil.AbstractTypeMismatchMessageProvider {
            @Override
            protected Optional<DataType> resolveColumnType(final NodeParametersInput context, final String column) {
                return DataTypeProvider.columnToDataType(context, column);
            }
        }

        @Widget(title = "Filter column", description = """
                The column on which to apply the filter.
                """)
        @ChoicesProvider(AllDBColumnsProvider.class)
        @Layout(ColumnOperator.class)
        @ValueReference(DBRowFilterUtil.SelectedColumnRef.class)
        String m_column; // only columns, no RowID or RowNumber possible

        @ValueProvider(DBRowFilterUtil.TypeMismatchDismissedProvider.class)
        @Persistor(DoNotPersistBoolean.class)
        @ValueReference(DBRowFilterUtil.TypeMismatchDismissed.class)
        boolean m_typeMismatchDismissed;

        /**
         * The type of the currently selected column when in a dialog, otherwise the type of the selected column the
         * last time the dialog was applied. {@code null} if no column is selected or the selected column is missing and
         * the dialog is opened.
         */
        @ValueProvider(DataTypeProvider.class)
        @ValueReference(DBRowFilterUtil.ColumnDataTypeRef.class) // Only used as a fallback in case of missing columns
        DataType m_columnType;

        static final class DataTypeProvider extends DBRowFilterUtil.AbstractDataTypeProvider {

            @Override
            protected Optional<DataType> resolveColumnType(final NodeParametersInput context, final String column) {
                return columnToDataType(context, column);
            }

            /**
             * Retrieves the data type for the given {@code null}-able column from the input table spec.
             *
             * The data type is unavailable if:
             *
             * <ul>
             * <li>The column selection is missing, i.e. {@code null}, e.g. when no column is selected.
             * <li>The input DB data spec is missing.
             * <li>The selected column is missing in the input spec.
             * </ul>
             *
             * @param context node parameters context
             * @param selectedColumn {@code null}-able selected column name
             * @return data type for selected column, or {@link Optional#empty()} if unavailable
             */
            static Optional<DataType> columnToDataType(final NodeParametersInput context,
                final String selectedColumn) {
                return context.getInPortSpec(0) //
                    .flatMap(spec -> spec instanceof DBDataPortObjectSpec dbSpec
                        ? Optional.of(dbSpec.getData().getKNIMETableSpec()) : Optional.empty()) //
                    .flatMap(tableSpec -> Optional.ofNullable(tableSpec.getColumnSpec(selectedColumn)))
                    .map(DataColumnSpec::getType);
            }
        }

        // We explicitly do not "reset" the current operator to one applicable for the current column data type,
        // in order to allow the user to switch between columns without resetting their operator selection.
        @ChoicesProvider(OperatorsProvider.class)
        @Widget(title = "Operator", description = "Select the filter operator to apply.")
        @Layout(ColumnOperator.class)
        @ValueReference(DBRowFilterUtil.OperatorIdRef.class)
        String m_operator = FilterOperators.EQUALS.id();

        static final class OperatorsProvider extends DBRowFilterUtil.AbstractOperatorsProvider {
            @Override
            protected Optional<DataType> resolveColumnType(final NodeParametersInput context, final String column) {
                return DataTypeProvider.columnToDataType(context, column);
            }
        }

        @Override
        public void validate() throws InvalidSettingsException {
            DBRowFilterUtil.validateCriterion(this);
        }

        FilterCriterion() {
            // no-arg constructor for persistence
        }

        @Override
        public String column() {
            return m_column;
        }

        @Override
        public DataType columnType() {
            return m_columnType;
        }

        @Override
        public String operatorId() {
            return m_operator;
        }

        @Override
        public DBFilterValueParameters parameters() {
            return m_parameters;
        }

        FilterCriterion(final NodeParametersInput ctx) {
            // auto-configuration
            final var lastColumn = ctx.getInPortSpec(0).flatMap(spec -> {
                if (spec instanceof DBDataPortObjectSpec dbSpec) {
                    return dbSpec.getData().getKNIMETableSpec().stream().reduce((f, s) -> s);
                }
                return Optional.empty();
            }).orElse(null);

            if (lastColumn == null) {
                return;
            }
            m_column = lastColumn.getName();
            m_columnType = lastColumn.getType();

            final var validOperatorIds = DBRowFilterUtil.getOperatorsForDataType(m_columnType, ctx)
                .map(DBFilterOperatorRegistry::toParamId) //
                .flatMap(Optional::stream) //
                .toList();
            if (!validOperatorIds.contains(FilterOperators.EQUALS.id()) && !validOperatorIds.isEmpty()) {
                m_operator = validOperatorIds.get(0);
            }

            final var dbType = DBRowFilterUtil.extractDbType(ctx);
            m_parameters =
                DBRowFilterUtil.toFilterValueParameters(m_operator, m_columnType, /*curr params*/null, dbType);
        }

        @Layout(ValueInput.class)
        @ValueReference(DBRowFilterUtil.CurrentFilterValueParametersRef.class)
        @DynamicParameters(value = FilterValueParametersProvider.class,
            widgetAppearingInNodeDescription = @Widget(title = "Filter value", description = """
                    The value to compare the column against. \
                    The type of input depends on the selected column's data type.
                    """))
        DBFilterValueParameters m_parameters;

        /**
         * Provider for dynamic filter value parameters based on operator and column type.
         */
        static final class FilterValueParametersProvider extends DBRowFilterUtil.AbstractFilterValueParametersProvider {
            @Override
            protected Optional<DataType> resolveColumnType(final NodeParametersInput context, final String column) {
                return DataTypeProvider.columnToDataType(context, column);
            }
        }

    }

    interface PredicatesRef extends ParameterReference<FilterCriterion[]> {
    }

    static final class HasMultipleFilterConditions implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final EffectPredicateProvider.PredicateInitializer i) {
            return i.getArray(PredicatesRef.class).hasMultipleItems();
        }
    }

    static final class DefaultFilterCriterionProvider implements StateProvider<FilterCriterion> {
        @Override
        public void init(final StateProvider.StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public FilterCriterion computeState(final NodeParametersInput context) {
            // TODO UIEXT-2448: ArrayWidget default-value providers cannot suppress item creation by returning null.
            // The frontend falls back to schema defaults and still adds an element, so the "Add" path cannot mirror
            // the empty-array construction above until core-ui offers a dedicated way to block adding an item.
            return new FilterCriterion(context);
        }
    }

    @Widget(title = "Filter criteria", description = "The list of criteria that should be filtered on.")
    @ArrayWidget(elementTitle = "Criterion", showSortButtons = true, addButtonText = "Add filter criterion",
        elementDefaultValueProvider = DefaultFilterCriterionProvider.class)
    @ValueReference(PredicatesRef.class)
    FilterCriterion[] m_predicates = new FilterCriterion[0];

}
