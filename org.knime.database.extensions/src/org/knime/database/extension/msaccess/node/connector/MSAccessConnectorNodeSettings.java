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

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.FileReaderWidget;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.FileSystemOption;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.WithFileSystem;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings.AuthenticationType;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.msaccess.node.connector.MSAccessConnectorNodeSettings.ConnectorModification;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDialectChoicesProvider;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDriverChoicesProvider;
import org.knime.database.node.connector.SpecificDBConnectorNodeSettings;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.widget.choices.EnumChoicesProvider;
import org.knime.node.parameters.widget.credentials.Credentials;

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

        @Override
        protected String getJDBCDescription() {
            return """
                    This tab allows you to define JDBC driver connection parameter. The value of a parameter can be a \
                    constant, credential user, credential password or KNIME URL.
                    For more information about the supported driver properties see the <a href="http://ucanaccess.\
                    sourceforge.net/site.html">UCanAccess JDBC driver documentation</a>.
                    """;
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
    @FileReaderWidget(fileExtensions = {"accdb", "mdb"})
    @WithFileSystem(FileSystemOption.LOCAL)
    String m_dbPath = "";

    @Layout(AuthenticationSection.class)
    @Modification(ChangeAvailableAuthenticationModification.class)
    AuthenticationSettings m_authentication = new AuthenticationSettings(AuthenticationType.NONE, new Credentials());

    static final class ChangeAvailableAuthenticationModification extends DBAuthenticationTypeModification {
        @Override
        protected Class<? extends EnumChoicesProvider<AuthenticationType>> getAuthenticationTypeChoicesProvider() {
            return AvailableAuthenticationTypesProvider.class;
        }
    }

    static final class AvailableAuthenticationTypesProvider implements EnumChoicesProvider<AuthenticationType> {
        private static final List<AuthenticationType> TYPES =
            List.of(AuthenticationSettings.AuthenticationType.NONE, AuthenticationSettings.AuthenticationType.PWD);

        @Override
        public List<AuthenticationType> choices(final NodeParametersInput context) {
            return TYPES;
        }
    }

    void validateAuthenticationType() throws InvalidSettingsException {
        final var authType = this.m_authentication.getType();
        final var validTypes = AvailableAuthenticationTypesProvider.TYPES;
        validateAuthType(authType, validTypes);
    }
}
