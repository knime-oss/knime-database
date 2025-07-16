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

import java.util.List;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.layout.After;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings.AuthenticationType;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Advanced;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ArrayWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.ChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.BooleanReference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Effect;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Effect.EffectType;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDialectChoicesProvider;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDriverChoicesProvider;
import org.knime.database.node.connector.component.DBConnectorNodeInputMapping;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter;
import org.knime.database.node.connector.component.DBConnectorNodeOutputMapping;
import org.knime.database.node.connector.component.DBTypeUtils.DBTypeRef;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
public abstract class SpecificDBConnectorNodeSettings implements DefaultNodeSettings {

    /**
     * @return the additional settings for the specific database connector node
     */
    protected abstract DBConnectorAdditionalSettings getAdditionalSettings();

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
    protected interface DBDialectRef extends Reference<String>, Modification.Reference {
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
    protected interface DBDriverRef extends Reference<String>, Modification.Reference {
    }

    /**
     * DB type.
     */
    @ValueReference(DBTypeRef.class)
    @Layout(DBSettingsSection.class)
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
     * Use this modification to add DB type specific choices provides to the dialect and driver fields.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    protected abstract static class ChoicesProviderModification implements WidgetGroup.Modifier {

        @Override
        public void modify(final WidgetGroupModifier group) {
            group.find(DBDialectRef.class).addAnnotation(ChoicesProvider.class).withValue(getDialectProvider())
                .modify();
            group.find(DBDriverRef.class).addAnnotation(ChoicesProvider.class).withValue(getDriverProvider()).modify();
        }

        /**
         * @return a db type specific dialect choices provider.
         */
        protected abstract Class<? extends DBDialectChoicesProvider> getDialectProvider();

        /**
         * @return a db type specific driver choices provider.
         */
        protected abstract Class<? extends DBDriverChoicesProvider> getDriverProvider();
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
}
