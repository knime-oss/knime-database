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
 */
package org.knime.database.node.io.delete.filter2;

import java.sql.SQLException;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.StreamSupport;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.manipulation.filter.DBFilterOperatorRegistry;
import org.knime.database.node.manipulation.filter.operators.FilterOperators;
import org.knime.database.node.manipulation.filter.parameters.DBFilterValueParameters;
import org.knime.database.node.manipulation.filter.row2.DBRowFilterUtil;
import org.knime.database.node.util.DBTableColumnsProvider;
import org.knime.database.node.webui.dbtableselection.DBTableSelection;
import org.knime.database.node.webui.dbtableselection.DBTableSelection.SchemaNameValueRef;
import org.knime.database.node.webui.dbtableselection.DBTableSelection.TableNameValueRef;
import org.knime.database.node.webui.dbtableselection.DBTableSelectionWidgetUtil;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.experimental.dynamic.DynamicParameters;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.HorizontalLayout;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateComputationAbortException;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.updates.util.BooleanReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;
import org.knime.node.parameters.widget.message.TextMessage;

/**
 * Node parameters for the DB Row Deleter.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
final class DBRowDeleterNodeParameters implements NodeParameters {

    @Section(title = "Database Table")
    interface TableSection {
    }

    @Section(title = "Delete")
    @After(TableSection.class)
    interface DeleteSection {
    }

    @Section(title = "Output")
    @After(DeleteSection.class)
    interface OutputSection {
    }

    /** AND/OR matching mode for filter criteria. */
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

    enum DeleteMode {
            @Label(value = "Matching rows", description = "Delete only rows that match the configured filter criteria.")
            MATCHING_ROWS, //
            @Label(value = "All rows", description = "Delete all rows in the table.")
            ALL_ROWS;
    }

    interface DeleteModeRef extends ParameterReference<DeleteMode> {
    }

    static final class IsAllRowsMode implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final EffectPredicateProvider.PredicateInitializer i) {
            return i.getEnum(DeleteModeRef.class).isOneOf(DeleteMode.ALL_ROWS);
        }
    }

    static final class AllRowsWarningProvider implements StateProvider<Optional<TextMessage.Message>> {

        private Supplier<String> m_tableName;

        @Override
        public void init(final StateProvider.StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_tableName = initializer.computeFromValueSupplier(TableNameValueRef.class);
        }

        @Override
        public Optional<TextMessage.Message> computeState(final NodeParametersInput context) {
            final var tableName = m_tableName.get();
            if (tableName == null || tableName.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new TextMessage.Message(
                String.format("All rows in table \"%s\" will be permanently deleted on execute", tableName),
                "To delete only specific rows, switch to Matching rows", TextMessage.MessageType.WARNING));
        }
    }

    // The DBTableSelectionWidgetExtension renders the "no session" warning inside the widget itself.
    @Layout(TableSection.class)
    DBTableSelection m_tableSelection = new DBTableSelection();

    @Override
    public void validate() throws InvalidSettingsException {
        m_tableSelection.validateSchemaAndTable();
        if (m_deleteMode == DeleteMode.MATCHING_ROWS) {
            if (m_predicates == null || m_predicates.length == 0) {
                throw new InvalidSettingsException(
                    "At least one filter criterion is required in \"Matching rows\" mode.");
            }
            for (final var criterion : m_predicates) {
                criterion.validate();
            }
        }
    }

    @Widget(title = "Mode", description = """
            Controls the scope of the delete operation. \
            Switch to "All rows" to truncate the entire table without configuring filter criteria.\
            """)
    @ValueSwitchWidget
    @Layout(DeleteSection.class)
    @ValueReference(DeleteModeRef.class)
    DeleteMode m_deleteMode = DeleteMode.MATCHING_ROWS;

    @TextMessage(AllRowsWarningProvider.class)
    @Effect(predicate = IsAllRowsMode.class, type = EffectType.SHOW)
    @Layout(DeleteSection.class)
    Void m_allRowsWarningMessage;

    @Widget(title = "Match row if matched by", description = """
            Match the row if all or any criteria match:
            <ul>
                <li><b>All criteria</b>: a row is matched if <i>all</i> of the criteria match
                (intersection of matches)</li>
                <li><b>Any criterion</b>: a row is matched if <i>at least one</i> of the
                criteria matches (union of matches)</li>
            </ul>
            """)
    @Effect(predicate = ShowMatchCriteriaMode.class, type = EffectType.SHOW)
    @ValueSwitchWidget
    @Layout(DeleteSection.class)
    Criteria m_matchCriteria = Criteria.AND;

    // This class structurally mirrors `DBFilterRow2NodeParameters.FilterCriterion`. It differs only in how column
    // metadata is resolved: this node queries the DB live (DBSessionPortObject input), whereas the row filter reads
    // from the cached DBDataPortObjectSpec (since it does not have a table selection itself).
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

        @TextMessage(DataTypeFetchErrorMessageProvider.class)
        Void m_dataTypeFetchErrorMessage;

        static final class DataTypeFetchErrorMessageProvider implements StateProvider<Optional<TextMessage.Message>> {

            private Supplier<DataTypeFetchResult> m_columnMetadata;

            @Override
            public void init(final StateProvider.StateProviderInitializer initializer) {
                m_columnMetadata = initializer.computeFromProvidedState(ColumnMetadataFetchProvider.class);
            }

            @Override
            public Optional<TextMessage.Message> computeState(final NodeParametersInput context) {
                final var metadata = m_columnMetadata.get();
                return Optional.ofNullable(metadata) //
                    .map(md -> md.m_errorMessage) //
                    .map(errorMessage -> new TextMessage.Message("Could not retrieve column metadata", errorMessage,
                        TextMessage.MessageType.ERROR));
            }
        }

        static final class TypeMismatchMessageProvider extends DBRowFilterUtil.AbstractTypeMismatchMessageProvider {

            private Supplier<String> m_tableName;

            private Supplier<String> m_schemaName;

            @Override
            protected void initTableSource(final StateProvider.StateProviderInitializer initializer) {
                m_tableName = initializer.computeFromValueSupplier(TableNameValueRef.class);
                m_schemaName = initializer.computeFromValueSupplier(SchemaNameValueRef.class);
            }

            @Override
            protected Optional<DataType> resolveColumnType(final NodeParametersInput context, final String column) {
                return DataTypeProvider.columnToDataType(context, column, m_tableName.get(), m_schemaName.get());
            }
        }

        /**
         * Issues the single DB metadata query for the selected column+table+schema and stores the combined result so
         * that {@link DataTypeProvider} and {@link DataTypeFetchErrorMessageProvider} can both derive their outputs
         * without issuing additional queries.
         */
        static final class ColumnMetadataFetchProvider implements StateProvider<DataTypeFetchResult> {

            private Supplier<String> m_selectedColumn;

            private Supplier<String> m_tableName;

            private Supplier<String> m_schemaName;

            @Override
            public void init(final StateProvider.StateProviderInitializer initializer) {
                initializer.computeBeforeOpenDialog();
                m_selectedColumn = initializer.computeFromValueSupplier(DBRowFilterUtil.SelectedColumnRef.class);
                m_tableName = initializer.computeFromValueSupplier(TableNameValueRef.class);
                m_schemaName = initializer.computeFromValueSupplier(SchemaNameValueRef.class);
            }

            @Override
            public DataTypeFetchResult computeState(final NodeParametersInput context) {
                return DataTypeProvider.fetchDataType(context, m_selectedColumn.get(), m_tableName.get(),
                    m_schemaName.get());
            }
        }

        @Widget(title = "Filter column", description = "The column on which to apply the filter.")
        @ChoicesProvider(DBTableColumnsProvider.class)
        @Layout(ColumnOperator.class)
        @ValueReference(DBRowFilterUtil.SelectedColumnRef.class)
        String m_column;

        @Persistor(DismissMismatchHelperState.DoNotPersist.class)
        DismissMismatchHelperState m_dismissMismatchHelperState = new DismissMismatchHelperState();

        @ValueProvider(DataTypeProvider.class)
        @ValueReference(DBRowFilterUtil.ColumnDataTypeRef.class)
        DataType m_columnType;

        static final class DataTypeProvider implements StateProvider<DataType> {

            private Supplier<DataTypeFetchResult> m_columnMetadata;

            @Override
            public void init(final StateProvider.StateProviderInitializer initializer) {
                m_columnMetadata = initializer.computeFromProvidedState(ColumnMetadataFetchProvider.class);
            }

            @Override
            public DataType computeState(final NodeParametersInput context) throws StateComputationAbortException {
                final var metadata = m_columnMetadata.get();
                if (metadata == null || metadata.m_dataType == null) {
                    throw new StateComputationAbortException();
                }
                return metadata.m_dataType;
            }

            /**
             * Retrieves the data type for the given column from the DB metadata for the selected table.
             *
             * @param context node parameters context
             * @param selectedColumn nullable column name
             * @param tableName the selected table name, possibly blank
             * @param schemaName the selected schema name, possibly blank or null
             * @return data type for the column, or empty if unavailable or the fetch failed
             */
            static Optional<DataType> columnToDataType(final NodeParametersInput context, final String selectedColumn,
                final String tableName, final String schemaName) {
                return Optional.ofNullable(fetchDataType(context, selectedColumn, tableName, schemaName).m_dataType);
            }

            /**
             * Retrieves the data type for the given column along with an error message if the DB metadata fetch failed.
             *
             * @param context node parameters context
             * @param selectedColumn nullable column name
             * @param tableName the selected table name, possibly blank
             * @param schemaName the selected schema name, possibly blank or null
             * @return result carrying the data type and/or an error message
             */
            static DataTypeFetchResult fetchDataType(final NodeParametersInput context, final String selectedColumn,
                final String tableName, final String schemaName) {
                if (selectedColumn == null || tableName == null || tableName.isBlank()) {
                    return DataTypeFetchResult.EMPTY;
                }
                final var dbPortOpt = DBTableSelectionWidgetUtil.findDBInSpec(context.getInPortSpecs());
                if (dbPortOpt.isEmpty() || !dbPortOpt.get().isSessionExists()) {
                    return DataTypeFetchResult.EMPTY;
                }
                final var dbPort = dbPortOpt.get();
                final var session = dbPort.getDBSession();
                final var effectiveSchema = (schemaName == null || schemaName.isBlank()) ? null : schemaName;
                try {
                    final var table = new DefaultDBTable(tableName, effectiveSchema);
                    final var query = session.getDialect().dataManipulation().createSelectStatement(table);
                    final var mappingService =
                        DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
                    final var externalToKnime = dbPort.getExternalToKnimeTypeMapping().resolve(mappingService,
                        DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                    final var dataObject = session.getAgent(DBMetadataReader.class)
                        .getDBDataObject(new ExecutionMonitor(), query, externalToKnime);
                    return Optional.ofNullable(dataObject.getKNIMETableSpec().getColumnSpec(selectedColumn))
                        .map(DataColumnSpec::getType) //
                        .map(DataTypeFetchResult::success) //
                        .orElse(DataTypeFetchResult.EMPTY);
                } catch (final CanceledExecutionException | InvalidSettingsException | SQLException e) { // NOSONAR
                    final var detail = e.getMessage() != null ? e.getMessage()
                        : "Failed to retrieve column metadata for \"%s\" in table \"%s\".".formatted(selectedColumn,
                            tableName);
                    return DataTypeFetchResult.failure(detail);
                }
            }
        }

        /**
         * Result of a DB metadata fetch for a single column: either the resolved type, an error message, or neither
         * when prerequisites (column/table/session) are missing. Uses nullable fields to allow direct JSON
         * serialization as an intermediate {@link ValueReference} shared between downstream providers.
         *
         */
        static final class DataTypeFetchResult {

            DataTypeFetchResult() {
                // for serialization
            }

            /**
             *
             * @param dataType the resolved KNIME data type, or {@code null} if unavailable
             * @param errorMessage the error detail from a failed DB query, or {@code null} if no error occurred
             */
            private DataTypeFetchResult(final DataType dataType, final String errorMessage) {
                m_dataType = dataType;
                m_errorMessage = errorMessage;
            }

            DataType m_dataType;

            String m_errorMessage;

            static final DataTypeFetchResult EMPTY = new DataTypeFetchResult(null, null);

            static DataTypeFetchResult success(final DataType type) {
                return new DataTypeFetchResult(type, null);
            }

            static DataTypeFetchResult failure(final String message) {
                return new DataTypeFetchResult(null, message);
            }
        }

        static final class OperatorsProvider extends DBRowFilterUtil.AbstractOperatorsProvider {

            private Supplier<String> m_tableName;

            private Supplier<String> m_schemaName;

            @Override
            protected void initTableSource(final StateProvider.StateProviderInitializer initializer) {
                m_tableName = initializer.getValueSupplier(TableNameValueRef.class);
                m_schemaName = initializer.computeFromValueSupplier(SchemaNameValueRef.class);
            }

            @Override
            protected Optional<DataType> resolveColumnType(final NodeParametersInput context, final String column) {
                return DataTypeProvider.columnToDataType(context, column, m_tableName.get(), m_schemaName.get());
            }
        }

        @ChoicesProvider(OperatorsProvider.class)
        @Widget(title = "Operator", description = "Select the filter operator to apply.")
        @Layout(ColumnOperator.class)
        @ValueReference(DBRowFilterUtil.OperatorIdRef.class)
        String m_operator = FilterOperators.EQUALS.id();

        static final class FilterValueParametersProvider extends DBRowFilterUtil.AbstractFilterValueParametersProvider {

            private Supplier<String> m_tableName;

            private Supplier<String> m_schemaName;

            @Override
            protected void initTableSource(final StateProvider.StateProviderInitializer initializer) {
                m_tableName = initializer.computeFromValueSupplier(TableNameValueRef.class);
                m_schemaName = initializer.computeFromValueSupplier(SchemaNameValueRef.class);
            }

            @Override
            protected Optional<DataType> resolveColumnType(final NodeParametersInput context, final String column) {
                return DataTypeProvider.columnToDataType(context, column, m_tableName.get(), m_schemaName.get());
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

        FilterCriterion(final NodeParametersInput ctx, final String tableName, final String schemaName) {
            final var dbPortOpt = DBTableSelectionWidgetUtil.findDBInSpec(ctx.getInPortSpecs());
            if (dbPortOpt.isEmpty() || !dbPortOpt.get().isSessionExists() || tableName == null || tableName.isBlank()) {
                return;
            }
            final var dbPort = dbPortOpt.get();
            final var session = dbPort.getDBSession();
            final var effectiveSchema = (schemaName == null || schemaName.isBlank()) ? null : schemaName;
            try {
                final var table = new DefaultDBTable(tableName, effectiveSchema);
                final var query = session.getDialect().dataManipulation().createSelectStatement(table);
                final var mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
                final var externalToKnime = dbPort.getExternalToKnimeTypeMapping().resolve(mappingService,
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                final var dataObject = session.getAgent(DBMetadataReader.class).getDBDataObject(new ExecutionMonitor(),
                    query, externalToKnime);
                final var lastColumn = StreamSupport.stream(dataObject.getKNIMETableSpec().spliterator(), false) //
                    .reduce((f, s) -> s) //
                    .orElse(null);
                if (lastColumn == null) {
                    return;
                }
                m_column = lastColumn.getName();
                m_columnType = lastColumn.getType();
                final var validOperatorIds = DBRowFilterUtil.getOperatorsForDataType(m_columnType, ctx) //
                    .map(DBFilterOperatorRegistry::toParamId) //
                    .flatMap(Optional::stream) //
                    .toList();
                if (!validOperatorIds.contains(FilterOperators.EQUALS.id()) && !validOperatorIds.isEmpty()) {
                    m_operator = validOperatorIds.get(0);
                }
                final var dbType = DBRowFilterUtil.extractDbType(ctx);
                m_parameters = DBRowFilterUtil.toFilterValueParameters(m_operator, m_columnType, null, dbType);
            } catch (final CanceledExecutionException | InvalidSettingsException | SQLException e) {
                NodeLogger.getLogger(FilterCriterion.class).debug("Could not auto-configure filter criterion", e);
            }
        }

        @Layout(ValueInput.class)
        @ValueReference(DBRowFilterUtil.CurrentFilterValueParametersRef.class)
        @DynamicParameters(value = FilterValueParametersProvider.class,
            widgetAppearingInNodeDescription = @Widget(title = "Filter value", description = """
                    The value to compare the column against. \
                    The type of input depends on the selected column's data type.
                    """))
        DBFilterValueParameters m_parameters;

    }

    interface PredicatesRef extends ParameterReference<FilterCriterion[]> {
    }

    static final class ShowMatchCriteriaMode implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final EffectPredicateProvider.PredicateInitializer i) {
            return i.getEnum(DeleteModeRef.class).isOneOf(DeleteMode.MATCHING_ROWS)
                .and(i.getArray(PredicatesRef.class).hasMultipleItems());
        }
    }

    static final class DefaultFilterCriterionProvider implements StateProvider<FilterCriterion> {

        private Supplier<String> m_tableName;

        private Supplier<String> m_schemaName;

        @Override
        public void init(final StateProvider.StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_tableName = initializer.computeFromValueSupplier(TableNameValueRef.class);
            m_schemaName = initializer.computeFromValueSupplier(SchemaNameValueRef.class);
        }

        @Override
        public FilterCriterion computeState(final NodeParametersInput context) {
            return new FilterCriterion(context, m_tableName.get(), m_schemaName.get());
        }
    }

    @Widget(title = "Filter criteria", description = "The list of criteria to filter on before deleting rows.")
    @ArrayWidget(elementTitle = "Criterion", showSortButtons = true, addButtonText = "Add filter criterion",
        elementDefaultValueProvider = DefaultFilterCriterionProvider.class)
    @ValueReference(PredicatesRef.class)
    @Layout(DeleteSection.class)
    @Effect(predicate = IsAllRowsMode.class, type = EffectType.HIDE)
    FilterCriterion[] m_predicates = new FilterCriterion[0];

    interface AppendStatusReference extends BooleanReference {
    }

    static final class ShowAppendStatus implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final EffectPredicateProvider.PredicateInitializer i) {
            return i.getBoolean(AppendStatusReference.class).isTrue();
        }
    }

    @Widget(title = "Append status column (to KNIME table)", description = """
            If selected, it adds an extra column to the output table. The status column is the number of rows \
            affected by the SQL statement. A number greater than or equal to zero indicates that the command \
            was processed successfully and is an update count giving the number of rows in the database that were \
            affected by the command's execution. A value of -2 indicates that the command was processed successfully \
            but that the number of rows affected is unknown.
            """)
    @Layout(OutputSection.class)
    @ValueReference(AppendStatusReference.class)
    boolean m_appendStatus = true;

    @Widget(title = "Status column name", description = "Name of the new status column.")
    @Layout(OutputSection.class)
    @Effect(predicate = ShowAppendStatus.class, type = EffectType.SHOW)
    String m_statusColumn = "Delete Status";

    interface AppendErrorReference extends BooleanReference {
    }

    static final class ShowAppendError implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final EffectPredicateProvider.PredicateInitializer i) {
            return i.getBoolean(AppendErrorReference.class).isTrue();
        }
    }

    @Widget(title = "Append error column (to KNIME table)", description = """
            If selected, it adds an extra column to the output table. The error column shows a warning message, if any.
            """)
    @Layout(OutputSection.class)
    @ValueReference(AppendErrorReference.class)
    boolean m_appendError = true;

    @Widget(title = "Error column name", description = "The name of the error column.")
    @Layout(OutputSection.class)
    @Effect(predicate = ShowAppendError.class, type = EffectType.SHOW)
    String m_errorColumn = "Delete Error";

}
