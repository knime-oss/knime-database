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
 *   Feb 18, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.generic;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.layout.After;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings.AuthenticationType;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.BaseAuthenticationSettings.AuthenticationTypeModification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ArrayWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.ChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.EnumChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoice;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.BooleanReference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Effect;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Effect.EffectType;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.component.attribute.DisplayedAttributeRepository;
import org.knime.database.node.connector.component.DBConnectorNodeInputMapping;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter;
import org.knime.database.node.connector.component.DBConnectorNodeOutputMapping;
import org.knime.database.node.connector.component.DBTypeUtils.DBTypeRef;
import org.knime.database.node.connector.component.DBTypeUtils.DBTypeStateProvider;
import org.knime.database.util.DerivableProperties;

/**
 * The settings for the "DB Connector" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
final class DBConnectorNodeSettings implements DefaultNodeSettings {

    static final String ID_JDBC_PROPERTIES_ATTRIBUTE = DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES.getId();

    private static final Predicate<Attribute<?>> PREDICATE_JDBC_PROPERTIES_ATTRIBUTE =
        attribute -> attribute != null && ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId());

    public static Map<String, String> getJDBCAttributes(final Attribute<?> attribute) {
        final var map = new HashMap<String, String>();
        if (DerivableProperties.class.isAssignableFrom(attribute.getValueType())) {
            ((DerivableProperties)attribute.getValue()).entrySet().stream()
                .forEach(entry -> map.put(entry.getKey(), entry.getValue().getValue()));
        } else {
            ((Properties)attribute.getValue()).entrySet().forEach(entry -> {
                if (entry.getKey() instanceof String key && entry.getValue() instanceof String value) {
                    map.put(key, value);
                } else {
                    throw new IllegalArgumentException("properties contains non-String key or value.");
                }
            });
        }
        return map;
    }

    private static DBConnectorNodeJDBCParameter[] getDefaultJDBCParameters(final DBDriverWrapper driver) {
        final Optional<Attribute<?>> parameter =
            driver.getAttributes().getEditableAttributes().stream().filter(PREDICATE_JDBC_PROPERTIES_ATTRIBUTE)
                .filter(attribute -> Properties.class.isAssignableFrom(attribute.getValueType())
                    || DerivableProperties.class.isAssignableFrom(attribute.getValueType()))
                .findFirst();
        if (parameter.isPresent()) {
            return getJDBCAttributes(parameter.get()).entrySet().stream()
                .map(entry -> new DBConnectorNodeJDBCParameter(entry.getKey(), entry.getValue()))
                .toArray(DBConnectorNodeJDBCParameter[]::new);
        }
        return new DBConnectorNodeJDBCParameter[0];
    }

    DBConnectorNodeSettings() {
        this.m_dbType = DBType.DEFAULT.getId();
        this.m_dbDialect = DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(DBType.DEFAULT).getId();
        final var driver = DBDriverRegistry.getInstance().getLatestDriver(DBType.DEFAULT);
        this.m_dbDriver = driver != null ? driver.getDriverDefinition().getId() : "";
        this.m_dbUrl = driver != null ? driver.getURLTemplate() : "";
        if (driver != null) {
            this.m_jdbcParameters = getDefaultJDBCParameters(driver);
        }
    }

    @Section(title = "Database Settings")
    interface DBSettingsSection {
    }

    @Section(title = "Database Driver")
    @After(DBSettingsSection.class)
    interface DBDriverSection {
    }

    @Section(title = "Authentication")
    @After(DBDriverSection.class)
    interface AuthenticationSection {
    }

    @Section(title = "JDBC Parameters")
    @After(AuthenticationSection.class)
    interface JDBCSection {
    }

    @Section(title = "Input Type Mapping", advanced = true, sideDrawer = true)
    @After(JDBCSection.class)
    interface InputMappingSection {
    }

    @Section(title = "Output Type Mapping", advanced = true, sideDrawer = true)
    @After(InputMappingSection.class)
    interface OutputMappingSection {
    }

    @Section(title = "Additional Settings", advanced = true, sideDrawer = true)
    @After(OutputMappingSection.class)
    interface AdditionalSettingsSection {
    }

    @Widget(title = "Database type", description = """
            This option allows you to explicitly define the type of database the node connects to. Depending on the \
            database type the SQL dialect, the supported data types and statement such as insert, update, delete or \
            drop as well as the aggregation functions might differ.
            """)
    @ChoicesProvider(DBTypeChoicesProvider.class)
    @ValueReference(DBTypeRef.class)
    @Layout(DBSettingsSection.class)
    String m_dbType;

    @Widget(title = "Database dialect", description = "Choose the registered database dialect here.")
    @ChoicesProvider(DBDialectChoicesProvider.class)
    @ValueReference(DBDialectRef.class)
    @ValueProvider(DBDialectStateProvider.class)
    @Layout(DBSettingsSection.class)
    String m_dbDialect;

    @Widget(title = "Database URL",
        description = "Enter the database name here, for example jdbc:mysql://host:port/database_name")
    @Layout(DBSettingsSection.class)
    @ValueProvider(DBUrlStateProvider.class)
    String m_dbUrl;

    @Widget(title = "Use latest driver version available", description = """
            If selected, upon execution the node will automatically use the driver with the latest (highest) \
            driver version that is available for the current database type. This has the advantage that you do \
            not need to touch the workflow after a driver update. However, the workflow might break in the rare case \
            that the behavior of the driver e.g. type mapping changes with the newer version.
            """)
    @ValueReference(DBLatestDriverRef.class)
    @Layout(DBDriverSection.class)
    boolean m_useLatestDriver = true;

    @Widget(title = "Database driver", description = """
            Choose the JDBC driver to connect to the database here. You can select a specific version of the \
            registered drivers via the drop-down list. Additional drivers can be registered via KNIME's preference \
            page "KNIME -> Databases".
            """)
    @ChoicesProvider(DBDriverChoicesProvider.class)
    @ValueReference(DBDriverRef.class)
    @ValueProvider(DBDriverStateProvider.class)
    @Layout(DBDriverSection.class)
    @Effect(predicate = DBLatestDriverRef.class, type = EffectType.DISABLE)
    String m_dbDriver;

    @Layout(JDBCSection.class)
    @Widget(title = "JDBC parameters", description = "")
    @ArrayWidget(addButtonText = "Add parameter", elementTitle = "Parameter")
    DBConnectorNodeJDBCParameter[] m_jdbcParameters = new DBConnectorNodeJDBCParameter[0];

    @Layout(AuthenticationSection.class)
    @WidgetGroup.Modification(ChangeAvailableAuthenticationModification.class)
    AuthenticationSettings m_authentication = new AuthenticationSettings();

    static final class ChangeAvailableAuthenticationModification extends AuthenticationTypeModification {

        @Override
        protected Class<? extends EnumChoicesProvider<AuthenticationType>> getAuthenticationTypeChoicesProvider() {
            return AvailableAuthenticationTypesProvider.class;
        }
    }

    static final class AvailableAuthenticationTypesProvider implements EnumChoicesProvider<AuthenticationType> {

        private static final List<AuthenticationType> TYPES = List.of(//
            AuthenticationSettings.AuthenticationType.USER, //
            AuthenticationSettings.AuthenticationType.USER_PWD, //
            AuthenticationSettings.AuthenticationType.KERBEROS, //
            AuthenticationSettings.AuthenticationType.NONE);

        @Override
        public List<AuthenticationType> choices(final DefaultNodeSettingsContext context) {
            return TYPES;
        }
    }

    interface DBDialectRef extends Reference<String> {
    }

    static final class DBLatestDriverRef implements BooleanReference {
    }

    interface DBDriverRef extends Reference<String> {
    }

    static final class DBTypeChoicesProvider implements StringChoicesProvider {
        @Override
        public List<StringChoice> computeState(final DefaultNodeSettingsContext context) {
            return DBTypeRegistry.getInstance().getRegisteredDBTypes().stream()
                .map(type -> new StringChoice(type.getId(), type.getName())).sorted((p1, p2) -> {
                    if (p1.id().equals(DBType.DEFAULT.getId())) {
                        return -1;
                    }
                    if (p2.id().equals(DBType.DEFAULT.getId())) {
                        return 1;
                    }
                    return p1.text().compareTo(p2.text());
                }).toList();
        }
    }

    static final class DBDialectStateProvider implements StateProvider<String> {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public String computeState(final DefaultNodeSettingsContext context) {
            final var dbType = this.m_dbType.get();
            if (dbType.isPresent()) {
                return DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(dbType.get()).getId();
            }
            return null;
        }

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeStateProvider.class);
        }
    }

    static final class DBDialectChoicesProvider implements StringChoicesProvider {
        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeStateProvider.class);
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public List<StringChoice> computeState(final DefaultNodeSettingsContext context) {
            final var dbType = this.m_dbType.get();
            if (dbType.isPresent()) {
                return DBSQLDialectRegistry.getInstance().getFactoriesFor(dbType.get()).stream()
                    .map(factory -> new StringChoice(factory.getId(), factory.getName()))
                    .sorted((p1, p2) -> p1.text().compareTo(p2.text())).toList();
            }
            return List.of();
        }
    }

    static final class DBUrlStateProvider implements StateProvider<String> {
        private Supplier<String> m_dbDriver;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbDriver = initializer.computeFromValueSupplier(DBDriverRef.class);
        }

        @Override
        public String computeState(final DefaultNodeSettingsContext context) {
            final var driver = DBDriverRegistry.getInstance().getDriver(this.m_dbDriver.get());
            if (driver.isEmpty()) {
                return "";
            }
            return driver.get().getURLTemplate();
        }
    }

    static final class DBDriverStateProvider implements StateProvider<String> {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeStateProvider.class);
        }

        @Override
        public String computeState(final DefaultNodeSettingsContext context) {
            final var dbType = this.m_dbType.get();
            if (dbType.isPresent()) {
                final var dbDriver = DBDriverRegistry.getInstance().getLatestDriver(dbType.get());
                return dbDriver == null ? null : dbDriver.getDriverDefinition().getId();
            }
            return null;
        }
    }

    static final class DBDriverChoicesProvider implements StringChoicesProvider {
        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeStateProvider.class);
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public List<StringChoice> computeState(final DefaultNodeSettingsContext context) {
            final var dbType = this.m_dbType.get();
            if (dbType.isPresent()) {
                return DBDriverRegistry.getInstance().getDrivers(dbType.get()).stream()
                    .map(driver -> new StringChoice(driver.getDriverDefinition().getId(),
                        driver.getDriverDefinition().getName()))
                    .toList();
            }
            return List.of();
        }
    }

    @Layout(AdditionalSettingsSection.class)
    @ValueProvider(DBConnectorAdditionalDBSettingsStateProvider.class)
    DBConnectorNodeAdditionalDBSettings m_additionalSettings = new DBConnectorNodeAdditionalDBSettings();

    static final class DBConnectorAdditionalDBSettingsStateProvider
        implements StateProvider<DBConnectorNodeAdditionalDBSettings> {

        private static final String ID_JDBC_PROPERTIES_ATTRIBUTE =
            DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES.getId();

        private Supplier<Optional<DBType>> m_dbType;

        private Supplier<String> m_dbDialect;

        private Supplier<String> m_dbDriver;

        private Supplier<Boolean> m_useLatestDriver;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeStateProvider.class);
            this.m_dbDialect = initializer.computeFromValueSupplier(DBDialectRef.class);
            this.m_dbDriver = initializer.getValueSupplier(DBDriverRef.class);
            this.m_useLatestDriver = initializer.getValueSupplier(DBLatestDriverRef.class);
        }

        @Override
        public DBConnectorNodeAdditionalDBSettings computeState(final DefaultNodeSettingsContext context) {
            final var settings = new DBConnectorNodeAdditionalDBSettings();
            settings.setAttributes(
                load(this.m_dbType.get(), this.m_dbDialect.get(), this.m_dbDriver.get(), this.m_useLatestDriver.get()));
            return settings;
        }

        public static List<Attribute<? extends Serializable>> load(final Optional<DBType> dbType,
            final String dbDialectStr, final String dbDriverStr, final boolean useLatestDriver) {
            if (dbType.isEmpty()) {
                return List.of();
            }
            final var dbFactories = DBAgentRegistry.getInstance().getFactories(dbType.get());
            final var dbDialect = DBSQLDialectRegistry.getInstance().getFactory(dbType.get(), dbDialectStr);
            final var dbDriver =
                useLatestDriver ? Optional.of(DBDriverRegistry.getInstance().getLatestDriver(dbType.get()))
                    : DBDriverRegistry.getInstance().getDriver(dbDriverStr == null ? "" : dbDriverStr);
            DisplayedAttributeRepository attributeRepository = new DisplayedAttributeRepository();
            attributeRepository.bind(() -> dbFactories,
                factories -> factories == null ? null
                    : factories.entrySet().stream().map(entry -> entry.getValue().getAttributes(entry.getKey()))
                        .collect(Collectors.toCollection(() -> new ArrayList<>(factories.size()))));
            attributeRepository.bind(() -> dbDialect,
                factory -> factory.isEmpty() ? null : Collections.singleton(factory.get().getAttributes()));

            if (dbDriver.isPresent()) {
                attributeRepository.bind(() -> dbDriver,
                    driver -> driver.isEmpty() ? null : Collections.singleton(driver.get().getAttributes()));
            }

            final var attributes = attributeRepository.getAllAttributes().stream().collect(Collectors.toSet());
            attributes.addAll(
                dbType.get().getDefaultAttributeDefinitionSupplier().getConnectionAttributes().getEditableAttributes());

            return attributes.stream()
                .filter(attribute -> attribute != null && !ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId()))
                .collect(Collectors.toList());
        }

    }

    @Layout(InputMappingSection.class)
    @ValueProvider(InputMappingStateProvider.class)
    DBConnectorNodeInputMapping m_inputMapping = new DBConnectorNodeInputMapping();

    @Layout(OutputMappingSection.class)
    @ValueProvider(OutputMappingStateProvider.class)
    @ValueReference(OutputMappingRef.class)
    DBConnectorNodeOutputMapping m_outputMapping = new DBConnectorNodeOutputMapping();

    interface OutputMappingRef extends Reference<DBConnectorNodeOutputMapping> {

    }

    static final class InputMappingStateProvider implements StateProvider<DBConnectorNodeInputMapping> {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeStateProvider.class);
        }

        @Override
        public DBConnectorNodeInputMapping computeState(final DefaultNodeSettingsContext context) {
            final var dbType = this.m_dbType.get();
            if (dbType.isPresent()) {
                return new DBConnectorNodeInputMapping(dbType.get());
            }
            return new DBConnectorNodeInputMapping();
        }
    }

    static final class OutputMappingStateProvider implements StateProvider<DBConnectorNodeOutputMapping> {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeStateProvider.class);
        }

        @Override
        public DBConnectorNodeOutputMapping computeState(final DefaultNodeSettingsContext context) {
            final var dbType = this.m_dbType.get();
            if (dbType.isPresent()) {
                return new DBConnectorNodeOutputMapping(dbType.get());
            }
            return new DBConnectorNodeOutputMapping();
        }
    }
}
