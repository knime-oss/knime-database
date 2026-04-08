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
 *   Apr 7, 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.data.filter.row.dialog.component.DefaultGroupTypes;
import org.knime.base.data.filter.row.dialog.model.ColumnSpec;
import org.knime.base.data.filter.row.dialog.model.Condition;
import org.knime.base.data.filter.row.dialog.model.Group;
import org.knime.base.data.filter.row.dialog.model.Node;
import org.knime.base.data.filter.row.dialog.model.Operation;
import org.knime.base.data.filter.row.dialog.model.Operator;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.util.CheckUtils;
import org.knime.database.DBType;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.node.manipulation.filter.DBFilterOperatorRegistry;
import org.knime.database.node.manipulation.filter.parameters.DBFilterValueParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.experimental.dynamic.ClassIdStrategy;
import org.knime.node.parameters.experimental.dynamic.DefaultClassIdStrategy;
import org.knime.node.parameters.experimental.dynamic.DynamicParameters.DynamicParametersProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateComputationAbortException;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.internal.StateProviderInitializerInternal;
import org.knime.node.parameters.updates.util.BooleanReference;
import org.knime.node.parameters.widget.choices.StringChoice;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;
import org.knime.node.parameters.widget.message.TextMessage;

/**
 * Shared utility for the row-filter-based DB nodes: the DB Row Filter and the DB Row Deleter. Provides shared logic for
 * filter criterion validation, parameter instantiation, and conversion to the legacy {@link Node} tree structure
 * required by DB agents (e.g. {@link org.knime.database.agent.deletefilter.DBDeleteFilter},
 * {@link org.knime.database.agent.rowfilter.DBRowFilter}).
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 *
 * @since 5.12
 */
public final class DBRowFilterUtil {

    private DBRowFilterUtil() {
        // utility class
    }

    /**
     * Common view over a single filter criterion, implemented by the {@code FilterCriterion} classes of both
     * {@code DBFilterRow2NodeParameters} and {@code DBRowDeleterNodeParameters}.
     */
    public interface DBFilterCriterionSpec {
        /**
         * @return the column name
         */
        String column();

        /**
         * @return the column data type
         */
        DataType columnType();

        /**
         * @return the operator parameter ID (see {@link DBFilterOperatorRegistry})
         */
        String operatorId();

        /**
         * @return the filter value parameters, or {@code null} if the operator is parameterless
         */
        DBFilterValueParameters parameters();
    }

    /**
     * Validates the given filter criterion: checks that the column, column type, operator and parameters are all
     * consistent.
     *
     * @param criterion the criterion to validate
     * @throws InvalidSettingsException if the criterion is invalid
     */
    public static void validateCriterion(final DBFilterCriterionSpec criterion) throws InvalidSettingsException {
        if (StringUtils.isBlank(criterion.column())) {
            throw new InvalidSettingsException("Filter column must not be empty.");
        }
        if (criterion.columnType() == null) {
            throw new InvalidSettingsException("Missing column \"%s\" of unknown type. ".formatted(criterion.column())
                + "Execute predecessor node(s) first or choose a different column.");
        }
        final var operator = DBFilterOperatorRegistry.getOperator(criterion.operatorId(), criterion.columnType(), null);
        if (operator.isEmpty()) {
            throw new InvalidSettingsException("Unknown filter operator \"%s\".".formatted(criterion.operatorId()));
        }
        if (operator.get().parameterResolution() instanceof DBFilterOperatorRegistry.Unsupported) {
            throw new InvalidSettingsException(
                "Filter operator \"%s\" is not supported for column \"%s\" of type \"%s\"."
                    .formatted(criterion.operatorId(), criterion.column(), criterion.columnType().getName()));
        }
        if (criterion.parameters() != null) {
            criterion.parameters().validate();
        } else if (operator.get().parameterResolution() instanceof DBFilterOperatorRegistry.Parameterized) {
            throw new InvalidSettingsException("Filter value is missing for operator \"%s\" on column \"%s\"."
                .formatted(criterion.operatorId(), criterion.column()));
        }
    }

    /**
     * Instantiates or transfers filter value parameters for the given operator, column type, and optional DB type.
     * Returns the current value unchanged if it already matches the target class. Returns {@code null} for
     * parameterless or unknown operators.
     *
     * @param currentOperatorId the operator parameter ID
     * @param dataType the column data type
     * @param currentValue the currently configured parameters, or {@code null}
     * @param dbType the DB type for dialect-specific parameter class overrides, may be {@code null}
     * @return new or transferred parameters, or {@code null} if the operator is parameterless
     */
    public static DBFilterValueParameters toFilterValueParameters(final String currentOperatorId,
        final DataType dataType, final DBFilterValueParameters currentValue, final DBType dbType) {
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
        final DBFilterValueParameters newInstance;
        try {
            final var constructor = targetClass.getDeclaredConstructor();
            constructor.setAccessible(true); // NOSONAR
            newInstance = constructor.newInstance();
        } catch (NoSuchMethodException | SecurityException | InstantiationException | IllegalAccessException
                | IllegalArgumentException | InvocationTargetException e) {
            throw new IllegalStateException("Could not instantiate DBFilterValueParameters of type " + targetClass, e);
        }
        if (currentValue != null) {
            newInstance.applyStash(currentValue.stash());
        }
        return newInstance;
    }

