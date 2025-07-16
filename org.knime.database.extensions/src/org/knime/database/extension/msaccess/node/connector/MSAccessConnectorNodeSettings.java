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
 *   May 27, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.extension.msaccess.node.connector;

import java.util.List;
import java.util.function.Supplier;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.LocalFileReaderWidget;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings.AuthenticationType;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.BaseAuthenticationSettings.AuthenticationTypeModification;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.Credentials;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.EnumChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueProvider;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.msaccess.node.connector.MSAccessConnectorNodeSettings.ConnectorModification;
import org.knime.database.node.connector.DBConnectorAdditionalSettings;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDialectChoicesProvider;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDriverChoicesProvider;
import org.knime.database.node.connector.SpecificDBConnectorNodeSettings;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
@Modification(ConnectorModification.class)
public class MSAccessConnectorNodeSettings extends SpecificDBConnectorNodeSettings {

    MSAccessConnectorNodeSettings() {
        super(MSAccess.DB_TYPE);
        this.m_additionalSettings.setAttributes(DBConnectorNodeSettingsUtils.loadAttributes(MSAccess.DB_TYPE,
            this.m_dbDialect, this.m_dbDriver, this.m_useLatestDriver));
    }

    @Override
    protected DBConnectorAdditionalSettings getAdditionalSettings() {
        return this.m_additionalSettings;
    }

    static final class ConnectorModification extends ChoicesProviderModification {

        @Override
        protected Class<? extends DBDialectChoicesProvider> getDialectProvider() {
            return MSAccessDBDialectChoicesProvider.class;
        }

        @Override
        protected Class<? extends DBDriverChoicesProvider> getDriverProvider() {
            return MSAccessDBDriverChoicesProvider.class;
        }

    }

    static final class MSAccessDBDialectChoicesProvider extends DBDialectChoicesProvider {

        MSAccessDBDialectChoicesProvider() {
            super(MSAccess.DB_TYPE, true);
        }

    }

    static final class MSAccessDBDriverChoicesProvider extends DBDriverChoicesProvider {

        protected MSAccessDBDriverChoicesProvider() {
            super(MSAccess.DB_TYPE);
        }
    }

    @Widget(title = "Path", description = """
            The path to the MSAccess database file. The corresponding driver URL template variable is file.
            """)
    @Layout(LocationSection.class)
    @LocalFileReaderWidget(fileExtensions = {"accdb", "mdb"})
    String m_dbPath = "";

    @Layout(AuthenticationSection.class)
    @WidgetGroup.Modification(ChangeAvailableAuthenticationModification.class)
    AuthenticationSettings m_authentication = new AuthenticationSettings(AuthenticationType.NONE, new Credentials());

    static final class ChangeAvailableAuthenticationModification extends AuthenticationTypeModification {
        @Override
        protected Class<? extends EnumChoicesProvider<AuthenticationType>> getAuthenticationTypeChoicesProvider() {
            return AvailableAuthenticationTypesProvider.class;
        }
    }

    static final class AvailableAuthenticationTypesProvider implements EnumChoicesProvider<AuthenticationType> {
        private static final List<AuthenticationType> TYPES =
            List.of(AuthenticationSettings.AuthenticationType.NONE, AuthenticationSettings.AuthenticationType.PWD);

        @Override
        public List<AuthenticationType> choices(final DefaultNodeSettingsContext context) {
            return TYPES;
        }
    }

    void validateAuthenticationType() throws InvalidSettingsException {
        final var authType = this.m_authentication.getType();
        final var validTypes = AvailableAuthenticationTypesProvider.TYPES;
        validateAuthType(authType, validTypes);
    }

    @Layout(AdditionalSettingsSection.class)
    @ValueProvider(DBConnectorAdditionalDBSettingsStateProvider.class)
    MSAccessConnectorNodeAdditionalSettings m_additionalSettings = new MSAccessConnectorNodeAdditionalSettings();

    static final class DBConnectorAdditionalDBSettingsStateProvider
        implements StateProvider<MSAccessConnectorNodeAdditionalSettings> {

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
        public MSAccessConnectorNodeAdditionalSettings computeState(final DefaultNodeSettingsContext context) {
            final var settings = new MSAccessConnectorNodeAdditionalSettings();
            settings.setAttributes(DBConnectorNodeSettingsUtils.loadAttributes(MSAccess.DB_TYPE, this.m_dbDialect.get(),
                this.m_dbDriver.get(), this.m_useLatestDriver.get()));
            return settings;
        }

    }
}
