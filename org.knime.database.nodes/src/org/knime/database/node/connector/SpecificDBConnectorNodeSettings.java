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
 *   May 26, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector;

import java.io.Serializable;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DynamicSettingsWidget.ImperativeDialogProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings.AuthenticationType;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.BaseAuthenticationSettings.AuthenticationTypeModification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDialectChoicesProvider;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDriverChoicesProvider;
import org.knime.database.node.connector.component.DBConnectorNodeAdditionalSettingsUtils.AbstractAttributesProvider;
import org.knime.database.node.connector.component.DBConnectorNodeAdditionalSettingsUtils.AbstractDBConnectorAdditionalSettingsValueProvider;
import org.knime.database.node.connector.component.DBConnectorNodeAdditionalSettingsUtils.AbstractDBConnectorDynamicAdditionalSettingsDialogProvider;
import org.knime.database.node.connector.component.DBConnectorNodeAdditionalSettingsUtils.AdditionalSettings;
import org.knime.database.node.connector.component.DBConnectorNodeAdditionalSettingsUtils.AdditionalSettings.AdditionalSettingsModification;
import org.knime.database.node.connector.component.DBConnectorNodeInputMapping;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter.AbstractJDBCProvider;
import org.knime.database.node.connector.component.DBConnectorNodeOutputMapping;
import org.knime.database.node.connector.component.DBTypeUtils.DBTypeRef;
import org.knime.node.parameters.Advanced;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.updates.util.BooleanReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
public abstract class SpecificDBConnectorNodeSettings implements NodeParameters {

    /**
     * @param dbType
     */
    protected SpecificDBConnectorNodeSettings(final DBType dbType) {
        this.m_dbType = dbType.getId();
        this.m_dbDialect = DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(dbType).getId();
        final var driver = DBDriverRegistry.getInstance().getLatestDriver(dbType);
        this.m_dbDriver = driver != null ? driver.getDriverDefinition().getId() : "";
        if (driver != null) {
            this.m_jdbcParameters = DBConnectorNodeSettingsUtils.getDefaultJDBCParameters(driver);
        }
        this.m_inputMapping = new DBConnectorNodeInputMapping(dbType);
        this.m_outputMapping = new DBConnectorNodeOutputMapping(dbType);
        this.m_additionalSettings.m_attributes = DBConnectorNodeSettingsUtils
            .loadAttributes(dbType, this.m_dbDialect, this.m_dbDriver, this.m_useLatestDriver).stream()
            .collect(Collectors.toMap(Attribute::getId, Attribute::getDefaultValue));
    }

    /**
     * Database settings like driver, dialect, etc.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    @Section(title = "Configuration")
    protected interface DBSettingsSection {
    }

    /**
     * Connection settings like host, port, etc.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    @Section(title = "Connection")
    @After(DBSettingsSection.class)
    protected interface ConnectionSection {
    }

    /**
     * Location settings for databases that use files or in-memory.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    @Section(title = "Location")
    @After(ConnectionSection.class)
    protected interface LocationSection {
    }

    /**
     * Authentication settings.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    @Section(title = "Authentication")
    @After(LocationSection.class)
    protected interface AuthenticationSection {
    }

    /**
     * JDBC parameters.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    @Section(title = "JDBC Parameters")
    @After(AuthenticationSection.class)
    protected interface JDBCSection {
    }

    /**
     * Input mapping settings.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    @Section(title = "Input Type Mapping", sideDrawer = true)
    @Advanced
    @After(JDBCSection.class)
    protected interface InputMappingSection {
    }

    /**
     * Output mapping settings.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    @Section(title = "Output Type Mapping", sideDrawer = true)
    @Advanced
    @After(InputMappingSection.class)
    protected interface OutputMappingSection {
    }

    /**
     * Additional settings.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    @Section(title = "Additional Settings", sideDrawer = true)
    @Advanced
    @After(OutputMappingSection.class)
    protected interface AdditionalSettingsSection {
    }

    /**
     * Reference to the dialect field.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    protected interface DBDialectRef extends ParameterReference<String>, Modification.Reference {
    }

    /**
     * Reference to the use latest driver field.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    protected static final class DBLatestDriverRef implements BooleanReference {
    }

    /**
     * Reference to the driver field.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    protected interface DBDriverRef extends ParameterReference<String>, Modification.Reference {
    }

    interface DBConnectorJDBCParametersRef extends Modification.Reference {

    }

    /**
     * DB type.
     */
    @ValueReference(DBTypeRef.class)
    public String m_dbType;

