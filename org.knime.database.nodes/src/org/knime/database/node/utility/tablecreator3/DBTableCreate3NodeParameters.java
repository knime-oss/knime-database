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

import static org.knime.database.node.utility.tablecreator3.DBTableCreate3Util.getColumnsIgnoringOnPatternException;
import static org.knime.database.node.utility.tablecreator3.DBTableCreate3Util.getKeysIgnoringOnPatternException;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.booleanhelpers.DoNotPersistBoolean;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.node.DBNodeParameterUtil;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.utility.tablecreator3.BaseColumnsParameters.ColumnsParameters;
import org.knime.database.node.utility.tablecreator3.BaseColumnsParameters.DisabledColumnsParameters;
import org.knime.database.node.utility.tablecreator3.BaseKeysParameters.DisabledKeysParameters;
import org.knime.database.node.utility.tablecreator3.BaseKeysParameters.KeysParameters;
import org.knime.database.node.utility.tablecreator3.BaseKeysParameters.KeysParameters.KeysRef;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.DynamicDBTableAdapter;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.DynamicKeysParameters.DynamicKeysRef;
import org.knime.database.node.utility.tablecreator3.DynamicTypeParameters.DynamicTypeParametersRef;
import org.knime.database.node.webui.dbbrowser.DefaultDBTableAdapter;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Before;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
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
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.RadioButtonsWidget;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;
import org.knime.node.parameters.widget.message.TextMessage;
import org.knime.node.parameters.widget.message.TextMessage.MessageType;
import org.knime.node.parameters.widget.text.TextAreaWidget;

