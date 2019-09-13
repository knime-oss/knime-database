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
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.database.VariableContext;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.connector.DBSessionSettings;
import org.knime.database.util.BlankTokenValueException;
import org.knime.database.util.NestedTokenException;
import org.knime.database.util.NoSuchTokenException;
import org.knime.database.util.StringTokenException;

/**
 * A settings for the <em>server-based database connector node</em>.
 *
 * @author Viktor Buria
 */
public abstract class ServerDBConnectorSettings extends DBSessionSettings {
    /**
     * A configuration name for the Authentication component settings.
     */
    private static final String CONFIG_AUTHENTICATION = "authentication";

    private static final int DATABASE_PORT_MAX_VALUE = 0xFFFF;

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ServerDBConnectorSettings.class);

    private static final String KEY_DB_HOST = "host";

    private static final String KEY_DB_PORT = "port";

    private static final String KEY_DB_NAME = "database_name";

    private final SettingsModelAuthentication m_authentication =
        new SettingsModelAuthentication(CONFIG_AUTHENTICATION, AuthenticationType.NONE);

    private final String m_configName;

    private String m_host;

    private int m_port;

    private String m_databaseName;

    /**
     * Gets the logger.
     *
     * @return the {@link NodeLogger}
     */
    protected static NodeLogger getLogger() {
        return LOGGER;
    }

    @Override
    public String getDBUrl() throws InvalidSettingsException {
        final Optional<DBDriverWrapper> driver = DBDriverRegistry.getInstance().getDriver(getDriver());
        if (!driver.isPresent()) {
            return null;
        }
        final Map<String, String> variableValues = new HashMap<>();
        variableValues.put(VARIABLE_NAME_DATABASE, stripToEmpty(getDatabaseName()));
        variableValues.put(VARIABLE_NAME_HOST, stripToEmpty(getHost()));
        variableValues.put(VARIABLE_NAME_PORT, String.valueOf(getPort()));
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
     * Gets the database type name.
     *
     * @return the database type name
     */
    protected abstract String getDatabaseTypeId();

    /**
     * Logs warning into the log file.
     */
    protected void logEmptyDriverMessage() {
        LOGGER.warn("To register the driver go to File->Preferences. In the preferences go to KNIME->Databases "
            + "and register a new driver for the database type " + getDatabaseTypeId()
            + " by clicking on the Add button.");
    }

    /**
     * Constructs a {@link ServerDBConnectorSettings} object.
     *
     * @param configName the name of configuration to save and loaded node settings for a current node.
     */
    protected ServerDBConnectorSettings(final String configName) {
        m_configName = configName;
    }

    /**
     * Gets the settings configuration name.
     *
     * @return the name of configuration to save and loaded node settings
     */
    public String getConfigName() {
        return m_configName;
    }

    /**
     * Gets the {@linkplain SettingsModelAuthentication authentication model} for the node.
     *
     * @return the {@linkplain SettingsModelAuthentication authentication model}
     */
    public SettingsModelAuthentication getAuthenticationModel() {
        return m_authentication;
    }

    /**
     * Gets the database host.
     *
     * @return the host of database.
     */
    public String getHost() {
        return m_host;
    }

    /**
     * Sets the database host.
     *
     * @param host the database host to set
     */
    public void setHost(final String host) {
        m_host = host;
    }

    /**
     * Gets the database port.
     *
     * @return the database port
     */
    public int getPort() {
        return m_port;
    }

    /**
     * Sets the database port.
     *
     * @param port the database port to set
     */
    public void setPort(final int port) {
        m_port = port;
    }

    /**
     * Gets the database name.
     *
     * @return the name of database
     */
    public String getDatabaseName() {
        return m_databaseName;
    }

    /**
     * Sets the database name.
     *
     * @param databaseName the database name to set
     */
    public void setDatabaseName(final String databaseName) {
        m_databaseName = databaseName;
    }

    //************************* Save, Validate & Load Settings *************************

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        super.saveSettingsTo(settings);
        saveSettingsToConfig(settings.addConfig(m_configName));
        m_authentication.saveSettingsTo(settings);
    }

    @Override
    public void validate(final VariableContext variableContext) throws InvalidSettingsException {
        super.validate(variableContext);
        final int port = getPort();
        if (port < 0 || port > DATABASE_PORT_MAX_VALUE) {
            throw new InvalidSettingsException(DATABASE_PORT_IS_NOT_DEFINED);
        }
        final NodeSettings authenticationSettings = new NodeSettings("temporary");
        m_authentication.saveSettingsTo(authenticationSettings);
        m_authentication.validateSettings(authenticationSettings);
        if (isBlank(getDBUrl())) {
            throw new InvalidSettingsException(DATABASE_DRIVER_URL_IS_BLANK);
        }
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.validateSettings(settings);
        m_authentication.validateSettings(settings);
        // The URL is not validated because the template may change independently from the node's lifecycle.
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadSettingsFrom(settings);
        loadSettingsFromConfig(settings.getConfig(m_configName));
        m_authentication.loadSettingsFrom(settings);
    }

    /**
     * Loads the server-based connector settings from the {@linkplain ConfigWO configuration}.
     * <p>
     * This method is recommended to be extended when additional parameters should be loaded by a subclass.
     * </p>
     *
     * @param config the configuration object to load node settings from.
     * @throws InvalidSettingsException if any of the settings is not valid.
     */
    protected void loadSettingsFromConfig(final ConfigRO config) throws InvalidSettingsException {
        m_host = config.getString(KEY_DB_HOST);
        m_port = config.getInt(KEY_DB_PORT);
        m_databaseName = config.getString(KEY_DB_NAME);
    }

    /**
     * Saves the server-based connector settings to the {@linkplain ConfigWO configuration}.
     * <p>
     * The method must be extended when additional parameters should be stored by a subclass.
     * </p>
     *
     * @param config the configuration object to save node settings to.
     */
    protected void saveSettingsToConfig(final ConfigWO config) {
        config.addString(KEY_DB_HOST, m_host);
        config.addInt(KEY_DB_PORT, m_port);
        config.addString(KEY_DB_NAME, m_databaseName);
    }
}