    /**
     * Converts the given filter criteria to a legacy {@link Node} tree.
     *
     * @param predicates the filter criteria -- must be non-null and non-empty
     * @param isAnd {@code true} for AND matching, {@code false} for OR -- only used when there are multiple predicates
     * @return the root node of the legacy condition tree
     * @throws InvalidSettingsException if any predicate references an unknown operator
     */
    // NOSONAR: boolean flag is intentional - it controls AND/OR grouping, splitting it into two methods adds no clarity
    public static Node convertToLegacyNode(final DBFilterCriterionSpec[] predicates, // NOSONAR
        final boolean isAnd) throws InvalidSettingsException {
        CheckUtils.checkArgument(predicates != null && predicates.length > 0, "No filter criteria specified");
        if (predicates.length == 1) {
            return new Node(convertToLegacyCondition(predicates[0], 1));
        }

        final var group = new Group(0);
        group.setType(isAnd ? DefaultGroupTypes.AND : DefaultGroupTypes.OR);
        final var groupNode = new Node(group);
        var conditionId = 1;
        for (final var criterion : predicates) {
            groupNode.addChild(new Node(convertToLegacyCondition(criterion, conditionId)));
            conditionId++;
        }
        return groupNode;
    }

    private static Condition convertToLegacyCondition(final DBFilterCriterionSpec criterion, final int id)
        throws InvalidSettingsException {
        final var condition = new Condition(id);
        condition.setColumnSpec(new ColumnSpec(criterion.column(), criterion.columnType()));
        final var operator = DBFilterOperatorRegistry.toDBOperator(criterion.operatorId()).orElseThrow(
            () -> new InvalidSettingsException("Unknown filter operator \"%s\"".formatted(criterion.operatorId())));
        condition.setOperation(new Operation(operator,
            criterion.parameters() == null ? new String[0] : criterion.parameters().toStringValues()));
        return condition;
    }

    // =========================================================================
    // Shared ParameterReference classes and TypeMismatchDismissedProvider
    // =========================================================================

    /** Reference for the currently selected filter column name. */
    public static final class SelectedColumnRef implements ParameterReference<String> {
    }

    /** Reference to signal the type-mismatch warning was dismissed by a column change or dialog apply. */
    public static final class TypeMismatchDismissed implements BooleanReference {
    }

    /**
     * Sets {@link TypeMismatchDismissed} to {@code true} when the user changes the column selection or applies the
     * dialog, dismissing the type-mismatch warning for the remainder of the session.
     */
    public static final class TypeMismatchDismissedProvider extends AbstractTypeMismatchDismissedProvider<Boolean> {

        @Override
        public Boolean computeState(final NodeParametersInput context) {
            return Boolean.TRUE;
        }
    }

    /**
     * Resets the type-mismatch dismissed state when the selected column changes.
     *
     * @param <T> the type of state this provider computes
     */
    public abstract static class AbstractTypeMismatchDismissedProvider<T> implements StateProvider<T> {

        @Override
        public void init(final StateProvider.StateProviderInitializer initializer) {
            initializer.computeOnValueChange(SelectedColumnRef.class);
            ((StateProviderInitializerInternal)initializer).computeAfterApplyDialog();
        }

    }

    /** Reference for the data type of the currently selected filter column. */
    public static final class ColumnDataTypeRef implements ParameterReference<DataType> {
    }

    /** Reference for the currently selected filter operator parameter ID. */
    public static final class OperatorIdRef implements ParameterReference<String> {
    }

    /** Reference for the current filter value parameters. */
    public static final class CurrentFilterValueParametersRef implements ParameterReference<DBFilterValueParameters> {
    }

    // =========================================================================
    // Shared static helpers
    // =========================================================================

    /**
     * Returns the DB operators applicable for the given data type, using the DB type from the port spec on port 0.
     * Works for both {@code DBDataPortObjectSpec} and {@code DBSessionPortObjectSpec} via the serialized session
     * summary (does not require a live session).
     *
     * @param dataType the column data type
     * @param context node parameters input context
     * @return stream of applicable operators, or empty stream if unavailable
     */
    public static Stream<Operator> getOperatorsForDataType(final DataType dataType, final NodeParametersInput context) {
        return context.getInPortSpec(0)
            .flatMap(spec -> DBFilterOperatorRegistry.getDBTypeFromSpec(spec).map(DBOperatorRegistry::getInstance))
            .map(registry -> registry.findRegisteredOperators(dataType).stream()).orElseGet(Stream::of);
    }