/**
 * Node Parameters for the DB Table Structure Creator node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
@DBTableAdapterProvider(value = DynamicDBTableAdapter.class, allowViews = false, validateTable = false)
public final class DBTableCreate3NodeParameters implements NodeParameters {

    static final NodeLogger LOGGER = NodeLogger.getLogger(DBTableCreate3NodeParameters.class);

    static final class DynamicDBTableAdapter extends DefaultDBTableAdapter {

        private Supplier<PortObjectSpec[]> m_specsSupplier;

        protected DynamicDBTableAdapter(final Supplier<PortObjectSpec[]> inputPortSpecSupplier) {
            super(inputPortSpecSupplier);
            m_specsSupplier = inputPortSpecSupplier;
        }

        @Override
        protected int getPortNumber() {
            return m_specsSupplier.get().length == 2 ? 1 : 0;
        }

    }

    @Section(title = "Settings")
    interface TableSettingsSection {
    }

    @Section(title = "Columns")
    @After(TableSettingsSection.class)
    @Effect(predicate = ShowDynamicParameters.class, type = EffectType.HIDE)
    interface ColumnsSection {
    }

    @Section(title = "Columns (dynamic)", sideDrawer = true, sideDrawerSetText = "Set Types")
    @After(ColumnsSection.class)
    @Before(DynamicColumnsPreview.class)
    @Effect(predicate = ShowDynamicParameters.class, type = EffectType.SHOW)
    interface DynamicColumnsSection {
    }

    @After(DynamicColumnsSection.class)
    @Before(KeysSection.class)
    interface DynamicColumnsPreview {

    }

    @Section(title = "Keys")
    @After(ColumnsSection.class)
    @Effect(predicate = ShowDynamicParameters.class, type = EffectType.HIDE)
    interface KeysSection {
    }

    @Section(title = "Keys (dynamic)", sideDrawer = true, description = DynamicKeysSection.DESCRIPTION)
    @After(KeysSection.class)
    @Before(DynamicKeysPreview.class)
    @Effect(predicate = ShowDynamicParameters.class, type = EffectType.SHOW)
    interface DynamicKeysSection {
        /** Description of the dynamic keys section. */
        String DESCRIPTION = """
                The Dynamic Keys Settings can be used to dynamically define the key definitions \
                based on the column names.
                """;
    }

    @After(DynamicKeysSection.class)
    @Before(AdditionalOptionsSection.class)
    interface DynamicKeysPreview {

    }

    @Section(title = "Additional Options")
    @After(KeysSection.class)
    interface AdditionalOptionsSection {
    }

    @Layout(TableSettingsSection.class)
    @Widget(title = "Database table selection", description = "Select a database table to use in this node.")
    DBTableSelection m_tableSelection = new DBTableSelection();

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
            @Label(value = "Execute without changing existing table",
                description = "The node will not change the table.")
            IGNORE, //
            @Label(value = "Fail during execution",
                description = "The node will fail if a table with the same name already exists in the database.")
            FAIL
    }

    @Widget(title = "If the database table exists", description = """
            If no table with the given name exists in the database a new table will be created. However if a table \
            with the entered name already exists in the database, one of the following operations is performed \
            depending on the selected option:
            """)
    @Layout(TableSettingsSection.class)
    @RadioButtonsWidget
    ActionOnTableExists m_actionOnTableExists = ActionOnTableExists.IGNORE;

    static final class DisabledKeysProvider implements StateProvider<DisabledKeysParameters[]> {

        private Supplier<DisabledColumnsParameters[]> m_disabledColumns;

        private Supplier<Boolean> m_useDynamic;

        private Supplier<DynamicKeysParameters[]> m_dynamicKeysParameters;

        private Supplier<KeysParameters[]> m_keys;

        @Override
        public void init(final StateProviderInitializer initializer) {
            m_disabledColumns = initializer.computeFromProvidedState(DisabledColumnsProvider.class);
            m_useDynamic = initializer.getValueSupplier(CanUseDynamicRef.class);
            m_dynamicKeysParameters = initializer.computeFromValueSupplier(DynamicKeysRef.class);
            m_keys = initializer.getValueSupplier(KeysRef.class);
        }

        @Override
        public DisabledKeysParameters[] computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            if (context.getInPortSpecs().length == 1) {
                return new DisabledKeysParameters[0];
            }
            KeysParameters[] keys;
            try {
                keys = getKeysIgnoringOnPatternException(m_useDynamic.get(), m_keys.get(),
                    m_dynamicKeysParameters.get(), m_disabledColumns.get());
            } catch (InvalidSettingsException e) {
                LOGGER.error("Could not determine keys from input table.", e);
                return new DisabledKeysParameters[0];

            }
            return Arrays.stream(keys).map(k -> new DisabledKeysParameters(k.m_keyName, k.m_keyColumn, k.m_primaryKey))
                .toArray(DisabledKeysParameters[]::new);
        }

    }

    @Widget(title = "Columns", description = "")
    @ArrayWidget(elementDefaultValueProvider = ColumnsDefaultValueProvider.class)
    @Layout(ColumnsSection.class)
    @ValueReference(ColumnsRef.class)
    ColumnsParameters[] m_columns = new ColumnsParameters[0];

    @Widget(title = "Columns preview", description = "")
    @ArrayWidget(hasFixedSize = true, elementTitle = "Dynamic column")
    @Layout(DynamicColumnsPreview.class)
    @ValueProvider(DisabledColumnsProvider.class)
    @Effect(predicate = ShowDynamicParameters.class, type = EffectType.SHOW)
    @Persistor(DoNotPersistDisabledColumns.class)
    DisabledColumnsParameters[] m_disabledColumns = new DisabledColumnsParameters[0];

    @Widget(title = "Keys", description = "")
    @ArrayWidget(elementDefaultValueProvider = KeysDefaultValueProvider.class)
    @Layout(KeysSection.class)
    @ValueReference(KeysRef.class)
    KeysParameters[] m_keys = new KeysParameters[0];

    @Widget(title = "Keys preview", description = "")
    @ArrayWidget(hasFixedSize = true, elementTitle = "Dynamic key")
    @Layout(DynamicKeysPreview.class)
    @ValueProvider(DisabledKeysProvider.class)
    @Effect(predicate = ShowDynamicParameters.class, type = EffectType.SHOW)
    @Persistor(DoNotPersistDisabledKeys.class)
    DisabledKeysParameters[] m_disabledKeys = new DisabledKeysParameters[0];

    @Widget(title = "SQL statement", description = """
            The SQL statement to append after the regular create table statement e.g., DB specific storage \
            information. The statement gets simply appended at the end of the automatically generated create table \
            statement and executed as a single statement.
            """)
    @Layout(AdditionalOptionsSection.class)
    @TextAreaWidget
    String m_additionalSQL = "";

    @ValueProvider(DynamicAvailabilityProvider.class)
    @ValueReference(CanUseDynamicRef.class)
    @Persistor(DoNotPersistBoolean.class)
    boolean m_canUseDynamic;

    @TextMessage(DynamicMessage.class)
    @Layout(AdditionalOptionsSection.class)
    Void m_dynamicMessage;

    @Layout(DynamicColumnsSection.class)
    @ValueReference(DynamicTypeParametersRef.class)
    DynamicTypeParameters m_dynamicTypeParameters = new DynamicTypeParameters();

    @Widget(title = "Dynamic keys", description = DynamicKeysSection.DESCRIPTION)
    @ArrayWidget(elementDefaultValueProvider = DynamicKeyDefaultValueProvider.class)
    @Layout(DynamicKeysSection.class)
    @ValueReference(DynamicKeysRef.class)
    DynamicKeysParameters[] m_dynamicKeysParameters = new DynamicKeysParameters[0];

    static final class ColumnsDefaultValueProvider implements StateProvider<ColumnsParameters> {

        private Supplier<ColumnsParameters[]> m_columns;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_columns = initializer.computeFromValueSupplier(ColumnsRef.class);
        }

        @Override
        public ColumnsParameters computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            return new ColumnsParameters(String.format("Column%d", m_columns.get().length + 1), "varchar(255)", false);
        }

    }

    static final class DisabledColumnsProvider implements StateProvider<DisabledColumnsParameters[]> {

        private Supplier<ColumnsParameters[]> m_columns;

        private Supplier<Boolean> m_useDynamic;

        private Supplier<DynamicTypeParameters> m_dynamicTypeParameters;

        private Supplier<Optional<DBType>> m_dbTypeSupplier;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_columns = initializer.getValueSupplier(ColumnsRef.class);
            m_useDynamic = initializer.computeFromValueSupplier(CanUseDynamicRef.class);
            m_dynamicTypeParameters = initializer.computeFromValueSupplier(DynamicTypeParametersRef.class);
            m_dbTypeSupplier = initializer.computeFromProvidedState(DBTypeProvider.class);
        }

        @Override
        public DisabledColumnsParameters[] computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            final var inputPorts = context.getInPortSpecs();
            final var dbType = Optional.ofNullable(m_dbTypeSupplier).map(Supplier::get).orElse(Optional.empty());
            if (inputPorts.length == 1 || dbType.isEmpty()) {
                return new DisabledColumnsParameters[0];
            }
            final var tableSpec = (DataTableSpec)inputPorts[0];
            final int dbPortIdx = 1;
            try {
                final var dbPortObject = DBNodeModelHelper.asDBPortObject(inputPorts[dbPortIdx]);
                final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());
                return Arrays
                    .stream(getColumnsIgnoringOnPatternException(tableSpec, dbPortObject, mappingService,
                        m_useDynamic.get(), m_columns.get(), m_dynamicTypeParameters.get()))
                    .map(c -> new DisabledColumnsParameters(c.m_columnName, c.m_columnType, c.m_notNull))
                    .toArray(DisabledColumnsParameters[]::new);
            } catch (InvalidSettingsException ex) {
                return new DisabledColumnsParameters[0];
            }
        }

    }

    static final class KeysDefaultValueProvider implements StateProvider<KeysParameters> {

        private Supplier<ColumnsParameters[]> m_columns;

        private Supplier<KeysParameters[]> m_keys;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_columns = initializer.computeFromValueSupplier(ColumnsRef.class);
            m_keys = initializer.computeFromValueSupplier(KeysRef.class);
        }

        @Override
        public KeysParameters computeState(final NodeParametersInput context) throws StateComputationFailureException {
            Set<String> keys = Arrays.stream(m_keys.get()) //
                .flatMap(k -> Arrays.stream(k.m_keyColumn)) //
                .collect(Collectors.toSet());

            String[] firstAvailable = Arrays.stream(m_columns.get()) //
                .map(c -> c.m_columnName) //
                .filter(key -> !keys.contains(key)) //
                .findFirst() //
                .map(k -> new String[]{k}) //
                .orElseGet(() -> new String[0]);

            return new KeysParameters("Key" + (keys.size() + 1), firstAvailable, false);
        }

    }

    static final class CanUseDynamicRef implements BooleanReference {
    }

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

    static final class DynamicMessage implements TextMessage.SimpleTextMessageProvider {

        @Override
        public boolean showMessage(final NodeParametersInput context) {
            return context.getInPortSpecs().length == 1;
        }

        @Override
        public String title() {
            return "Enable Dynamic Settings with table input port";
        }

        @Override
        public String description() {
            return "The node offers to set up dynamic columns and keys from a table input port.";
        }

        @Override
        public MessageType type() {
            return MessageType.INFO;
        }

    }

    static final class ShowDynamicParameters implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getBoolean(CanUseDynamicRef.class).isTrue();
        }
    }

    static final class DynamicKeysParameters implements NodeParameters {

        DynamicKeysParameters() {
        }

        DynamicKeysParameters(final String keyName) {
            m_keyName = keyName;
        }

        DynamicKeysParameters(final String namePattern, final RegexOrWildcard filterType, final String keyName,
            final boolean primaryKey) {
            m_namePattern = namePattern;
            m_filterType = filterType;
            m_keyName = keyName;
            m_primaryKey = primaryKey;
        }

        @Widget(title = "Name pattern", description = "The name pattern of the columns.")
        String m_namePattern = ".*";

        @Widget(title = "Pattern type", description = "Choose how to match columns.")
        @ValueSwitchWidget
        RegexOrWildcard m_filterType = RegexOrWildcard.REGEX;

        @Widget(title = "Key name", description = "The name of the key.")
        String m_keyName = "";

        @Widget(title = "Primary key",
            description = "If checked, the key is a primary key. Otherwise, it is a unique key.")
        @ValueReference(IsPrimaryKeyValueReference.class)
        @Effect(type = EffectType.DISABLE, predicate = DisablePrimaryKeyField.class)
        boolean m_primaryKey;

        @Persistor(DoNotPersistBoolean.class)
        @ValueProvider(HasPrimaryKeyValueProvider.class)
        @ValueReference(HasPrimaryKeyValueReference.class)
        boolean m_hasPrimaryKey;

        private static final class IsPrimaryKeyValueReference implements ParameterReference<Boolean> {
        }

        private static final class HasPrimaryKeyValueReference implements ParameterReference<Boolean> {
        }

        private static final class DisablePrimaryKeyField implements EffectPredicateProvider {
            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i.getBoolean(HasPrimaryKeyValueReference.class).isTrue()
                    .and(i.getBoolean(IsPrimaryKeyValueReference.class).isFalse());
            }
        }

        private static final class HasPrimaryKeyValueProvider implements StateProvider<Boolean> {

            private Supplier<DynamicKeysParameters[]> m_keysParametersSupplier;

            private Supplier<Boolean> m_hasPrimaryKeySupplier;

            @Override
            public void init(final StateProviderInitializer initializer) {
                initializer.computeBeforeOpenDialog();
                m_keysParametersSupplier = initializer.computeFromValueSupplier(DynamicKeysRef.class);
                m_hasPrimaryKeySupplier = initializer.getValueSupplier(HasPrimaryKeyValueReference.class);
            }

            @Override
            public Boolean computeState(final NodeParametersInput parametersInput)
                throws StateComputationFailureException {
                final var newHasPrimaryKey =
                    Arrays.stream(m_keysParametersSupplier.get()).anyMatch(keysSetting -> keysSetting.m_primaryKey);
                if (m_hasPrimaryKeySupplier.get() == newHasPrimaryKey) {
                    throw new StateComputationFailureException();
                }
                return newHasPrimaryKey;
            }

        }

        interface DynamicKeysRef extends ParameterReference<DynamicKeysParameters[]> {
        }
    }

    static final class DynamicKeyDefaultValueProvider implements StateProvider<DynamicKeysParameters> {

        private Supplier<DynamicKeysParameters[]> m_dynamicKeysParameters;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_dynamicKeysParameters = initializer.computeFromValueSupplier(DynamicKeysRef.class);
        }

        @Override
        public DynamicKeysParameters computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            return new DynamicKeysParameters("Key" + (m_dynamicKeysParameters.get().length + 1));
        }

    }

    interface ColumnsRef extends ParameterReference<ColumnsParameters[]> {
    }

    // TODO: UIEXT-2992: Enable sql type suggestions.
    //    static final class SQLTypeChoicesProvider extends AbstractTypeChoicesProvider {
    //
    //        @Override
    //        protected Stream<SQLType> getSQLTypeChoices(final DBTypeMappingService<?, ?> mapping) {
    //            return Arrays.stream(JDBCType.values());
    //        }
    //    }

    static final class DBTypeProvider extends DBNodeParameterUtil.DBTypeProvider {
        @Override
        public Optional<PortObjectSpec> getDBPortObjectSpec(final NodeParametersInput context) {
            return DBTableCreate3NodeParameters.getDBPortObjectSpec(context);
        }
    }

    private static Optional<PortObjectSpec> getDBPortObjectSpec(final NodeParametersInput context) {
        return context.getInPortSpecs().length == 2 ? context.getInPortSpec(1) : context.getInPortSpec(0);
    }

    static final class AlwaysPredicate implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.always();
        }
    }

    // TODO: UIEXT-2992: Enable sql type suggestions.
    //    abstract static class AbstractTypeChoicesProvider implements StringChoicesProvider {
    //        private Supplier<Optional<DBType>> m_dbTypeSupplier;
    //
    //        @Override
    //        public void init(final StateProviderInitializer initializer) {
    //            StringChoicesProvider.super.init(initializer);
    //            m_dbTypeSupplier = initializer.computeFromProvidedState(DBTypeProvider.class);
    //        }
    //
    //        @Override
    //        public final List<String> choices(final NodeParametersInput context) {
    //            final var dbType = Optional.ofNullable(m_dbTypeSupplier).map(Supplier::get).orElse(Optional.empty());
    //            if (dbType.isEmpty()) {
    //                return List.of();
    //            }
    //            final DBTypeMappingService<?, ?> mapping =
    //                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());
    //            return Arrays.stream(JDBCType.values()).map(mapping::getColumnType).toList();
    //        }
    //
    //        /**
    //         *
    //         * @param mapping the current mapping service
    //         * @return the choices as {@link SQLType} stream
    //         */
    //        protected abstract Stream<SQLType> getSQLTypeChoices(DBTypeMappingService<?, ?> mapping);
    //    }

    static final class DoNotPersistDisabledColumns extends DoNotPersistor<DisabledColumnsParameters[]> {

        @Override
        DisabledColumnsParameters[] loadDefault() {
            return new DisabledColumnsParameters[0];
        }
    }

    static final class DoNotPersistDisabledKeys extends DoNotPersistor<DisabledKeysParameters[]> {
        @Override
        DisabledKeysParameters[] loadDefault() {
            return new DisabledKeysParameters[0];
        }
    }

    abstract static class DoNotPersistor<T> implements NodeParametersPersistor<T> {

        @Override
        public T load(final NodeSettingsRO settings) throws InvalidSettingsException {
            return loadDefault();
        }

        @Override
        public void save(final T param, final NodeSettingsWO settings) {
            // do nothing
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[0][];
        }

        abstract T loadDefault();
    }

    enum RegexOrWildcard {
            @Label(value = "Regex", description = "Use a regex expressions to select multiple columns.")
            REGEX, //
            @Label(value = "Wildcard",
                description = "Use a string with wildcard expressions."
                    + " Supported wildcards are '*' (matches zero or more characters) and "
                    + "'?' (matches exactly one character).")
            WILDCARD; //
    }
}
