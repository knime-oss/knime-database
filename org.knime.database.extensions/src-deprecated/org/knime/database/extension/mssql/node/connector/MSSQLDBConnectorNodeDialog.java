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
 */

package org.knime.database.extension.mssql.node.connector;

import static java.util.Arrays.asList;
import static java.util.Collections.singletonMap;
import static java.util.Collections.unmodifiableList;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.CREDENTIALS;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.KERBEROS;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.NONE;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.USER_PWD;

import java.util.List;
import java.util.Map;

import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.util.Pair;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.node.connector.ConfigurationPanel;
import org.knime.database.node.connector.DBConnectorUIHelper;
import org.knime.database.node.connector.domain.DBTypeUI;
import org.knime.database.node.connector.server.DatabaseServerLocationPanel;
import org.knime.database.node.connector.server.DynamicInputServerDBConnectorNodeDialog;

/**
 * A node dialog for the <em>Microsoft SQL Server connector node</em>.
 *
 * @deprecated This class is deprecated.
 * @author Viktor Buria
 */
@Deprecated
public class MSSQLDBConnectorNodeDialog extends DynamicInputServerDBConnectorNodeDialog<MSSQLDBConnectorSettings> {

    private static final DBTypeUI DB_TYPE = new DBTypeUI(MSSQLServer.DB_TYPE);

    private static final String HISTORY_PREFIX = "ms_sql_server_connector_node_";

    private static final Map<AuthenticationType, Pair<String, String>> AUTHENTICATION_TYPE_NAME_MAPPING =
        singletonMap(NONE,
            new Pair<>("None/native authentication",
                "No authentication is required or native authenticaton is to be used."
                    + " Please see the node description for details."));

    private static final List<AuthenticationType> AUTHENTICATION_TYPES =
        unmodifiableList(asList(NONE, USER_PWD, CREDENTIALS, KERBEROS));

    /**
     * Constructs a {@link MSSQLDBConnectorNodeDialog}.
     */
    public MSSQLDBConnectorNodeDialog() {
        this(null);
    }

    /**
     * Constructs a {@link MSSQLDBConnectorNodeDialog}.
     *
     * @param portsConfiguration {@link PortsConfiguration} with input port information
     * @since 4.5
     */
    public MSSQLDBConnectorNodeDialog(final PortsConfiguration portsConfiguration) {
        super(portsConfiguration, new MSSQLDBConnectorSettings(),
            new ConfigurationPanel<>(" Configuration ", () -> new DBTypeUI[]{DB_TYPE},
                DBConnectorUIHelper::getNonDefaultDBDialects, DBConnectorUIHelper::getDBDrivers),
            new DatabaseServerLocationPanel<>(HISTORY_PREFIX), AUTHENTICATION_TYPES, AUTHENTICATION_TYPE_NAME_MAPPING);
    }

}
