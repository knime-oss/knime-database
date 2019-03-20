/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.connector.server;

import static org.knime.database.node.connector.ConnectorMessages.DATABASE_HOST_IS_NOT_DEFINED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_NAME_IS_NOT_DEFINED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_PORT_IS_NOT_DEFINED;
import static org.knime.database.node.connector.ConnectorMessages.EMPTY_DRIVER_LIST;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.CredentialsProvider;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.VariablyAuthenticatedDBConnectionController;
import org.knime.database.node.connector.AbstractDBConnectorNodeModel;

/**
 * The abstract model class for the server-based database connector nodes.
 *
 * @param <S> the type of server-based database connector node {@linkplain ServerDBConnectorSettings settings}
 * @author Viktor Buria
 */
public abstract class ServerDBConnectorNodeModel<S extends ServerDBConnectorSettings>
    extends AbstractDBConnectorNodeModel<S> {

    private static final int DATABASE_PORT_MAX_VALUE = 0xFFFF;

    /**
     * Creates a {@link ServerDBConnectorNodeModel} object.
     *
     * @param settings the server-based database connector {@linkplain ServerDBConnectorSettings settings}
     */
    protected ServerDBConnectorNodeModel(final S settings) {
        super(settings);
    }

    @Override
    protected DBConnectionController createConnectionController(final NodeSettingsRO internalSettings)
        throws InvalidSettingsException {
        return new VariablyAuthenticatedDBConnectionController(internalSettings, getCredentialsProvider());
    }

    @Override
    protected DBConnectionController createConnectionController(final S sessionSettings) {
        final SettingsModelAuthentication authentication = getSettings().getAuthenticationModel();
        final CredentialsProvider credentialsProvider = getCredentialsProvider();
        return new VariablyAuthenticatedDBConnectionController(sessionSettings.getDBUrl(),
            authentication.getUserName(credentialsProvider), authentication.getPassword(credentialsProvider),
            authentication.getAuthenticationType(), authentication.getCredential(), credentialsProvider);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        //call first to initialize the input/output type mapping even if an exception occurs
        initializeTypeMappingIfNecessary();
        final int port = getSettings().getPort();
        if (getSettings().getDriver() == null) {
            getSettings().logEmptyDriverMessage();
            throw new InvalidSettingsException(EMPTY_DRIVER_LIST);
        }
        if (StringUtils.isBlank(getSettings().getHost())) {
            throw new InvalidSettingsException(DATABASE_HOST_IS_NOT_DEFINED);
        }
        if (port < 0 || port > DATABASE_PORT_MAX_VALUE) {
            throw new InvalidSettingsException(DATABASE_PORT_IS_NOT_DEFINED);
        }
        if (getSettings().isDatabaseNameMandatory() && StringUtils.isBlank(getSettings().getDatabaseName())) {
            throw new InvalidSettingsException(DATABASE_NAME_IS_NOT_DEFINED);
        }
        return super.configure(inSpecs);
    }

}