    /**
     * DB dialect.
     */
    @Widget(title = "Database dialect", description = "Choose the registered database dialect here.")
    @ValueReference(DBDialectRef.class)
    @Modification.WidgetReference(DBDialectRef.class)
    @Layout(DBSettingsSection.class)
    public String m_dbDialect;

    /**
     * Use latest driver.
     */
    @Widget(title = "Use latest driver version available", description = """
            If selected, upon execution the node will automatically use the driver with the latest (highest) \
            driver version that is available for the current database type. This has the advantage that you do \
            not need to touch the workflow after a driver update. However, the workflow might break in the rare case \
            that the behavior of the driver e.g. type mapping changes with the newer version.
            """)
    @ValueReference(DBLatestDriverRef.class)
    @Layout(DBSettingsSection.class)
    public boolean m_useLatestDriver = true;

    /**
     * DB driver.
     */
    @Widget(title = "Database driver", description = """
            Choose the JDBC driver to connect to the database here. You can select a specific version of the \
            registered drivers via the drop-down list. Additional drivers can be registered via KNIME's preference \
            page "KNIME -> Databases".
            """)
    @ValueReference(DBDriverRef.class)
    @Modification.WidgetReference(DBDriverRef.class)
    @Layout(DBSettingsSection.class)
    @Effect(predicate = DBLatestDriverRef.class, type = EffectType.DISABLE)
    public String m_dbDriver;

    /**
     * JDBC parameters.
     */
    @Layout(JDBCSection.class)
    @Widget(title = "JDBC parameters", description = "")
    @ArrayWidget(addButtonText = "Add parameter", elementTitle = "Parameter")
    @ValueProvider(SpecificJDBCProvider.class)
    @Modification.WidgetReference(DBConnectorJDBCParametersRef.class)
    public DBConnectorNodeJDBCParameter[] m_jdbcParameters = new DBConnectorNodeJDBCParameter[0];

    /**
     * Input mapping.
     */
    @Layout(InputMappingSection.class)
    public DBConnectorNodeInputMapping m_inputMapping = new DBConnectorNodeInputMapping();

    /**
     * Output mapping.
     */
    @Layout(OutputMappingSection.class)
    public DBConnectorNodeOutputMapping m_outputMapping = new DBConnectorNodeOutputMapping();

    /**
     * Additional attributes.
     */
    @Layout(AdditionalSettingsSection.class)
    @ValueProvider(DBConnectorAdditionalDBSettingsValueProvider.class)
    @Modification(DBConnectorAdditionalSettingsModification.class)
    public AdditionalSettings m_additionalSettings = new AdditionalSettings();

    static final class SpecificJDBCProvider extends AbstractJDBCProvider {

        private Supplier<String> m_dbType;

        private Supplier<String> m_dbDriver;

        private Supplier<Boolean> m_useLatestDriver;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.getValueSupplier(DBTypeRef.class);
            this.m_dbDriver = initializer.computeFromValueSupplier(DBDriverRef.class);
            this.m_useLatestDriver = initializer.getValueSupplier(DBLatestDriverRef.class);
        }

        @Override
        protected Optional<DBType> getDBType() {
            return DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
        }

        @Override
        protected String getDriver() {
            return this.m_dbDriver.get();
        }

