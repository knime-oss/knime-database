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

import static java.util.Collections.emptySet;

import java.util.List;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings;
import org.knime.core.webui.node.impl.WebUINodeConfiguration;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.node.connector.file.FileDBConnectorHelper.LocationType;
import org.knime.database.node.connector.file.FileDBConnectorNodeModel2;
import org.osgi.framework.FrameworkUtil;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
@SuppressWarnings("restriction")
public class MSAccessConnectorNodeModel2 extends FileDBConnectorNodeModel2<MSAccessConnectorNodeSettings> {

    MSAccessConnectorNodeModel2(final WebUINodeConfiguration configuration) {
        super(MSAccess.DB_TYPE, configuration, MSAccessConnectorNodeSettings.class);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs,
        final MSAccessConnectorNodeSettings modelSettings) throws InvalidSettingsException {
        final var result = super.configure(inSpecs, modelSettings);
        loadDriverDependencyFiles(modelSettings);
        return result;
    }

    private void loadDriverDependencyFiles(final MSAccessConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        final var driverId = getDriverId(MSAccess.DB_TYPE, modelSettings);
        MSAccessConnectorNodeModel.loadDriverDependencyFiles(driverId, () -> FrameworkUtil.getBundle(getClass()));

    }

    @Override
    protected DBConnectionController createConnectionController(final MSAccessConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        final var credentialsProvider = getCredentialsProvider();
        final var credentials = modelSettings.m_authentication.getCredentials();
        return new MSAccessDBConnectionController(
            getDBUrl(modelSettings, LocationType.PATH, MSAccess.DB_TYPE, null, modelSettings.m_dbPath, emptySet()),
            getAuthenticationType(modelSettings.m_authentication), credentials.getPassword(), null,
            credentialsProvider);
    }

    private static AuthenticationType getAuthenticationType(final AuthenticationSettings authSettings) {
        return switch (authSettings.getType()) {
            case NONE -> AuthenticationType.NONE;
            case PWD -> AuthenticationType.PWD;
            default -> throw new IllegalArgumentException(
                String.format("Unknown Authentication type %s.", authSettings.getType()));
        };
    }

    @Override
    protected void validateSessionInfoSettings(final MSAccessConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        checkAuthenticationType(modelSettings);
    }

    private static void checkAuthenticationType(final MSAccessConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        final var authType = modelSettings.m_authentication.getType();
        if (!List.of(//
            AuthenticationSettings.AuthenticationType.NONE, //
            AuthenticationSettings.AuthenticationType.PWD//
        ).contains(authType)) {
            throw new InvalidSettingsException(String.format(
                "Unknown authentication type %s. This connector only supports authentication types NONE and PWD.",
                authType));
        }
    }

}
