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

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.data.filter.row.dialog.model.Operator;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.ClassIdStrategy;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DefaultClassIdStrategy;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DynamicParameters;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DynamicParameters.DynamicParametersProvider;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.extensions.filtervalue.builtin.EqualsOperator;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.booleanhelpers.DoNotPersistBoolean;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.DBType;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.node.manipulation.filter.row2.parameters.DBFilterValueParameters;
import org.knime.database.node.util.AllDBColumnsProvider;
import org.knime.database.node.util.PortObjectSpecHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSessionSummary;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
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
import org.knime.node.parameters.updates.internal.StateProviderInitializerInternal;
import org.knime.node.parameters.updates.util.BooleanReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.StringChoice;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;
import org.knime.node.parameters.widget.message.TextMessage;
import org.knime.node.parameters.widget.message.TextMessage.MessageType;

/**
 * Node parameters for the DB Row Filter.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction") // webui
final class DBFilterRow2NodeParameters implements NodeParameters {

    @TextMessage(NoInputSpecMessageProvider.class)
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
            @Label("All criteria")
            AND, //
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

    static class FilterCriterion implements NodeParameters {

        interface Conditions {
            /** Section for column+operator. */
            @HorizontalLayout
            interface ColumnOperator {
                /** Section for column. */
                interface Column {
                }

                /** Section for operator. */
                interface Operator {
                }
            }

            /** Any modifiers to the operator go here, e.g. case-sensitivity. */
            interface Modifier {
            }

            /** Actual value input. */
            interface ValueInput {
            }
        }

        @TextMessage(TypeMismatchMessageProvider.class)
        @Effect(predicate = TypeMismatchDismissed.class, type = EffectType.HIDE)
        Void m_typeMismatchMessage;

        /**
         * Shows an error when the configured criterion's column type differs from what the connected database currently
         * exposes. For example, when a database does not support DATE and maps the column to TIMESTAMP instead.
         *
         * The message is only relevant while the dialog still edits the same configured column. Once the user picks a
         * different column manually, the mismatch is considered dismissed for the remainder of that dialog session and
         * must no longer be shown as an error for later selections.
         */
        static final class TypeMismatchMessageProvider implements StateProvider<Optional<TextMessage.Message>> {

            private Supplier<String> m_selectedColumn;

            private Supplier<DataType> m_configuredColumnTypeAtOpen;

            @Override
            public void init(final StateProviderInitializer initializer) {
                initializer.computeBeforeOpenDialog();
                m_selectedColumn = initializer.getValueSupplier(SelectedColumnRef.class);
                m_configuredColumnTypeAtOpen = initializer.getValueSupplier(ColumnDataTypeRef.class);
            }

            @Override
            public Optional<TextMessage.Message> computeState(final NodeParametersInput context) {
                final var selectedColumn = m_selectedColumn.get();
                if (selectedColumn == null) {
                    return Optional.empty();
                }
                final var configuredColumnType = m_configuredColumnTypeAtOpen.get();
                if (configuredColumnType == null) {
                    return Optional.empty();
                }
                return DataTypeProvider.columnToDataType(context, selectedColumn) //
                    .filter(liveType -> !liveType.equals(configuredColumnType)) //
                    .map(liveType -> new TextMessage.Message( //
                        "Column type has changed", //
                        ("Column \"%s\" was configured for type \"%s\", but the connected database provides it as "
                            + "\"%s\". Reconfigure the filter value based on the new type, or select a different "
                            + "column.").formatted(selectedColumn, configuredColumnType.getName(), liveType.getName()),
                        MessageType.ERROR));
            }
        }

        @Widget(title = "Filter column", description = """
                The column on which to apply the filter.
                """)
        @ChoicesProvider(AllDBColumnsProvider.class)
        @Layout(Conditions.ColumnOperator.Column.class)
        @ValueReference(SelectedColumnRef.class)
        String m_column; // only columns, no RowID or RowNumber possible

        static final class SelectedColumnRef implements ParameterReference<String> {
        }

        @ValueProvider(TypeMismatchDismissedProvider.class)
        @Persistor(DoNotPersistBoolean.class)
        @ValueReference(TypeMismatchDismissed.class)
        boolean m_typeMismatchDismissed;

        static final class TypeMismatchDismissed implements BooleanReference {
        }

        /**
         * Once the user manually changes the column selection, the type-mismatch warning is considered dismissed for
         * the remainder of the dialog session.
         */
        static final class TypeMismatchDismissedProvider implements StateProvider<Boolean> {

            @Override
            public void init(final StateProviderInitializer initializer) {
                initializer.computeOnValueChange(SelectedColumnRef.class);
                ((StateProviderInitializerInternal)initializer).computeAfterApplyDialog();
            }

            @Override
            public Boolean computeState(final NodeParametersInput context) {
                return Boolean.TRUE;
            }
        }

        /**
         * The type of the currently selected column when in a dialog, otherwise the type of the selected column the
         * last time the dialog was applied. {@code null} if no column is selected or the selected column is missing and
         * the dialog is opened.
         */
        @ValueProvider(DataTypeProvider.class)
        @ValueReference(ColumnDataTypeRef.class) // Only used as a fallback in case of missing columns
        DataType m_columnType;

        static final class ColumnDataTypeRef implements ParameterReference<DataType> {
        }

        static final class DataTypeProvider implements StateProvider<DataType> {

            /**
             * Supplier for nullable selected column, e.g. when created without connected input port or missing input
             * spec (DB session).
             */
            private Supplier<String> m_selectedColumn;

            @Override
            public void init(final StateProviderInitializer initializer) {
                initializer.computeBeforeOpenDialog();
                m_selectedColumn = initializer.computeFromValueSupplier(SelectedColumnRef.class);
            }

            @Override
            public DataType computeState(final NodeParametersInput context) throws StateComputationFailureException {
                final var selectedColumn = m_selectedColumn.get();
                return DataTypeProvider.columnToDataType(context, selectedColumn)
                    // setting `null` would clear the previously known data type
                    // (from the last time the dialog was applied successfully)
                    // by throwing the exception, we abort updating the data type, keeping the previous value
                    .orElseThrow(StateComputationFailureException::new);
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
            static Optional<DataType> columnToDataType(final NodeParametersInput context, final String selectedColumn) {
                return context.getInPortSpec(0) //
                    .flatMap(spec -> spec instanceof DBDataPortObjectSpec dbSpec
                        ? Optional.of(dbSpec.getData().getKNIMETableSpec()) : Optional.empty()) //
                    .flatMap(tableSpec -> Optional.ofNullable(tableSpec.getColumnSpec(selectedColumn)))
                    .map(DataColumnSpec::getType);
            }
        }

        static final class OperatorsProvider implements StringChoicesProvider {

            private Supplier<String> m_selectedColumn;

            private Supplier<DataType> m_previousDataType;

            @Override
            public void init(final StateProviderInitializer initializer) {
                initializer.computeBeforeOpenDialog();
                m_selectedColumn = initializer.computeFromValueSupplier(SelectedColumnRef.class);
                m_previousDataType = initializer.getValueSupplier(ColumnDataTypeRef.class);
            }

            @Override
            public List<StringChoice> computeState(final NodeParametersInput context) {
                final var selectedColumn = m_selectedColumn.get();
                final var dataType = DataTypeProvider.columnToDataType(context, selectedColumn)
                    .orElseGet(m_previousDataType::get);
                if (dataType == null) {
                    return List.of();
                }
                return getOperatorsForDataType(dataType, context) //
                    .map(op -> DBFilterOperatorRegistry.toParamId(op)
                        .map(uiId -> new StringChoice(uiId, op.getName())))
                    .flatMap(Optional::stream) //
                    // will also be empty if session unavailable
                    .toList();
            }

            /**
             * Gets the operators applicable for the given data type using the DB operator registry for the connected DB
             * type. Uses the serialized session summary so this works even for stale sessions. Returns an empty stream
             * when no DB port spec or session summary is available.
             *
             * @param dataType {@code null}able data type to get operators for
             * @param context node parameters input context providing access to the DB spec
             * @return stream of operators filtered by appropriateness for the data type, or empty if unavailable
             */
            private static Stream<Operator> getOperatorsForDataType(final DataType dataType,
                final NodeParametersInput context) {
                return context.getInPortSpec(0).flatMap(spec -> getDBDataPortObjectSpec(spec, false))
                    .flatMap(dbSpec -> dbSpec.getSessionSummary().map(DBSessionSummary::getDBType)) //
                    .map(DBOperatorRegistry::getInstance) //
                    .map(registry -> registry.findRegisteredOperators(dataType).stream()) //
                    .orElseGet(Stream::of);
            }

            /**
             * Gets the {@link DBDataPortObjectSpec} from a {@link PortObjectSpec}.
             *
             * @param spec the port object spec
             * @param requireDBSession whether a valid DB session is required
             *
             * @return the DB data port object spec, or empty if not available
             */
            private static Optional<DBDataPortObjectSpec> getDBDataPortObjectSpec(final PortObjectSpec spec,
                final boolean requireDBSession) {
                try {
                    // this throws if requireDBSession is true and no valid session is available, or if spec is null
                    return Optional.of(PortObjectSpecHelper.asDBDataPortObjectSpec(spec, true, requireDBSession));
                } catch (final InvalidSettingsException ex) { // NOSONAR we want to map to empty
                    return Optional.empty(); // map to empty
                }
            }
        }

        // We explicitly do not "reset" the current operator to one applicable for the current column data type,
        // in order to allow the user to switch between columns without resetting their operator selection.
        @ChoicesProvider(OperatorsProvider.class)
        @Widget(title = "Operator", description = "Select the filter operator to apply.")
        @Layout(Conditions.ColumnOperator.Operator.class)
        @ValueReference(OperatorIdRef.class)
        String m_operator = EqualsOperator.ID;

        static class OperatorIdRef implements ParameterReference<String> {
        }

        @Override
        public void validate() throws InvalidSettingsException {
            if (StringUtils.isBlank(m_column)) {
                throw new InvalidSettingsException("Filter column must not be empty.");
            }
            if (m_columnType == null) {
                throw new InvalidSettingsException("Missing column \"%s\" of unknown type. ".formatted(m_column)
                    + "Execute predecessor node(s) first or choose a different column.");
            }
            final var operator = DBFilterOperatorRegistry.getOperator(m_operator, m_columnType, null);
            if (operator.isEmpty()) {
                throw new InvalidSettingsException("Unknown filter operator \"%s\".".formatted(m_operator));
            }
            if (operator.get().parameterResolution() instanceof DBFilterOperatorRegistry.Unsupported) {
                throw new InvalidSettingsException(
                    "Filter operator \"%s\" is not supported for column \"%s\" of type \"%s\".".formatted(m_operator,
                        m_column, m_columnType.getName()));
            }
            if (m_parameters != null) {
                m_parameters.validate();
            } else {
                if (operator.get().parameterResolution() instanceof DBFilterOperatorRegistry.Parameterized) {
                    throw new InvalidSettingsException("Filter value is missing for operator \"%s\" on column \"%s\"."
                        .formatted(m_operator, m_column));
                }
            }
        }

        FilterCriterion() {
            // no-arg constructor for persistence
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

            final var validOperatorIds = OperatorsProvider.getOperatorsForDataType(m_columnType, ctx)
                .map(DBFilterOperatorRegistry::toParamId) //
                .flatMap(Optional::stream) //
                .toList();
            if (!validOperatorIds.contains(EqualsOperator.ID) && !validOperatorIds.isEmpty()) {
                m_operator = validOperatorIds.get(0);
            }

            final var dbType = FilterValueParametersProvider.extractDbType(ctx);
            m_parameters =
                FilterValueParametersProvider.toNewParameters(m_operator, m_columnType, /*curr params*/null, dbType);
        }

        @Layout(Conditions.ValueInput.class)
        @ValueReference(CurrentFilterValueParametersRef.class)
        @DynamicParameters(value = FilterValueParametersProvider.class,
            widgetAppearingInNodeDescription = @Widget(title = "Filter value", description = """
                    The value to compare the column against. \
                    The type of input depends on the selected column's data type.
                    """))
        DBFilterValueParameters m_parameters;

        static final class CurrentFilterValueParametersRef implements ParameterReference<DBFilterValueParameters> {
        }

        /**
         * Provider for dynamic filter value parameters based on operator and column type.
         */
        static final class FilterValueParametersProvider implements DynamicParametersProvider<DBFilterValueParameters> {

            private Supplier<String> m_currentOperatorId;

            private Supplier<DBFilterValueParameters> m_currentValue;

            private Supplier<String> m_selectedColumn;

            private Supplier<DataType> m_storedOrPreviousType;

            @Override
            public void init(final StateProviderInitializer initializer) {
                initializer.computeBeforeOpenDialog();
                m_currentOperatorId = initializer.computeFromValueSupplier(OperatorIdRef.class);
                m_currentValue = initializer.getValueSupplier(CurrentFilterValueParametersRef.class);
                // Re-compute the parameters whenever the column selection changes.
                m_selectedColumn = initializer.computeFromValueSupplier(SelectedColumnRef.class);
                // The stored/previous type acts as a fallback when the column cannot be resolved from the live
                // spec (e.g. no active DB session or column no longer in the schema).
                m_storedOrPreviousType = initializer.getValueSupplier(ColumnDataTypeRef.class);
            }

            @Override
            public ClassIdStrategy<DBFilterValueParameters> getClassIdStrategy() {
                return new DefaultClassIdStrategy<>(DBFilterOperatorRegistry.getAllParameterClasses());
            }

            @Override
            public DBFilterValueParameters computeParameters(final NodeParametersInput input)
                throws StateComputationFailureException {
                final var dbType = extractDbType(input);
                if (dbType == null) {
                    // No live DB session: abort computation to preserve the stored parameters.
                    // Without a session we cannot determine dialect-specific parameter class overrides,
                    // so returning a freshly computed result might silently drop dialect-specific configuration.
                    throw new StateComputationFailureException();
                }
                // Always prefer the live column type from the input spec so that a type change (e.g. a database
                // that maps DATE to TIMESTAMP) is reflected immediately when the dialog opens. Fall back to the
                // stored type when the column cannot be resolved (no live session, column removed, etc.).
                final var dataType = DataTypeProvider.columnToDataType(input, m_selectedColumn.get())
                    .orElseGet(m_storedOrPreviousType::get);
                if (dataType == null) {
                    throw new StateComputationFailureException();
                }
                final var currentOperatorId = m_currentOperatorId.get();
                final var currentParameters = m_currentValue.get();
                return toNewParameters(currentOperatorId, dataType, currentParameters, dbType);
            }

            /**
             * Extracts the {@link DBType} from the input port spec, or {@code null} if unavailable. Uses the serialized
             * session summary so this works even for stale sessions.
             */
            static DBType extractDbType(final NodeParametersInput input) {
                return input.getInPortSpec(0) //
                    .flatMap(spec -> spec instanceof DBDataPortObjectSpec dbSpec
                        ? dbSpec.getSessionSummary().map(DBSessionSummary::getDBType) : Optional.empty()) //
                    .orElse(null);
            }

            /**
             * Computes filter value parameters for the given operator, data type, and current value.
             *
             * @param currentOperatorId the current operator UI ID
             * @param dataType the data type
             * @param currentValue the current filter value parameters, may be {@code null}
             * @param dbType the database type for dialect-specific parameter class overrides, may be {@code null}
             * @return the computed filter value parameters, or {@code null} if the operator is parameterless,
             *         unsupported for the type, or unknown
             * @throws StateComputationFailureException if the data type is {@code null} and the operator requires
             *             parameters
             */
            static DBFilterValueParameters toNewParameters(final String currentOperatorId, final DataType dataType,
                final DBFilterValueParameters currentValue, final DBType dbType) {
                final var operator = DBFilterOperatorRegistry.getOperator(currentOperatorId, dataType, dbType);
                if (operator.isEmpty()) {
                    return null;
                }
                if (!(operator.get().parameterResolution() //
                        instanceof DBFilterOperatorRegistry.Parameterized parameterized)) {
                    return null;
                }
                final var targetClass = parameterized.nodeParameterClass();
                if (currentValue != null && currentValue.getClass().equals(targetClass)) {
                    return currentValue;
                }
                DBFilterValueParameters newInstance;
                try {
                    final var constructor = targetClass.getDeclaredConstructor();
                    constructor.setAccessible(true); // NOSONAR
                    newInstance = constructor.newInstance();
                } catch (NoSuchMethodException | SecurityException | InstantiationException | IllegalAccessException
                        | IllegalArgumentException | InvocationTargetException e) {
                    throw new IllegalStateException(
                        "Could not instantiate DBFilterValueParameters of type " + targetClass, e);
                }
                if (currentValue != null) {
                    newInstance.applyStash(currentValue.stash());
                }
                return newInstance;
            }
        }

    }

    interface PredicatesRef extends ParameterReference<FilterCriterion[]> {
    }

    static final class HasMultipleFilterConditions implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getArray(PredicatesRef.class).hasMultipleItems();
        }
    }

    static final class DefaultFilterCriterionProvider implements StateProvider<FilterCriterion> {
        @Override
        public void init(final StateProviderInitializer initializer) {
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

    static final class NoInputSpecMessageProvider implements StateProvider<Optional<TextMessage.Message>> {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
        }

        @Override
        public Optional<TextMessage.Message> computeState(final NodeParametersInput context) {
            final var spec = context.getInPortSpec(0).orElse(null);
            // we cannot distinguish the case that there is no input connection (unconnected port)
            // and that the upstream node is not propagating a spec (e.g. because it does not know the output table spec
            // yet)
            if (spec == null) {
                return Optional.of(new TextMessage.Message("Live database connection required",
                    "To configure the node, a live database connection is required. If the input port is not already "
                        + "connected, connect a DB Table port and execute the upstream nodes to establish a "
                        + "live database connection.",
                    MessageType.WARNING));
            }
            return Optional.empty();
        }
    }
}