        @Override
        protected boolean getUseLatestDriver() {
            return this.m_useLatestDriver.get();
        }

    }

    static final class AttributesProvider extends AbstractAttributesProvider {

        private Supplier<String> m_dbType;

        private Supplier<String> m_dbDialect;

        private Supplier<String> m_dbDriver;

        private Supplier<Boolean> m_useLatestDriver;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.getValueSupplier(DBTypeRef.class);
            this.m_dbDialect = initializer.computeFromValueSupplier(DBDialectRef.class);
            this.m_dbDriver = initializer.computeFromValueSupplier(DBDriverRef.class);
            this.m_useLatestDriver = initializer.getValueSupplier(DBLatestDriverRef.class);
        }

        @Override
        protected Optional<DBType> getDBType() {
            return DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
        }

        @Override
        protected String getDialect() {
            return this.m_dbDialect.get();
        }

        @Override
        protected String getDriver() {
            return this.m_dbDriver.get();
        }

        @Override
        protected boolean getUseLatestDriver() {
            return this.m_useLatestDriver.get();
        }

    }

    static final class SpecificDBConnectorNodeDynamicAdditionalDBSettingsDialogProvider
        extends AbstractDBConnectorDynamicAdditionalSettingsDialogProvider {

        private Supplier<List<Attribute<? extends Serializable>>> m_attributes;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_attributes = initializer.computeFromProvidedState(AttributesProvider.class);
            super.init(initializer);
        }

        @Override
        protected List<Attribute<? extends Serializable>> getAttributes() {
            return this.m_attributes.get();
        }

    }

    static final class DBConnectorAdditionalSettingsModification extends AdditionalSettingsModification {

        @Override
        protected Class<? extends ImperativeDialogProvider> getDialogProvider() {
            return SpecificDBConnectorNodeDynamicAdditionalDBSettingsDialogProvider.class;
        }
    }

    static final class DBConnectorAdditionalDBSettingsValueProvider
        extends AbstractDBConnectorAdditionalSettingsValueProvider {

        private Supplier<List<Attribute<? extends Serializable>>> m_attributes;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_attributes = initializer.computeFromProvidedState(AttributesProvider.class);
        }

        @Override
        protected List<Attribute<? extends Serializable>> getAttributes() {
            return this.m_attributes.get();
        }

    }

    /**
     * Use this modification to add DB type specific choices provides to the dialect and driver fields.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    protected abstract static class ChoicesProviderModification implements Modification.Modifier {

        @Override
        public void modify(final Modification.WidgetGroupModifier group) {
            group.find(DBDialectRef.class).addAnnotation(ChoicesProvider.class).withValue(getDialectProvider())
                .modify();
            group.find(DBDriverRef.class).addAnnotation(ChoicesProvider.class).withValue(getDriverProvider()).modify();
            group.find(DBConnectorJDBCParametersRef.class).modifyAnnotation(Widget.class)
                .withProperty("description", getJDBCDescription()).modify();
        }

        /**
         * @return a db type specific dialect choices provider.
         */
        protected abstract Class<? extends DBDialectChoicesProvider> getDialectProvider();

        /**
         * @return a db type specific driver choices provider.
         */
        protected abstract Class<? extends DBDriverChoicesProvider> getDriverProvider();

        /**
         * @return the description of the JDBC parameter field.
         * @since 5.7
         */
        protected String getJDBCDescription() {
            return "";
        };
    }

    /**
     * When using the modification, it will still be possible to set invalid authentication types via flow variable.
     * I.e., the model should use this method to validate against the available types.
     *
     * @param authType the authentication type to validate
     * @param validTypes the list of valid authentication types
     * @throws InvalidSettingsException if the authentication type is not valid
     */
    public static void validateAuthType(final AuthenticationType authType, final List<AuthenticationType> validTypes)
        throws InvalidSettingsException {
        if (!validTypes.contains(authType)) {
            throw new InvalidSettingsException(String.format(
                "Unknown authentication type %s. This connector only supports authentication types NONE and PWD.",
                authType, toEnumeration(validTypes.stream().map(Enum::name).toList())));
        }
    }

    private static String toEnumeration(final List<String> items) {
        CheckUtils.checkArgument(items.size() > 1, "Cannot enumerate less than two items.");
        final var lastItem = items.get(items.size() - 1);
        final var otherItems = items.subList(0, items.size() - 1);
        return String.format("%s and %s", String.join(", ", otherItems), lastItem);
    }

    /**
     * Can be overwritten and used to limit the available authentication types.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     * @since 5.7
     */
    protected abstract static class DBAuthenticationTypeModification extends AuthenticationTypeModification {
        @Override
        protected Optional<String> getAuthenticationTypeDescription() {
            return Optional
                .of("The type of the used authentication. Available options may vary depending on the database type.");
        }
    }
}
