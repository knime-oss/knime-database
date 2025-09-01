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
 *   Jun 16, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.io;

import java.sql.SQLType;
import java.util.Optional;
import java.util.function.Supplier;

import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.io.DBManipulation2NodeSettings.ManipulationDBTableAdapter;
import org.knime.database.node.webui.dbbrowser.DefaultDBTableAdapter;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByNameOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByNameOutputMappingSettings.ByNameOutputMappingModification;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings.ByTypeOutputMappingModification;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings.DynamicKnimeTypeChoicesProvider;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.KnimeTypeChoicesProvider;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils.ToDBTypeChoicesProvider;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.Advanced;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.updates.util.BooleanReference;
import org.knime.node.parameters.widget.choices.DataTypeChoicesProvider;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;
import org.knime.node.parameters.widget.choices.filter.ColumnFilter;
import org.knime.node.parameters.widget.choices.filter.ColumnFilterWidget;
import org.knime.node.parameters.widget.choices.util.AllColumnsProvider;
import org.knime.node.parameters.widget.number.NumberInputWidget;
import org.knime.node.parameters.widget.number.NumberInputWidgetValidation.MinValidation.IsPositiveIntegerValidation;

/**
 * Base settings to use in DB Merger, Deleter, Inserter, Writer.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
@DBTableAdapterProvider(value = ManipulationDBTableAdapter.class, allowViews = false)
public abstract class DBManipulation2NodeSettings implements NodeParameters {

    /**
     * DB Table adapter using the second port.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public static final class ManipulationDBTableAdapter extends DefaultDBTableAdapter {

        ManipulationDBTableAdapter(final Supplier<PortObjectSpec[]> inputPortSpecSupplier) {
            super(inputPortSpecSupplier);
        }

        @Override
        protected int getPortNumber() {
            return 1;
        }
    }

    /**
     * Modification class to fix node description of Set and Where columns.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    protected abstract static class DBManipulationModification implements Modification.Modifier {

        private boolean m_allowSet;

        private boolean m_allowWhere;

        /**
         * @param allowSet Should the description of SET columns appear.
         * @param allowWhere Should the description of WHERE columns appear.
         */
        protected DBManipulationModification(final boolean allowSet, final boolean allowWhere) {
            m_allowSet = allowSet;
            m_allowWhere = allowWhere;
        }

        @Override
        public void modify(final WidgetGroupModifier group) {
            if (!m_allowSet) {
                group.find(SetColumnsRef.class).removeAnnotation(Widget.class);
            }
            if (!m_allowWhere) {
                group.find(WhereColumnsRef.class).removeAnnotation(Widget.class);
            }
        }
    }

    /**
     * @param allowSetColumns Show the column selection for SET columns.
     * @param allowWhereColumns Show the column selection for WHERE columns.
     * @param statusColumn Default name of the Status column.
     * @param errorColumn Default name of the Error column.
     */
    protected DBManipulation2NodeSettings(final boolean allowSetColumns, final boolean allowWhereColumns,
        final String statusColumn, final String errorColumn) {
        this.m_allowSetColumns = allowSetColumns;
        this.m_allowWhereColumns = allowWhereColumns;
        this.m_statusColumn = statusColumn;
        this.m_errorColumn = errorColumn;
    }

    @SuppressWarnings("javadoc")
    @Section(title = "Database Table")
    protected interface TableSection {
    }

    @Section(title = "Changing")
    @After(TableSection.class)
    interface SelectionSection {
    }

    @Section(title = "Output")
    @After(SelectionSection.class)
    interface OutputSection {
    }

    @Section(title = "Output Type Mapping", sideDrawer = true)
    @Advanced
    @After(OutputSection.class)
    interface OutputMappingSection {

    }

    @Widget(title = "Database table selection", description = "Select a database table to use in this node.")
    @Layout(TableSection.class)
    DBTableSelection m_tableSelection = new DBTableSelection();

    enum ActionOnDatabaseError {
            @Label(value = "Fail", description = "The node will abort the execution and fail on errors.")
            FAIL, //
            @Label(value = "Ignore", description = "The node will ignore errors.")
            IGNORE
    }

    @Widget(title = "If a database error occurs", description = """
            The option allows you to change the behavior if a database error occurs.
            """, advanced = true)
    @Layout(TableSection.class)
    @ValueSwitchWidget
    ActionOnDatabaseError m_actionOnDBError = ActionOnDatabaseError.FAIL;

    @Widget(title = "Batch size", description = """
            Enter a number greater than 0 for the number of rows updated in one batch job. Entering 1 disables batch \
            processing. This way only one row is processed at a time.
            """, advanced = true)
    @Layout(TableSection.class)
    @NumberInputWidget(minValidation = IsPositiveIntegerValidation.class)
    int m_batchSize = 1000;

    interface AllowSetReference extends BooleanReference {
    }

    interface AllowWhereReference extends BooleanReference {
    }

    @ValueReference(AllowSetReference.class)
    boolean m_allowSetColumns;

    @ValueReference(AllowWhereReference.class)
    boolean m_allowWhereColumns;

    static final class ShowSetColumns implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getBoolean(AllowSetReference.class).isTrue();
        }

    }

    static final class ShowWhereColumns implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getBoolean(AllowWhereReference.class).isTrue();
        }

    }

    interface WhereColumnsRef extends Modification.Reference {

    }

    /**
     * Columns for row identification (WHERE in SQL).
     */
    @Widget(title = "Columns for row identification (WHERE in SQL)", description = """
            Select all columns used to identify the records in the database that should be updated. Only records in \
            the database that match the values from the input table are updated. The column names in the KNIME input \
            table need to match the column names in corresponding database table. In SQL this is equivalent to the \
            <i>WHERE</i> columns.
            """)
    @Layout(SelectionSection.class)
    @ColumnFilterWidget(choicesProvider = AllColumnsProvider.class)
    @Effect(predicate = ShowWhereColumns.class, type = EffectType.SHOW)
    @Modification.WidgetReference(WhereColumnsRef.class)
    protected ColumnFilter m_whereDataColumns = new ColumnFilter();

    interface SetColumnsRef extends Modification.Reference {

    }

    /**
     * Columns to write (SET in SQL).
     */
    @Widget(title = "Columns to write (SET in SQL)", description = """
            Select the columns which should be merged in the database e.g. if a matching row exists the values of \
            the selected columns are updated otherwise a new row is created and the values of the selected columns \
            are inserted in to the corresponding database columns.
            The column names in the KNIME input table need to match the column names in corresponding database table. \
            In SQL this is equivalent to the <i>SET</i> columns.
            """)
    @Layout(SelectionSection.class)
    @ColumnFilterWidget(choicesProvider = AllColumnsProvider.class)
    @Effect(predicate = ShowSetColumns.class, type = EffectType.SHOW)
    @Modification.WidgetReference(SetColumnsRef.class)
    protected ColumnFilter m_setDataColumns = new ColumnFilter();

    interface AppendStatusReference extends BooleanReference {
    }

    static final class ShowAppendStatus implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getBoolean(AppendStatusReference.class).isTrue();
        }

    }

    @Widget(title = "Append status column (to KNIME table)", description = """
            If selected, it adds an extra column to the output table. The status column is the number of rows \
            affected by the SQL statement. A number greater than or equal to zero indicates that the command \
            was processed successfully and is an update count giving the number of rows in the database that were \
            affected by the command's execution. A value of 2 indicates that the command was processed successfully \
            but that the number of rows affected is unknown.
            """)
    @Layout(OutputSection.class)
    @ValueReference(AppendStatusReference.class)
    boolean m_appendStatus = true;

    @Widget(title = "Status column name", description = "Name of the new status column.")
    @Layout(OutputSection.class)
    @Effect(predicate = ShowAppendStatus.class, type = EffectType.SHOW)
    String m_statusColumn;

    interface AppendErrorReference extends BooleanReference {
    }

    static final class ShowErrorStatus implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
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
    @Effect(predicate = ShowErrorStatus.class, type = EffectType.SHOW)
    String m_errorColumn;

    @Widget(title = "Disable DB Data output port", description = """
            Select this option to disable the DB Data output port and the execution of the metadata query at the end \
            of the node execution which might cause problems with databases that do not support subqueries.
            """, advanced = true)
    @Layout(OutputSection.class)
    boolean m_disablePort = false;

    @Layout(OutputMappingSection.class)
    OutputMapping m_outputMapping = new OutputMapping();

    static final class OutputMapping implements NodeParameters {

        OutputMapping() {

        }

        @Section(title = "Output mapping by name (Excluding Defaults)")
        interface MappingByName {
        }

        @Section(title = "Output mapping by type (Excluding Defaults)")
        @After(MappingByName.class)
        interface MappingByType {
        }

        static final class DBTypeProvider implements StateProvider<Optional<DBType>> {

            @Override
            public void init(final StateProviderInitializer initializer) {
                initializer.computeBeforeOpenDialog();
            }

            @Override
            public Optional<DBType> computeState(final NodeParametersInput context)
                throws StateComputationFailureException {
                final var spec = context.getInPortSpec(1);
                if (spec.isPresent() && spec.get() instanceof DBSessionPortObjectSpec dbSpec
                    && dbSpec.isSessionExists()) {
                    return Optional.of(dbSpec.getDBSession().getDBType());
                }
                return Optional.empty();
            }

        }

        abstract static class AbstractToDBTypeChoicesProvider<R extends ParameterReference<DataType>>
            extends ToDBTypeChoicesProvider<R> {

            protected AbstractToDBTypeChoicesProvider(final Class<R> ref) {
                super(ref);
            }

            private Supplier<Optional<DBType>> m_dbType;

            @Override
            public void init(final StateProviderInitializer initializer) {
                m_dbType = initializer.computeFromProvidedState(DBTypeProvider.class);
                super.init(initializer);
            }

            @Override
            protected Optional<DBType> getDBType(final NodeParametersInput context) {
                return m_dbType.get();
            }

        }

        @Widget(title = "Name", description = """
                Columns that match the given name (or regular expression) and KNIME type will be mapped to the \
                specified database type.
                """)
        @ArrayWidget(addButtonText = "Add name", elementTitle = "Column name")
        @Layout(MappingByName.class)
        @Modification(ByNameModification.class)
        ByNameOutputMappingSettings[] m_byNameSettings = new ByNameOutputMappingSettings[0];

        static final class ByNameModification extends ByNameOutputMappingModification {

            @Override
            protected Optional<Class<? extends DataTypeChoicesProvider>> getFromColTypeChoicesProvider() {
                return Optional.of(ByNameKnimeTypeChoicesProvider.class);
            }

            @Override
            protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
                return Optional.of(ToDBTypeByNameChoicesProvider.class);
            }

            @Override
            protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
                return Optional.of(ToNameProvider.class);
            }

        }

        static final class ToDBTypeByNameChoicesProvider
            extends AbstractToDBTypeChoicesProvider<ByNameOutputMappingSettings.FromColTypeRef> {

            ToDBTypeByNameChoicesProvider() {
                super(ByNameOutputMappingSettings.FromColTypeRef.class);
            }
        }

        static final class ByNameKnimeTypeChoicesProvider extends KnimeTypeChoicesProvider {

            private Supplier<Optional<DBType>> m_dbType;

            @Override
            public void init(final StateProviderInitializer initializer) {
                m_dbType = initializer.computeFromProvidedState(DBTypeProvider.class);
                super.init(initializer);
            }

            @Override
            protected Optional<DBType> getDBType(final NodeParametersInput context) {
                return m_dbType.get();
            }

        }

        interface ByTypeRef extends ParameterReference<ByTypeOutputMappingSettings[]> {
        }

        @Widget(title = "Type",
            description = "Columns that match the given KNIME type will be mapped to the specified database type.")
        @ArrayWidget(addButtonText = "Add type", elementTitle = "Type")
        @ValueReference(ByTypeRef.class)
        @Layout(MappingByType.class)
        @Modification(ByTypeModification.class)
        ByTypeOutputMappingSettings[] m_byTypeSettings = new ByTypeOutputMappingSettings[0];

        static final class ByTypeModification extends ByTypeOutputMappingModification {

            @Override
            protected Optional<Class<? extends DataTypeChoicesProvider>> getFromColTypeChoicesProvider() {
                return Optional.of(ByTypeDynamicKnimeTypeChoicesProvider.class);
            }

            @Override
            protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
                return Optional.of(ToDBTypeByTypeChoicesProvider.class);
            }

            @Override
            protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
                return Optional.of(ToTypeProvider.class);
            }

        }

        static final class ToDBTypeByTypeChoicesProvider
            extends AbstractToDBTypeChoicesProvider<ByTypeOutputMappingSettings.FromColTypeRef> {
            ToDBTypeByTypeChoicesProvider() {
                super(ByTypeOutputMappingSettings.FromColTypeRef.class);
            }
        }

        static final class ByTypeDynamicKnimeTypeChoicesProvider extends DynamicKnimeTypeChoicesProvider {

            private Supplier<Optional<DBType>> m_dbType;

            private Supplier<ByTypeOutputMappingSettings[]> m_array;

            @Override
            public void init(final StateProviderInitializer initializer) {
                m_dbType = initializer.computeFromProvidedState(DBTypeProvider.class);
                m_array = initializer.computeFromValueSupplier(ByTypeRef.class);
                super.init(initializer);
            }

            @Override
            protected Optional<DBType> getDBType(final NodeParametersInput context) {
                return m_dbType.get();
            }

            @Override
            protected ByTypeOutputMappingSettings[] getByTypeOutputSettings() {
                return m_array.get();
            }

        }

        static final class ToNameProvider implements StateProvider<String> {

            private Supplier<String> m_fromColumn;

            private Supplier<DataType> m_fromType;

            @Override
            public void init(final StateProviderInitializer initializer) {
                m_fromColumn = initializer.computeFromValueSupplier(ByNameOutputMappingSettings.FromColRef.class);
                m_fromType = initializer.computeFromValueSupplier(ByNameOutputMappingSettings.FromColTypeRef.class);
            }

            @Override
            public String computeState(final NodeParametersInput context) throws StateComputationFailureException {
                final var spec = context.getInPortSpec(1);
                if (spec.isPresent() && spec.get() instanceof DBSessionPortObjectSpec dbSpec
                    && dbSpec.isSessionExists()) {
                    final DBSession session = dbSpec.getDBSession();

                    final DBTypeMappingService<?, ?> mappingService =
                        DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                    try {
                        final DataTypeMappingConfiguration<SQLType> outputConfiguration =
                            dbSpec.getKnimeToExternalTypeMapping().resolve(mappingService,
                                DataTypeMappingDirection.KNIME_TO_EXTERNAL);
                        var matchingRule = outputConfiguration.getNameRules().stream()
                            .filter(rule -> rule.getColumnName().equals(this.m_fromColumn.get())
                                && rule.getKnimeType().equals(this.m_fromType.get()))
                            .findFirst();
                        if (matchingRule.isEmpty()) {
                            matchingRule = mappingService
                                .createDefaultMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL)
                                .getTypeRules().stream()
                                .filter(rule -> rule.getKnimeType().equals(this.m_fromType.get())).findFirst();
                        }
                        if (matchingRule.isPresent()) {
                            final var path = matchingRule.get().getConsumptionPath();
                            return String.format("%s;%s", path.getConverterFactory().getIdentifier(),
                                path.getConsumerFactory().getIdentifier());
                        }
                    } catch (InvalidSettingsException ex) {
                        return null;
                    }
                }
                return null;
            }

        }

        static final class ToTypeProvider implements StateProvider<String> {

            private Supplier<DataType> m_fromType;

            @Override
            public void init(final StateProviderInitializer initializer) {
                m_fromType = initializer.computeFromValueSupplier(ByTypeOutputMappingSettings.FromColTypeRef.class);
            }

            @Override
            public String computeState(final NodeParametersInput context) throws StateComputationFailureException {
                final var spec = context.getInPortSpec(1);
                if (spec.isPresent() && spec.get() instanceof DBSessionPortObjectSpec dbSpec
                    && dbSpec.isSessionExists()) {
                    final DBSession session = dbSpec.getDBSession();

                    final DBTypeMappingService<?, ?> mappingService =
                        DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                    try {
                        final DataTypeMappingConfiguration<SQLType> outputConfiguration =
                            dbSpec.getKnimeToExternalTypeMapping().resolve(mappingService,
                                DataTypeMappingDirection.KNIME_TO_EXTERNAL);
                        var matchingRule = outputConfiguration.getTypeRules().stream()
                            .filter(rule -> rule.getKnimeType().equals(this.m_fromType.get())).findFirst();
                        if (matchingRule.isPresent()) {
                            final var path = matchingRule.get().getConsumptionPath();
                            return String.format("%s;%s", path.getConverterFactory().getIdentifier(),
                                path.getConsumerFactory().getIdentifier());
                        }
                    } catch (InvalidSettingsException ex) {
                        return null;
                    }
                }
                return null;
            }

        }
    }

}
