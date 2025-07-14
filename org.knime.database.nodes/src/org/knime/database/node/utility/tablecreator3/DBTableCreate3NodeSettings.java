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
 *   Jul 10, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.utility.tablecreator3;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.knime.base.data.aggregation.dialogutil.type.DataTypeNameSorter;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.collection.ListCell;
import org.knime.core.data.collection.SetCell;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.booleanhelpers.DoNotPersistBoolean;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.utility.tablecreator.util.PatternUtil;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeSettings.DynamicDBTableAdapter;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeSettings.DynamicTypeSettings.NameBasedMappingSettings;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeSettings.DynamicTypeSettings.TypeBasedMappingSettings;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeSettings.KeysSettings.KeyColumnsProvider;
import org.knime.database.node.webui.dbbrowser.DefaultDBTableAdapter;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils.FilterType;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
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
import org.knime.node.parameters.widget.OptionalWidget.DefaultValueProvider;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.DataTypeChoicesProvider;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.MultiSelectDropdownWidget;
import org.knime.node.parameters.widget.choices.RadioButtonsWidget;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;
import org.knime.node.parameters.widget.message.TextMessage;
import org.knime.node.parameters.widget.message.TextMessage.MessageType;
import org.knime.node.parameters.widget.text.TextAreaWidget;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
@DBTableAdapterProvider(DynamicDBTableAdapter.class)
public class DBTableCreate3NodeSettings implements NodeParameters {

    static final class DynamicDBTableAdapter extends DefaultDBTableAdapter {

        protected DynamicDBTableAdapter(final Supplier<PortObjectSpec[]> inputPortSpecSupplier) {
            super(inputPortSpecSupplier);
        }

        @Override
        protected int getPortNumber() {
            return this.m_inputPortSpecSupplier.get().length == 2 ? 1 : 0;
        }

    }

    @Section(title = "Settings")
    interface TableSettingsSection {
    }

    @Section(title = "Columns")
    @After(TableSettingsSection.class)
    interface ColumnsSection {
    }

    @Section(title = "Keys")
    @After(ColumnsSection.class)
    interface KeysSection {
    }

    @Section(title = "Additional Options")
    @After(KeysSection.class)
    interface AdditionalOptionsSection {
    }

    @Section(title = "Dynamic Type Settings", sideDrawer = true)
    @After(AdditionalOptionsSection.class)
    @Effect(predicate = ShowDynamic.class, type = EffectType.SHOW)
    interface DynamicTypeSection {
    }

    @Section(title = "Dynamic Keys Settings", sideDrawer = true)
    @After(DynamicTypeSection.class)
    @Effect(predicate = ShowDynamic.class, type = EffectType.SHOW)
    interface DynamicKeysSection {
    }

    @Layout(TableSettingsSection.class)
    @Widget(title = "Database table selection", description = "Select a database table to use in this node.")
    DBTableSelection m_tableSelection = new DBTableSelection("", "");

    @Widget(title = "Create temporary table", description = """
            If checked, a temporary table is created.
            The scope of the created table and time it exists depends on the database specific handling of temporary \
            tables.
            """)
    @Layout(TableSettingsSection.class)
    boolean m_tempTable;

    enum ActionOnTableExists {
            @Label(value = "Replace existing table",
                description = "Overwrites an existing database table. All previous data will be deleted.")
            REPLACE, //
            @Label(value = "Execute without changing existsting table",
                description = "The node will not change the table.")
            IGNORE, //
            @Label(value = "Fail during execution",
                description = "The node will fail if a table with the same name already exists in the database.")
            FAIL
    }

    @Widget(title = "If the database table exists", description = """
            If no table with the given name exists in the database a new table will be created. However if a table \
            with the entered name already exists in the database one of the following operations is performed \
            depending on the selected option:
            """)
    @Layout(TableSettingsSection.class)
    @RadioButtonsWidget
    ActionOnTableExists m_actionOnTableExists = ActionOnTableExists.IGNORE;

    static final class ColumnsSettings implements NodeParameters {

        ColumnsSettings() {

        }

        ColumnsSettings(final String name, final String type, final boolean notNull) {
            this.m_columnName = name;
            this.m_columnType = type;
            this.m_notNull = notNull;
        }

