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
 *   May 15, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.extension.postgres.node.connector;

import java.util.List;
import java.util.function.Supplier;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings.AuthenticationType;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.BaseAuthenticationSettings.AuthenticationTypeModification;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.Credentials;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.EnumChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueProvider;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.postgres.node.connector.PostgreSQLDBConnectorNodeSettings.ConnectorModification;
import org.knime.database.extension.postgres.node.connector.PostgreSQLDBConnectorNodeSettings.DescriptionModification;
import org.knime.database.node.connector.DBConnectorAdditionalSettings;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDialectChoicesProvider;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDriverChoicesProvider;
import org.knime.database.node.connector.server.UnauthenticatedServerDBConnectorNodeSettings;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
@SuppressWarnings("restriction")
@Modification({ConnectorModification.class, DescriptionModification.class})
public class PostgreSQLDBConnectorNodeSettings extends UnauthenticatedServerDBConnectorNodeSettings {

    private static final int DEFAULT_PORT = 5432;

    PostgreSQLDBConnectorNodeSettings() {
        super(Postgres.DB_TYPE, DEFAULT_PORT);
        this.m_additionalSettings.setAttributes(
            DBConnectorNodeSettingsUtils.loadAttributes(Postgres.DB_TYPE, m_dbDialect, m_dbDriver, m_useLatestDriver));
    }

    @Override
    protected DBConnectorAdditionalSettings getAdditionalSettings() {
        return this.m_additionalSettings;
    }

    static final class ConnectorModification extends ChoicesProviderModification {

        @Override
        protected Class<? extends DBDialectChoicesProvider> getDialectProvider() {
            return PostgresDBDialectChoicesProvider.class;
        }

        @Override
        protected Class<? extends DBDriverChoicesProvider> getDriverProvider() {
            return PostgresDBDriverChoicesProvider.class;
        }

    }

    static final class PostgresDBDialectChoicesProvider extends DBDialectChoicesProvider {

        PostgresDBDialectChoicesProvider() {
            super(Postgres.DB_TYPE, true);
        }

    }

    static final class PostgresDBDriverChoicesProvider extends DBDriverChoicesProvider {

        protected PostgresDBDriverChoicesProvider() {
            super(Postgres.DB_TYPE);
        }
    }

    static final class DescriptionModification
        extends UnauthenticatedServerDBConnectorNodeSettings.ServerSettingsDescriptionModification {

        @Override
        protected String getDBTypeName() {
            return Postgres.DB_TYPE.getName();
        }

        @Override
        protected int getDefaultPort() {
            return DEFAULT_PORT;
        }
    }

    @Layout(AuthenticationSection.class)
    @WidgetGroup.Modification(ChangeAvailableAuthenticationModification.class)
    AuthenticationSettings m_authentication =
        new AuthenticationSettings(AuthenticationType.USER_PWD, new Credentials());

    static final class ChangeAvailableAuthenticationModification extends AuthenticationTypeModification {

        @Override
        protected Class<? extends EnumChoicesProvider<AuthenticationType>> getAuthenticationTypeChoicesProvider() {
            return AvailableAuthenticationTypesProvider.class;
        }
    }

    static final class AvailableAuthenticationTypesProvider implements EnumChoicesProvider<AuthenticationType> {

        private static final List<AuthenticationType> TYPES =
            List.of(AuthenticationSettings.AuthenticationType.USER_PWD, //
                AuthenticationSettings.AuthenticationType.KERBEROS);

        @Override
        public List<AuthenticationType> choices(final DefaultNodeSettingsContext context) {
            return TYPES;
        }
    }

    void validateAuthenticationSettings() throws InvalidSettingsException {
        final var authType = m_authentication.getType();
        final var validTypes = AvailableAuthenticationTypesProvider.TYPES;
        validateAuthType(authType, validTypes);
    }

    @Layout(AdditionalSettingsSection.class)
    @ValueProvider(DBConnectorAdditionalDBSettingsStateProvider.class)
    PostgresSQLDBConnectorNodeAdditionalSettings m_additionalSettings =
        new PostgresSQLDBConnectorNodeAdditionalSettings();

    static final class DBConnectorAdditionalDBSettingsStateProvider
        implements StateProvider<PostgresSQLDBConnectorNodeAdditionalSettings> {

        private Supplier<String> m_dbDialect;

        private Supplier<String> m_dbDriver;

        private Supplier<Boolean> m_useLatestDriver;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbDialect = initializer.computeFromValueSupplier(DBDialectRef.class);
            this.m_dbDriver = initializer.getValueSupplier(DBDriverRef.class);
            this.m_useLatestDriver = initializer.getValueSupplier(DBLatestDriverRef.class);
        }

        @Override
        public PostgresSQLDBConnectorNodeAdditionalSettings computeState(final DefaultNodeSettingsContext context) {
            final var settings = new PostgresSQLDBConnectorNodeAdditionalSettings();
            settings.setAttributes(DBConnectorNodeSettingsUtils.loadAttributes(Postgres.DB_TYPE, this.m_dbDialect.get(),
                this.m_dbDriver.get(), this.m_useLatestDriver.get()));
            return settings;
        }

    }
}
