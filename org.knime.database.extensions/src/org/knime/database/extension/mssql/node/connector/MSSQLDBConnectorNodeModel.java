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

package org.knime.database.extension.mssql.node.connector;

import static org.knime.ext.microsoft.authentication.port.MicrosoftCredential.Type.OAUTH2_ACCESS_TOKEN;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.port.AbstractSimplePortObject;
import org.knime.core.node.port.AbstractSimplePortObjectSpec;
import org.knime.credentials.base.CredentialPortObject;
import org.knime.credentials.base.CredentialPortObjectSpec;
import org.knime.credentials.base.oauth.api.JWTCredential;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.extension.mssql.MSSQLServerDriverLocator;
import org.knime.database.node.connector.server.DynamicInputServerDBConnectorNodeModel;
import org.knime.ext.microsoft.authentication.port.MicrosoftCredentialPortObject;
import org.knime.ext.microsoft.authentication.port.MicrosoftCredentialPortObjectSpec;

/**
 * A node model for the <em>Microsoft SQL Server connector node</em>.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class MSSQLDBConnectorNodeModel extends DynamicInputServerDBConnectorNodeModel<AbstractSimplePortObjectSpec,
    AbstractSimplePortObject, MSSQLDBConnectorSettings> {

    /**
     * Constructs a {@link MSSQLDBConnectorNodeModel} object.
     * @see #MSSQLDBConnectorNodeModel(PortsConfiguration)
     */
    @Deprecated
    public MSSQLDBConnectorNodeModel() {
        super(null, new MSSQLDBConnectorSettings());
    }

    /**
     * Constructs a {@link MSSQLDBConnectorNodeModel} object.
     * @param creationConfig {@link PortsConfiguration} with input port information
     * @since 4.5
     */
    public MSSQLDBConnectorNodeModel(final PortsConfiguration creationConfig) {
        super(creationConfig, new MSSQLDBConnectorSettings());
    }

    /**
     * {@inheritDoc}
     * @since 5.2
     */
    @Override
    protected void checkInputConnection(final AbstractSimplePortObjectSpec in) throws InvalidSettingsException {
        super.checkInputConnection(in);
        if (in instanceof CredentialPortObjectSpec) {
            final var spec = (CredentialPortObjectSpec)in;
            final var credType = spec.getCredentialType()
                    .orElseThrow(() -> new InvalidSettingsException("No input connection available"));
            if (credType != JWTCredential.TYPE) {
                throw new InvalidSettingsException("Supports only JWT credential");
            }
        } else if (in instanceof MicrosoftCredentialPortObjectSpec) {
            final var spec = (MicrosoftCredentialPortObjectSpec)in;
            if (spec.getMicrosoftCredential() != null
                    && OAUTH2_ACCESS_TOKEN != spec.getMicrosoftCredential().getType()) {
                throw new InvalidSettingsException("Supports only OAuth2 access tokens");
            }
        } else {
            throw new IllegalArgumentException("Invalid input port object spec " + in);
        }
        final MSSQLDBConnectorSettings settings = getSettings();
        if (MSSQLServerDriverLocator.DRIVER_ID.equals(settings.getDriver())) {
            throw new InvalidSettingsException(
                "Official Microsoft JDBC driver required to use Microsoft Authentication input port");
        }
    }

    /**
     * Deprecated method.
     * @param in input port spec
     * @throws InvalidSettingsException if one of the requirements isn't met
     * @deprecated use {@link #checkInputConnection(AbstractSimplePortObjectSpec)} instead
     * @since 4.5
     */
    @Deprecated
    protected void checkInputConnection(final MicrosoftCredentialPortObjectSpec in) throws InvalidSettingsException {
        super.checkInputConnection(in);
        if (in.getMicrosoftCredential() != null && !OAUTH2_ACCESS_TOKEN.equals(in.getMicrosoftCredential().getType())) {
            throw new InvalidSettingsException("Supports only OAuth2 access tokens");
        }
        final MSSQLDBConnectorSettings settings = getSettings();
        if (MSSQLServerDriverLocator.DRIVER_ID.equals(settings.getDriver())) {
            throw new InvalidSettingsException(
                "Official Microsoft JDBC driver required to use Microsoft Authentication input port");
        }
    }

    @Override
    protected DBConnectionController createConnectionControllerWithInput(final NodeSettingsRO internalSettings)
            throws InvalidSettingsException {
        return new MSAuthDBConnectionController(internalSettings);
    }

    /**
     * Creates a {@linkplain DBConnectionController} from the given arguments.
     *
     * @param in the {@link AbstractSimplePortObject} input connection.
     * @param sessionSettings the {@link MSSQLDBConnectorSettings}.
     * @return a {@link DBConnectionController} object.
     * @param exec the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @throws InvalidSettingsException if the settings are not valid.
     * @since 5.2
     */
    @Override
    protected DBConnectionController createConnectionController(final AbstractSimplePortObject in,
        final MSSQLDBConnectorSettings sessionSettings, final ExecutionMonitor exec) throws InvalidSettingsException {
        if (in instanceof CredentialPortObject) {
            final var portObject = (CredentialPortObject)in;
            final var credentialOpt = portObject.getCredential(JWTCredential.class);
            if (credentialOpt.isEmpty()) {
                throw new InvalidSettingsException("JWT credential is empty. Please re-execute the node.");
            }
            return new MSAuthDBConnectionController(credentialOpt.get(), sessionSettings.getDBUrl());
        } else if (in instanceof MicrosoftCredentialPortObject) {
            final var portObject = (MicrosoftCredentialPortObject)in;
            return new MSAuthDBConnectionController(portObject.getMicrosoftCredentials(), sessionSettings.getDBUrl());
        } else {
            throw new IllegalArgumentException("Invalid input port object " + in);
        }
    }

    /**
     * Creates a {@linkplain DBConnectionController} from the given arguments.
     *
     * @param input the {@link MicrosoftCredentialPortObject} input connection.
     * @param sessionSettings the {@link MSSQLDBConnectorSettings}.
     * @return a {@link DBConnectionController} object.
     * @param exec the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @throws InvalidSettingsException if the settings are not valid.
     * @deprecated use {@link #createConnectionController(AbstractSimplePortObject,
     * MSSQLDBConnectorSettings,ExecutionMonitor)} instead
     * @since 4.5
     */
    @Deprecated
    protected DBConnectionController createConnectionController(final MicrosoftCredentialPortObject input,
        final MSSQLDBConnectorSettings sessionSettings, final ExecutionMonitor exec) throws InvalidSettingsException {
        return new MSAuthDBConnectionController(input.getMicrosoftCredentials(), sessionSettings.getDBUrl());
    }
}