    /**
     * Extracts the {@link DBType} from port 0 of the given context. Works for both {@code DBDataPortObjectSpec} and
     * {@code DBSessionPortObjectSpec} via the serialized session summary (does not require a live session).
     *
     * @param context node parameters input context
     * @return the DB type, or {@code null} if unavailable
     */
    public static DBType extractDbType(final NodeParametersInput context) {
        return context.getInPortSpec(0).flatMap(DBFilterOperatorRegistry::getDBTypeFromSpec).orElse(null);
    }

    // =========================================================================
    // Abstract base providers (template-method pattern)
    // =========================================================================

    /**
     * Base for {@code DataTypeProvider} implementations in row-filter-style nodes. Subclasses implement
     * {@link #resolveColumnType} to supply the column's {@link DataType} from their data source (e.g. a cached port
     * spec or a live DB query). Subclasses that need additional subscriptions (e.g. table/schema names) override
     * {@link #initTableSource}.
     */
    @SuppressWarnings("restriction") // webui
    public abstract static class AbstractDataTypeProvider implements StateProvider<DataType> {

        /** Supplier for the currently selected column name. */
        protected Supplier<String> m_selectedColumn;

        @Override
        public final void init(final StateProvider.StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_selectedColumn = initializer.computeFromValueSupplier(SelectedColumnRef.class);
            initTableSource(initializer);
        }

        /**
         * Override to subscribe to additional value references, e.g. table and schema name for nodes that query the DB
         * live.
         *
         * @param initializer the state-provider initializer
         */
        protected void initTableSource(final StateProvider.StateProviderInitializer initializer) {
            // no-op by default
        }

        @Override
        public final DataType computeState(final NodeParametersInput context) throws StateComputationAbortException {
            return resolveColumnType(context, m_selectedColumn.get()).orElseThrow(StateComputationAbortException::new);
        }

        /**
         * Resolves the KNIME data type for the given column from whatever source this implementation provides.
         *
         * @param context node parameters input context
         * @param column nullable selected column name
         * @return data type, or {@link Optional#empty()} if unavailable
         */
        protected abstract Optional<DataType> resolveColumnType(NodeParametersInput context, String column);
    }

    /**
     * Base for {@code TypeMismatchMessageProvider} implementations. Checks whether the column's live type differs from
     * the type at dialog-open time and surfaces an error message if so.
     */
    @SuppressWarnings("restriction") // webui
    public abstract static class AbstractTypeMismatchMessageProvider
        implements StateProvider<Optional<TextMessage.Message>> {

        private Supplier<String> m_selectedColumn;

        private Supplier<DataType> m_configuredColumnTypeAtOpen;

        @Override
        public final void init(final StateProvider.StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_selectedColumn = initializer.getValueSupplier(SelectedColumnRef.class);
            m_configuredColumnTypeAtOpen = initializer.getValueSupplier(ColumnDataTypeRef.class);
            initTableSource(initializer);
        }

        /**
         * Override to subscribe to additional value references.
         *
         * @param initializer the state-provider initializer
         */
        protected void initTableSource(final StateProvider.StateProviderInitializer initializer) {
            // no-op by default
        }

        @Override
        public final Optional<TextMessage.Message> computeState(final NodeParametersInput context) {
            final var selectedColumn = m_selectedColumn.get();
            if (selectedColumn == null) {
                return Optional.empty();
            }
            final var configuredColumnType = m_configuredColumnTypeAtOpen.get();
            if (configuredColumnType == null) {
                return Optional.empty();
            }
            return resolveColumnType(context, selectedColumn) //
                .filter(liveType -> !liveType.equals(configuredColumnType)) //
                .map(liveType -> new TextMessage.Message("Column type has changed",
                    ("Column \"%s\" was configured for type \"%s\", but the connected database provides it as "
                        + "\"%s\". Reconfigure the filter value based on the new type, or select a different "
                        + "column.").formatted(selectedColumn, configuredColumnType.getName(), liveType.getName()),
                    TextMessage.MessageType.ERROR));
        }

        /**
         * Resolves the current live type for the given column.
         *
         * @param context node parameters input context
         * @param column the selected column name (never {@code null})
         * @return live data type, or {@link Optional#empty()} if unavailable
         */
        protected abstract Optional<DataType> resolveColumnType(NodeParametersInput context, String column);
    }

