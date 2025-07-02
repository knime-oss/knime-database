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
 *   May 29, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.extension.msaccess.node.connector;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings;
import org.knime.database.node.connector.SpecificDBConnectorNodeMigrationRule;
import org.knime.node.parameters.widget.credentials.Credentials;
import org.knime.workflow.migration.MigrationException;
import org.knime.workflow.migration.MigrationNodeMatchResult;
import org.knime.workflow.migration.NodeMigrationAction;
import org.knime.workflow.migration.model.MigrationNode;
import org.knime.workflow.migration.util.NodeSettingsMigrationVariablesUtilities;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
public class MSAccessConnectorNodeMigrationRule
    extends SpecificDBConnectorNodeMigrationRule<MSAccessConnectorNodeSettings, MSAccessConnectorSettings> {

    private static final String CONNECTION_KEY = "msaccess-connection";

    private static final String CONNECTION_PATH_OLD_KEY = "path";

    private static final String CONNECTION_PATH_NEW_KEY = "dbPath";

    @Override
    protected MSAccessConnectorNodeSettings createNewSettings() {
        return new MSAccessConnectorNodeSettings();
    }

    @Override
    protected MSAccessConnectorSettings createOldSettings() {
        return new MSAccessConnectorSettings(null);
    }

    @Override
    protected void migrateConnectionInfo(final MSAccessConnectorNodeSettings newSettings,
        final MSAccessConnectorSettings settings) throws InvalidSettingsException {
        super.migrateConnectionInfo(newSettings, settings);
        if (StringUtils.isNotBlank(settings.getPath())) {
            newSettings.m_dbPath = settings.getPath();
        }
    }

    @Override
    protected void migrateAuthentication(final MSAccessConnectorNodeSettings newSettings,
        final MSAccessConnectorSettings settings, final NodeSettingsWO variablesTree)
        throws InvalidSettingsException, MigrationException {
        final var authSettings = settings.getAuthenticationModel();
        if (authSettings.getAuthenticationType() == AuthenticationType.CREDENTIALS) {
            newSettings.m_authentication =
                new AuthenticationSettings(AuthenticationSettings.AuthenticationType.PWD, new Credentials());
            NodeSettingsMigrationVariablesUtilities.addFlowVariable(variablesTree.addConfig("authentication"),
                "credentials", authSettings.getCredential());
        } else {
            final var credentials = new Credentials(authSettings.getUsername(), authSettings.getPassword());
            final var authType = switch (authSettings.getAuthenticationType()) {
                case PWD -> AuthenticationSettings.AuthenticationType.PWD;
                case NONE -> AuthenticationSettings.AuthenticationType.NONE;
                default -> throw new MigrationException(
                    String.format("Cannot migrate settings since authentication type %s is no longer supported",
                        authSettings.getAuthenticationType()));
            };
            newSettings.m_authentication = new AuthenticationSettings(authType, credentials);
        }
    }

    @Override
    protected void migrateFlowVariables(final NodeSettingsRO origVariableSettings, final NodeSettingsWO variablesTree,
        final NodeSettingsRO tree) throws InvalidSettingsException {
        super.migrateFlowVariables(origVariableSettings, variablesTree, tree);
        if (tree.containsKey(CONNECTION_KEY)) {
            final var connection = tree.getNodeSettings(CONNECTION_KEY);
            if (connection.containsKey(CONNECTION_PATH_OLD_KEY)) {
                NodeSettingsMigrationVariablesUtilities.copyFlowVariable(variablesTree, CONNECTION_PATH_NEW_KEY,
                    connection.getConfig(CONNECTION_PATH_OLD_KEY));
            }
        }
    }

    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return MSAccessConnectorNodeFactory2.class;
    }

    @Override
    protected MigrationNodeMatchResult match(final MigrationNode migrationNode) {
        return MigrationNodeMatchResult.of(migrationNode,
            "org.knime.database.extension.msaccess.node.connector.MSAccessConnectorNodeFactory"
                .equals(migrationNode.getOriginalNodeFactoryClassName()) ? NodeMigrationAction.REPLACE : null);
    }

}
