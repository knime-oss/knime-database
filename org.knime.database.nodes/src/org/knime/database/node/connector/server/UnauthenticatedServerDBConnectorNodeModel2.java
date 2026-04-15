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
 *   Jun 17, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.server;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.stripToEmpty;
import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_DATABASE;
import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_HOST;
import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_PORT;
import static org.knime.database.driver.URLTemplates.resolveDriverUrl;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_URL_IS_BLANK;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_URL_TEMPLATE_IS_INVALID;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_HOST_IS_NOT_DEFINED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_NAME_IS_NOT_DEFINED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_PORT_IS_NOT_DEFINED;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.connector.SpecificDBConnectorNodeModel;
import org.knime.database.util.BlankTokenValueException;
import org.knime.database.util.NestedTokenException;
import org.knime.database.util.NoSuchTokenException;
import org.knime.database.util.StringTokenException;

/**
 * Base DB Connector node model for server-based connectors.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @param <S>
 * @since 5.6
 */
@SuppressWarnings("restriction")
public abstract class UnauthenticatedServerDBConnectorNodeModel2<S extends UnauthenticatedServerDBConnectorNodeSettings>
    extends SpecificDBConnectorNodeModel<S> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(UnauthenticatedServerDBConnectorNodeModel2.class);

    /**
     * @param dbType
     * @param configuration
     * @param modelSettingsClass
     */
    protected UnauthenticatedServerDBConnectorNodeModel2(final DBType dbType,
        final WebUINodeConfiguration configuration, final Class<S> modelSettingsClass) {
        super(dbType, configuration, modelSettingsClass);
    }

    /**
     * @param dbType
     * @param configuration
     * @param modelSettingsClass
     */
    protected UnauthenticatedServerDBConnectorNodeModel2(final DBType dbType, final PortsConfiguration configuration,
        final Class<S> modelSettingsClass) {
        super(dbType, configuration, modelSettingsClass);
    }

    /**
     * @param modelSettings settings of the node
     * @return the generated URL
     * @throws InvalidSettingsException
     */
    protected String getDBUrl(final S modelSettings) throws InvalidSettingsException {
        final Optional<DBDriverWrapper> driver =
            DBDriverRegistry.getInstance().getDriver(getDriverId(m_dbType, modelSettings));
        if (driver.isEmpty()) {
            return null;
        }
        final Map<String, String> variableValues = new HashMap<>();
        variableValues.put(VARIABLE_NAME_DATABASE, stripToEmpty(modelSettings.m_databaseName));
        variableValues.put(VARIABLE_NAME_HOST, stripToEmpty(modelSettings.m_host));
        variableValues.put(VARIABLE_NAME_PORT, String.valueOf(modelSettings.m_port));
        try {
            return resolveDriverUrl(driver.get().getURLTemplate(), variableValues, variableValues);
        } catch (final BlankTokenValueException exception) {
            final String token = exception.getToken();
            String message = exception.getMessage();
            if (token != null) {
                switch (token) {
                    case VARIABLE_NAME_DATABASE:
                        message = DATABASE_NAME_IS_NOT_DEFINED;
                        break;
                    case VARIABLE_NAME_HOST:
                        message = DATABASE_HOST_IS_NOT_DEFINED;
                        break;
                    case VARIABLE_NAME_PORT:
                        message = DATABASE_PORT_IS_NOT_DEFINED;
                        break;
                    default:
                        LOGGER.codingWithFormat(
                            "There is no alternative error message for the blank mandatory token: \"%s\"", token);
                }
            }
            throw new InvalidSettingsException(message, exception);
        } catch (final NestedTokenException exception) {
            final String token = exception.getToken();
            throw new InvalidSettingsException(
                "The token " + (token == null ? null : '"' + token + '"') + " has illegally nested content.",
                exception);
        } catch (final NoSuchTokenException exception) {
            final String token = exception.getToken();
            throw new InvalidSettingsException((token == null ? null : '"' + token + '"')
                + " is not a valid driver URL template token. Please refer to the node documentation for the available"
                + " URL template tokens depending on the chosen settings.", exception);
        } catch (final StringTokenException exception) {
            throw new InvalidSettingsException(DATABASE_DRIVER_URL_TEMPLATE_IS_INVALID, exception);
        }
    }

    /**
     * @since 5.8
     */
    @Override
    protected void validateSettings(final S settings) throws InvalidSettingsException {
        super.validateSettings(settings);
        final int port = settings.m_port;
        if (port < 0 || port > UnauthenticatedServerDBConnectorSettings.DATABASE_PORT_MAX_VALUE) {
            throw new InvalidSettingsException(DATABASE_PORT_IS_NOT_DEFINED);
        }
        if (isBlank(getDBUrl(settings))) {
            throw new InvalidSettingsException(DATABASE_DRIVER_URL_IS_BLANK);
        }
    }
}