    /**
     * Base for {@code OperatorsProvider} implementations. Resolves the applicable operator list for the current column
     * type, falling back to the last-known stored type when the live type is unavailable.
     */
    public abstract static class AbstractOperatorsProvider implements StringChoicesProvider {

        /** Supplier for the currently selected column name. */
        protected Supplier<String> m_selectedColumn;

        /** Supplier for the last known (stored) column type, used as fallback. */
        protected Supplier<DataType> m_previousDataType;

        @Override
        public final void init(final StateProvider.StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_selectedColumn = initializer.computeFromValueSupplier(SelectedColumnRef.class);
            m_previousDataType = initializer.getValueSupplier(ColumnDataTypeRef.class);
            initTableSource(initializer);
        }

        /**
         * Override to subscribe to additional value references.
         *
         * @param initializer the state-provider initializer
         */
        protected void initTableSource(final StateProvider.StateProviderInitializer initializer) {
            // no-op by default
        }

        @Override
        public final List<StringChoice> computeState(final NodeParametersInput context) {
            final var dataType = resolveColumnType(context, m_selectedColumn.get()).orElseGet(m_previousDataType::get);
            if (dataType == null) {
                return List.of();
            }
            return DBRowFilterUtil.getOperatorsForDataType(dataType, context) //
                .map(op -> DBFilterOperatorRegistry.toParamId(op).map(uiId -> new StringChoice(uiId, op.getName()))) //
                .flatMap(Optional::stream) //
                .toList();
        }

        /**
         * Resolves the column type for the given column.
         *
         * @param context node parameters input context
         * @param column nullable selected column name
         * @return data type, or {@link Optional#empty()} if unavailable
         */
        protected abstract Optional<DataType> resolveColumnType(NodeParametersInput context, String column);
    }

    /**
     * Base for {@code FilterValueParametersProvider} implementations. Resolves or transfers filter-value parameters for
     * the current operator, column type, and DB type.
     */
    @SuppressWarnings("restriction") // webui
    public abstract static class AbstractFilterValueParametersProvider
        implements DynamicParametersProvider<DBFilterValueParameters> {

        /** Supplier for the current operator parameter ID. */
        protected Supplier<String> m_currentOperatorId;

        /** Supplier for the current filter-value parameters (for carry-over on type/operator change). */
        protected Supplier<DBFilterValueParameters> m_currentValue;

        /** Supplier for the currently selected column name. */
        protected Supplier<String> m_selectedColumn;

        /** Supplier for the last known (stored) column type, used as fallback. */
        protected Supplier<DataType> m_storedOrPreviousType;

        @Override
        public final void init(final StateProvider.StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_currentOperatorId = initializer.computeFromValueSupplier(OperatorIdRef.class);
            m_currentValue = initializer.getValueSupplier(CurrentFilterValueParametersRef.class);
            m_selectedColumn = initializer.computeFromValueSupplier(SelectedColumnRef.class);
            m_storedOrPreviousType = initializer.getValueSupplier(ColumnDataTypeRef.class);
            initTableSource(initializer);
        }

        /**
         * Override to subscribe to additional value references.
         *
         * @param initializer the state-provider initializer
         */
        protected void initTableSource(final StateProvider.StateProviderInitializer initializer) {
            // no-op by default
        }

        @Override
        public final ClassIdStrategy<DBFilterValueParameters> getClassIdStrategy() {
            return new DefaultClassIdStrategy<>(DBFilterOperatorRegistry.getAllParameterClasses());
        }

        @Override
        public final DBFilterValueParameters computeParameters(final NodeParametersInput input)
            throws StateComputationAbortException {
            final var dbType = DBRowFilterUtil.extractDbType(input);
            if (dbType == null) {
                // No live DB session: abort computation to preserve the stored parameters.
                // Without a session we cannot determine dialect-specific parameter class overrides,
                // so returning a freshly computed result might silently drop dialect-specific configuration.
                throw new StateComputationAbortException();
            }
            // Always prefer the live column type so that a type change (e.g. DATE to TIMESTAMP) is reflected
            // immediately when the dialog opens. Fall back to the stored type when the column cannot be resolved.
            final var dataType =
                resolveColumnType(input, m_selectedColumn.get()).orElseGet(m_storedOrPreviousType::get);
            if (dataType == null) {
                throw new StateComputationAbortException();
            }
            return DBRowFilterUtil.toFilterValueParameters(m_currentOperatorId.get(), dataType, m_currentValue.get(),
                dbType);
        }

        /**
         * Resolves the column type for the given column.
         *
         * @param context node parameters input context
         * @param column nullable selected column name
         * @return data type, or {@link Optional#empty()} if unavailable
         */
        protected abstract Optional<DataType> resolveColumnType(NodeParametersInput context, String column);
    }
}