        @Widget(title = "Column name", description = "The name of the column.")
        String m_columnName = "";

        @Widget(title = "Column type", description = "The type of the column.")
        @ChoicesProvider(SQLTypeProvider.class)
        String m_columnType = "";

        @Widget(title = "Not null", description = "If checked, the column cannot be null.")
        boolean m_notNull;

    }

    static final class AlwaysPredicate implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.always();
        }

    }

    static final class DisabledColumnsSettings implements NodeParameters {
        DisabledColumnsSettings() {

        }

        DisabledColumnsSettings(final String name, final String type, final boolean notNull) {
            this.m_columnName = name;
            this.m_columnType = type;
            this.m_notNull = notNull;
        }

        @Widget(title = "Column name", description = "The name of the column.")
        @Effect(type = EffectType.DISABLE, predicate = AlwaysPredicate.class)
        String m_columnName = "";

        @Widget(title = "Column type", description = "The type of the column.")
        @Effect(type = EffectType.DISABLE, predicate = AlwaysPredicate.class)
        @ChoicesProvider(SQLTypeProvider.class)
        String m_columnType = "";

        @Widget(title = "Not null", description = "If checked, the column cannot be null.")
        @Effect(type = EffectType.DISABLE, predicate = AlwaysPredicate.class)
        boolean m_notNull;
    }

    static final class SQLTypeProvider implements StringChoicesProvider {

        @Override
        public List<String> choices(final NodeParametersInput context) {
            final var spec = context.getInPortSpecs().length == 2 ? context.getInPortSpec(1) : context.getInPortSpec(0);
            if (spec.isPresent() && spec.get() instanceof DBSessionPortObjectSpec dbSessionPort
                && dbSessionPort.isSessionExists()) {
                final var dbType = dbSessionPort.getDBSession().getDBType();
                final DBTypeMappingService<?, ?> mapping =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
                return Arrays.stream(JDBCType.values()).map(mapping::getColumnType).toList();
            }
            return List.of();
        }
    }

    @Widget(title = "Columns", description = "")
    @ArrayWidget(elementDefaultValueProvider = ColumnsDefaultValueProvider.class)
    @Layout(ColumnsSection.class)
    @ValueReference(ColumnSettingsRef.class)
    @Effect(predicate = ShowDynamic.class, type = EffectType.HIDE)
    ColumnsSettings[] m_columns = new ColumnsSettings[0];

    @Widget(title = "Columns preview", description = "")
    @ArrayWidget(hasFixedSize = true, elementTitle = "Dynamic column")
    @Layout(ColumnsSection.class)
    @ValueProvider(DynamicColumnsProvider.class)
    @Effect(predicate = ShowDynamic.class, type = EffectType.SHOW)
    DisabledColumnsSettings[] m_disabledColumns = new DisabledColumnsSettings[0];

    interface ColumnSettingsRef extends ParameterReference<ColumnsSettings[]> {
    }

    static final class ColumnsDefaultValueProvider implements DefaultValueProvider<ColumnsSettings> {

        private Supplier<ColumnsSettings[]> m_settings;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_settings = initializer.computeFromValueSupplier(ColumnSettingsRef.class);
            DefaultValueProvider.super.init(initializer);
        }

        @Override
        public ColumnsSettings computeState(final NodeParametersInput context) throws StateComputationFailureException {
            return new ColumnsSettings("Column" + (this.m_settings.get().length + 1), "varchar(255)", false);
        }

    }

    static final class DynamicColumnsProvider implements StateProvider<DisabledColumnsSettings[]> {

        private Supplier<ColumnsSettings[]> m_columns;

        private Supplier<Boolean> m_useDynamic;

        private Supplier<DynamicTypeSettings> m_dynamicSettings;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            this.m_columns = initializer.getValueSupplier(ColumnSettingsRef.class);
            this.m_useDynamic = initializer.computeFromValueSupplier(CanUseDynamicRef.class);
            this.m_dynamicSettings = initializer.computeFromValueSupplier(DynamicTypeSettingsRef.class);
        }

        @Override
        public DisabledColumnsSettings[] computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            DataTableSpec tableSpec = null;
            final int dbPortIdx;
            final var inputPorts = context.getInPortSpecs();
            if (inputPorts.length == 1) {
                return new DisabledColumnsSettings[0];
            } else {
                tableSpec = (DataTableSpec)inputPorts[0];
                dbPortIdx = 1;
            }
            DBPortObject dbPortObject;
            try {
                dbPortObject = DBNodeModelHelper.asDBPortObject(inputPorts[dbPortIdx]);
                final DBTypeMappingService<?, ?> mappingService = DBTypeMappingRegistry.getInstance()
                    .getDBTypeMappingService(dbPortObject.getDBSession().getDBType());
                return Arrays
                    .stream(getColumns(tableSpec, dbPortObject, mappingService, this.m_useDynamic.get(),
                        this.m_columns.get(), this.m_dynamicSettings.get()))
                    .map(c -> new DisabledColumnsSettings(c.m_columnName, c.m_columnType, c.m_notNull))
                    .toArray(DisabledColumnsSettings[]::new);
            } catch (InvalidSettingsException ex) {
                return new DisabledColumnsSettings[0];
            }

        }

    }

    static final class KeysSettings implements NodeParameters {

        KeysSettings() {
        }

        KeysSettings(final String name, final String[] column, final boolean primary) {
            this.m_keyName = name;
            this.m_keyColumn = column;
            this.m_primaryKey = primary;
        }

        @Widget(title = "Key name", description = "The name of the key.")
        String m_keyName = "";

        @Widget(title = "Key column", description = "The columns used to define the key.")
        @ChoicesProvider(KeyColumnsProvider.class)
        @MultiSelectDropdownWidget
        String[] m_keyColumn = new String[0];

        @Widget(title = "Primary key",
            description = "If checked, the key is a primary key. Otherwise, it is a unique key.")
        boolean m_primaryKey;

        static final class KeyColumnsProvider implements StringChoicesProvider {

            private Supplier<ColumnsSettings[]> m_columns;

            @Override
            public void init(final StateProviderInitializer initializer) {
                this.m_columns = initializer.computeFromValueSupplier(ColumnSettingsRef.class);
                StringChoicesProvider.super.init(initializer);
            }

            @Override
            public List<String> choices(final NodeParametersInput context) {
                return Arrays.stream(m_columns.get()).map(s -> s.m_columnName).toList();
            }
        }
    }

    static final class DisabledKeysSettings implements NodeParameters {

        DisabledKeysSettings() {
        }

        DisabledKeysSettings(final String name, final String[] column, final boolean primary) {
            this.m_keyName = name;
            this.m_keyColumn = column;
            this.m_primaryKey = primary;
        }

        @Widget(title = "Key name", description = "The name of the key.")
        @Effect(type = EffectType.DISABLE, predicate = AlwaysPredicate.class)
        String m_keyName = "";

        @Widget(title = "Key column", description = "The columns used to define the key.")
        @Effect(type = EffectType.DISABLE, predicate = AlwaysPredicate.class)
        @ChoicesProvider(KeyColumnsProvider.class)
        @MultiSelectDropdownWidget
        String[] m_keyColumn = new String[0];

        @Widget(title = "Primary key",
            description = "If checked, the key is a primary key. Otherwise, it is a unique key.")
        @Effect(type = EffectType.DISABLE, predicate = AlwaysPredicate.class)
        boolean m_primaryKey;
    }

    @Widget(title = "Keys", description = "")
    @ArrayWidget(elementDefaultValueProvider = KeysDefaultValueProvider.class)
    @Layout(KeysSection.class)
    @ValueReference(KeysSettingsRef.class)
    @Effect(predicate = ShowDynamic.class, type = EffectType.HIDE)
    KeysSettings[] m_keys = new KeysSettings[0];

    @Widget(title = "Keys preview", description = "")
    @ArrayWidget(hasFixedSize = true, elementTitle = "Dynamic key")
    @Layout(KeysSection.class)
    @ValueProvider(KeysSettingsProvider.class)
    @Effect(predicate = ShowDynamic.class, type = EffectType.SHOW)
    DisabledKeysSettings[] m_disabledKeys = new DisabledKeysSettings[0];

    static final class KeysSettingsProvider implements StateProvider<DisabledKeysSettings[]> {

        private Supplier<ColumnsSettings[]> m_columns;

        private Supplier<Boolean> m_useDynamic;

        private Supplier<DynamicKeysSettings[]> m_dynamicSettings;

        private Supplier<KeysSettings[]> m_keys;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_columns = initializer.getValueSupplier(ColumnSettingsRef.class);
            this.m_useDynamic = initializer.getValueSupplier(CanUseDynamicRef.class);
            this.m_dynamicSettings = initializer.computeFromValueSupplier(DynamicKeysRef.class);
            this.m_keys = initializer.getValueSupplier(KeysSettingsRef.class);
        }

        @Override
        public DisabledKeysSettings[] computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            return Arrays
                .stream(getKeys(this.m_useDynamic.get(), this.m_keys.get(), this.m_dynamicSettings.get(),
                    this.m_columns.get()))
                .map(k -> new DisabledKeysSettings(k.m_keyName, k.m_keyColumn, k.m_primaryKey))
                .toArray(DisabledKeysSettings[]::new);
        }

    }

    interface KeysSettingsRef extends ParameterReference<KeysSettings[]> {
    }

    static final class KeysDefaultValueProvider implements DefaultValueProvider<KeysSettings> {

        private Supplier<ColumnsSettings[]> m_settings;

        private Supplier<KeysSettings[]> m_keys;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_settings = initializer.computeFromValueSupplier(ColumnSettingsRef.class);
            this.m_keys = initializer.computeFromValueSupplier(KeysSettingsRef.class);
            DefaultValueProvider.super.init(initializer);
        }

        @Override
        public KeysSettings computeState(final NodeParametersInput context) throws StateComputationFailureException {
            final Set<String> keys =
                Arrays.stream(this.m_keys.get()).flatMap(k -> Arrays.stream(k.m_keyColumn)).collect(Collectors.toSet());
            final var firstAvailable = Arrays.stream(this.m_settings.get()).map(c -> c.m_columnName)
                .filter(key -> !keys.contains(key)).findFirst();
            return new KeysSettings("Key" + (keys.size() + 1),
                firstAvailable.isPresent() ? new String[]{firstAvailable.get()} : new String[0], false);
        }

    }

    @Widget(title = "SQL statement", description = """
            The SQL statement to append after the regular create table statement e.g., DB specific storage \
            information. The statement gets simply appended at the end of the automatically generated create table \
            statement and executed as a single statement.
            """)
    @Layout(AdditionalOptionsSection.class)
    @TextAreaWidget
    String m_additionalSQL = "";

    static final class DynamicAvailabilityProvider implements StateProvider<Boolean> {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public Boolean computeState(final NodeParametersInput context) throws StateComputationFailureException {
            return context.getInPortSpecs().length == 2;
        }

    }

    @TextMessage(DynamicMessage.class)
    @Layout(AdditionalOptionsSection.class)
    Void m_dynamicMessage;

    static final class DynamicMessage implements TextMessage.SimpleTextMessageProvider {

        @Override
        public boolean showMessage(final NodeParametersInput context) {
            return context.getInPortSpecs().length == 1;
        }

        @Override
        public String title() {
            return "Enable Dynamic Settings with input port";
        }

        @Override
        public String description() {
            return "Use dynamic settings to create the database table based on the input table structure";
        }

        @Override
        public MessageType type() {
            return MessageType.INFO;
        }

    }

    @ValueProvider(DynamicAvailabilityProvider.class)
    @ValueReference(CanUseDynamicRef.class)
    @Persistor(DoNotPersistBoolean.class)
    boolean m_canUseDynamic;

    static final class CanUseDynamicRef implements BooleanReference {
    }

    static final class DynamicTypeSettings implements NodeParameters {

        @Section(title = "Name-Based SQL Type Mapping")
        interface NameSection {
        }

        @Section(title = "KNIME-Based SQL Type Mapping")
        @After(NameSection.class)
        interface TypeSection {
        }

        static final class NameBasedMappingSettings implements NodeParameters {

            NameBasedMappingSettings() {

            }

            NameBasedMappingSettings(final String namePattern, final FilterType filterType, final String sqlType,
                final boolean notNull) {
                this.m_namePattern = namePattern;
                this.m_filterType = filterType;
                this.m_sqlType = sqlType;
                this.m_notNull = notNull;
            }

            @Widget(title = "Name pattern", description = "The name pattern of the columns.")
            String m_namePattern = ".*";

            @Widget(title = "Column selection type",
                description = "The option allows you to select how the column is matched.")
            FilterType m_filterType = FilterType.REGEX;

            @Widget(title = "SQL type", description = "The SQL type that should be mapped to the columns.")
            @ChoicesProvider(SQLTypeProvider.class)
            String m_sqlType = "varchar(255)";

            @Widget(title = "Not null", description = "If checked, the column cannot be null.")
            boolean m_notNull = true;
        }

        @Widget(title = "Name-based SQL type mapping", description = """
                <p>
                    In the Name-Based SQL Type Mapping, a user can define the default SQL type mapping for a set of \
                    columns based on the column names. Use the "Add" button to add a new row containing the name \
                    pattern of the columns that should be mapped. The name pattern can either be a string with \
                    wildcard or a regular expression. The mappings defined in the <b>Name-Based SQL Type Mapping</b> \
                    have a <b>higher priority</b> than the mappings defined in the KNIME-Based SQL Type Mapping.
                </p>
                <p>
                    Supported wildcards are * (matches any number of characters) and ? (matches one character) e.g., \
                    KNI* would match all strings that start with KNI such as KNIME whereas KNI? would match only \
                    strings that start with KNI followed by a fourth character.
                </p>
                """)
        @ArrayWidget
        @Layout(NameSection.class)
        NameBasedMappingSettings[] m_nameBasedMapping = new NameBasedMappingSettings[0];

        static final class TypeBasedMappingSettings implements NodeParameters {

            TypeBasedMappingSettings() {

            }

            TypeBasedMappingSettings(final DataType knimeType, final String sqlType, final boolean notNull) {
                this.m_knimeType = knimeType;
                this.m_sqlType = sqlType;
                this.m_notNull = notNull;
            }

            @Widget(title = "KNIME type", description = "KNIME type the columns should be mapped from.")
            @ChoicesProvider(KnimeTypeProvider.class)
            @ValueReference(KnimeTypeRef.class)
            DataType m_knimeType;

            @Widget(title = "SQL type", description = "The SQL type that should be mapped to the columns.")
            @ChoicesProvider(KnimeSQLTypeProvider.class)
            String m_sqlType = "varchar(255)";

            @Widget(title = "Not null", description = "If checked, the column cannot be null.")
            boolean m_notNull = true;

            interface KnimeTypeRef extends ParameterReference<DataType> {
            }

            static final class KnimeTypeProvider implements DataTypeChoicesProvider {

                @Override
                public List<DataType> choices(final NodeParametersInput context) {
                    final var dbSpec =
                        context.getInPortSpecs().length == 2 ? context.getInPortSpec(1) : context.getInPortSpec(0);
                    DBTypeMappingService<?, ?> mapping = null;
                    if (dbSpec.isPresent() && dbSpec.get() instanceof DBSessionPortObjectSpec dbSessionPort
                        && dbSessionPort.isSessionExists()) {
                        final var dbType = dbSessionPort.getDBSession().getDBType();
                        mapping = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
                    }
                    Collection<DataType> basicTypes = DataTypeRegistry.getInstance().availableDataTypes();
                    if (mapping != null) {
                        basicTypes = mapping.getKnimeSourceTypes();
                    }

                    final Set<DataType> types = new HashSet<>(basicTypes);
                    for (DataType type : basicTypes) {
                        types.add(ListCell.getCollectionType(type));
                        types.add(SetCell.getCollectionType(type));
                    }
                    //also add the types from the input spec if available
                    final DataTableSpec spec = context.getInPortSpecs().length == 2
                        ? (DataTableSpec)context.getInPortSpec(0).orElse(null) : null;
                    if (spec != null) {
                        for (DataColumnSpec colSpec : spec) {
                            final DataType type = colSpec.getType();
                            types.add(type);
                            if (!type.isCollectionType()) {
                                types.add(ListCell.getCollectionType(type));
                                types.add(SetCell.getCollectionType(type));
                            }
                        }
                    }
                    final List<DataType> typeList = new ArrayList<>(types);
                    typeList.sort(DataTypeNameSorter.getInstance());
                    return typeList;
                }
            }

            static final class KnimeSQLTypeProvider implements StringChoicesProvider {

                private Supplier<DataType> m_knimeType;

                @Override
                public void init(final StateProviderInitializer initializer) {
                    this.m_knimeType = initializer.computeFromValueSupplier(KnimeTypeRef.class);
                    StringChoicesProvider.super.init(initializer);
                }

                @Override
                public List<String> choices(final NodeParametersInput context) {
                    final var dbSpec =
                        context.getInPortSpecs().length == 2 ? context.getInPortSpec(1) : context.getInPortSpec(0);
                    if (this.m_knimeType.get() != null && dbSpec.isPresent()
                        && dbSpec.get() instanceof DBSessionPortObjectSpec dbSessionPort
                        && dbSessionPort.isSessionExists()) {
                        final var dbType = dbSessionPort.getDBSession().getDBType();
                        final DBTypeMappingService<?, ?> mapping =
                            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
                        return mapping.getSQLTypes(this.m_knimeType.get()).stream().map(mapping::getColumnType)
                            .toList();
                    }
                    return List.of();
                }

            }

        }

        @Widget(title = "KNIME-based SQL type mapping", description = """
                In the KNIME-based SQL Type Mapping, a user can define the default SQL type mapping based on KNIME \
                data type.
                """)
        @ArrayWidget
        @Layout(TypeSection.class)
        TypeBasedMappingSettings[] m_knimeBasedMapping = new TypeBasedMappingSettings[0];

    }

    static final class ShowDynamic implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getBoolean(CanUseDynamicRef.class).isTrue();
        }
    }

    @Layout(DynamicTypeSection.class)
    @Effect(predicate = ShowDynamic.class, type = EffectType.SHOW)
    @ValueReference(DynamicTypeSettingsRef.class)
    DynamicTypeSettings m_dynamicTypeSettings = new DynamicTypeSettings();

    interface DynamicTypeSettingsRef extends ParameterReference<DynamicTypeSettings> {
    }

    static final class DynamicKeysSettings implements NodeParameters {

        DynamicKeysSettings() {
        }

        DynamicKeysSettings(final String keyName) {
            this.m_keyName = keyName;
        }

        DynamicKeysSettings(final String namePattern, final FilterType filterType, final String keyName,
            final boolean primaryKey) {
            this.m_namePattern = namePattern;
            this.m_filterType = filterType;
            this.m_keyName = keyName;
            this.m_primaryKey = primaryKey;
        }

        @Widget(title = "Name pattern", description = "The name pattern of the columns.")
        String m_namePattern = ".*";

        @Widget(title = "Column selection type",
            description = "The option allows you to select how the column is matched.")
        @ValueSwitchWidget
        FilterType m_filterType = FilterType.REGEX;

        @Widget(title = "Key name", description = "The name of the key.")
        String m_keyName = "";

        @Widget(title = "Primary key",
            description = "If checked, the key is a primary key. Otherwise, it is a unique key.")
        boolean m_primaryKey;
    }

    @Widget(title = "Dynamic keys", description = """
            The Dynamic Keys Settings can be used to dynamically define the key definitions based on the column names.
            The name pattern can either be a string with wildcard or a regular expression. Take a look at the \
            description of "Name-Based SQL Type Mapping" for examples of supported wildcards.
            """)
    @ArrayWidget(elementDefaultValueProvider = DynamicKeyDefaultValueProvider.class)
    @Layout(DynamicKeysSection.class)
    @Effect(predicate = ShowDynamic.class, type = EffectType.SHOW)
    @ValueReference(DynamicKeysRef.class)
    DynamicKeysSettings[] m_dynamicKeysSettings = new DynamicKeysSettings[0];

    interface DynamicKeysRef extends ParameterReference<DynamicKeysSettings[]> {
    }

    static final class DynamicKeyDefaultValueProvider implements DefaultValueProvider<DynamicKeysSettings> {

        private Supplier<DynamicKeysSettings[]> m_settings;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_settings = initializer.computeFromValueSupplier(DynamicKeysRef.class);
            DefaultValueProvider.super.init(initializer);
        }

        @Override
        public DynamicKeysSettings computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            return new DynamicKeysSettings("Key" + (this.m_settings.get().length + 1));
        }

    }

    static ColumnsSettings[] getColumns(final DataTableSpec spec, final DBPortObject dbPortObject,
        final DBTypeMappingService<?, ?> mappingService, final boolean useDynamic, final ColumnsSettings[] columns,
        final DynamicTypeSettings dynamicSettings) throws InvalidSettingsException {
        if (!useDynamic || spec == null) {
            return columns;
        } else {
            final List<ColumnsSettings> columnElements = new ArrayList<>();
            final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbPortObject.getKnimeToExternalTypeMapping()
                .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL);
            final ConsumptionPath[] consumptionPaths = knimeToExternal.getConsumptionPathsFor(spec);
            for (int colIdx = 0; colIdx < spec.getNumColumns(); colIdx++) {
                final DataColumnSpec colSpec = spec.getColumnSpec(colIdx);
                final String name = colSpec.getName();
                boolean isMatched = false;
                String sqlType = null;
                boolean notNull = false;

                for (final NameBasedMappingSettings elem : dynamicSettings.m_nameBasedMapping) {
                    final Pattern pattern = PatternUtil.compile(elem.m_namePattern,
                        elem.m_filterType == FilterType.REGEX, Pattern.CASE_INSENSITIVE);
                    final Matcher matcher = pattern.matcher(name);
                    if (matcher.matches()) {
                        sqlType = elem.m_sqlType;
                        notNull = elem.m_notNull;
                        isMatched = true;
                        break;
                    }
                }

                if (!isMatched) { // No match on name-based mapping, try to look at Knime-based mapping
                    for (final TypeBasedMappingSettings elem : dynamicSettings.m_knimeBasedMapping) {
                        final DataType colType = colSpec.getType();
                        final DataType elementType = elem.m_knimeType;
                        if (elementType != null && elementType.equals(colType)) {
                            sqlType = elem.m_sqlType;
                            notNull = elem.m_notNull;
                            isMatched = true;
                            break;
                        }
                    }
                }

                if (!isMatched) { // No match on name-based and knime-based mapping, use default value from type mapping
                    final ConsumptionPath consumptionPath = consumptionPaths[colIdx];
                    sqlType = mappingService
                        .getColumnType((SQLType)consumptionPath.getConsumerFactory().getDestinationType());
                }

                final ColumnsSettings elem = new ColumnsSettings(name, sqlType, notNull);
                columnElements.add(elem);
            }
            return columnElements.toArray(ColumnsSettings[]::new);
        }
    }

    static KeysSettings[] getKeys(final boolean useDynamic, final KeysSettings[] keys,
        final DynamicKeysSettings[] keySettings, final ColumnsSettings[] columnSettings) {
        if (!useDynamic) {
            return keys;
        }
        final List<KeysSettings> keyElements = new ArrayList<>();
        for (final DynamicKeysSettings elem : keySettings) {
            // Looking for columns that match the search pattern
            final Set<String> columns = new HashSet<>();
            final String searchPattern = elem.m_namePattern;
            final Pattern pattern =
                PatternUtil.compile(searchPattern, elem.m_filterType == FilterType.REGEX, Pattern.CASE_INSENSITIVE);
            for (final ColumnsSettings col : columnSettings) {
                final Matcher m = pattern.matcher(col.m_columnName);
                if (m.matches()) {
                    columns.add(col.m_columnName);
                }
            }

            // Add a new key if there is at least one column that matches the search pattern
            if (!columns.isEmpty()) {
                final KeysSettings newElem =
                    new KeysSettings(elem.m_keyName, columns.toArray(String[]::new), elem.m_primaryKey);
                keyElements.add(newElem);
            }
        }

        return keyElements.toArray(KeysSettings[]::new);
    }
}
