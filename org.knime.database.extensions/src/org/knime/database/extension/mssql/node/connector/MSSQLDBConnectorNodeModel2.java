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
 *   May 20, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.extension.mssql.node.connector;

import java.util.List;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObject;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings;
import org.knime.credentials.base.CredentialPortObject;
import org.knime.credentials.base.CredentialPortObjectSpec;
import org.knime.credentials.base.NoSuchCredentialException;
import org.knime.credentials.base.oauth.api.AccessTokenAccessor;
import org.knime.credentials.base.oauth.api.JWTCredential;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.node.connector.server.UnauthenticatedServerDBConnectorNodeModel2;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
@SuppressWarnings("restriction")
final class MSSQLDBConnectorNodeModel2
    extends UnauthenticatedServerDBConnectorNodeModel2<MSSQLDBConnectorNodeSettings> {

    MSSQLDBConnectorNodeModel2(final PortsConfiguration configuration) {
        super(MSSQLServer.DB_TYPE, configuration, MSSQLDBConnectorNodeSettings.class);
    }

    @Override
    protected DBConnectionController createConnectionController(final MSSQLDBConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        final var credentials = modelSettings.m_authentication.getCredentials();
        return new UserDBConnectionController(getDBUrl(modelSettings),
            getAuthenticationType(modelSettings.m_authentication), credentials.getUsername(), credentials.getPassword(),
            null, null, modelSettings.m_host);
    }

    private static AuthenticationType getAuthenticationType(final AuthenticationSettings authSettings) {
        return switch (authSettings.getType()) {
            case NONE -> AuthenticationType.NONE;
            case KERBEROS -> AuthenticationType.KERBEROS;
            case USER_PWD -> AuthenticationType.USER_PWD;
            default -> throw new IllegalArgumentException("Unknown Authentication type");
        };
    }

    private DBConnectionController createConnectionControllerWithInput(final CredentialPortObjectSpec credentialSpec,
        final MSSQLDBConnectorNodeSettings modelSettings) throws InvalidSettingsException {

        final JWTCredential credential;
        try {
            credential = credentialSpec.resolveCredential(JWTCredential.class);
        } catch (NoSuchCredentialException ex) {
            throw new InvalidSettingsException(ex.getMessage());
        }

        return new MSAuthDBConnectionController((AccessTokenAccessor)credential, getDBUrl(modelSettings));
    }

    @Override
    protected DBConnectionController createConnectionController(final List<PortObject> inObjects,
        final MSSQLDBConnectorNodeSettings sessionSettings, final ExecutionMonitor monitor)
        throws InvalidSettingsException {
        if (!inObjects.isEmpty() && inObjects.get(0) instanceof CredentialPortObject cred) {
            return createConnectionControllerWithInput(cred.getSpec(), sessionSettings);
        }
        return createConnectionController(sessionSettings);
    }

    @Override
    protected void validateSessionInfoSettings(final MSSQLDBConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        modelSettings.validateAuthenticationSettings();
    }
}
