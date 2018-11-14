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
 *   May 11, 2018 (viktor): created
 */
package org.knime.database.node.connector.server;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.database.VariableContext;
import org.knime.database.node.connector.DBSessionSettings;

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

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ServerDBConnectorSettings.class);

    private static final String KEY_DB_HOST = "host";

    private static final String KEY_DB_PORT = "port";

    private static final String KEY_DB_NAME = "database_name";

    private static final String DEFAULT_HOST = "localhost";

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

    /**
     * Creates JDBC URL for a database session {@linkplain DBSessionSettings settings}.
     *
     * @return the {@link String } representation of generated JDBC URL. That URL will be used to established connection
     *         to a database.
     */
    protected abstract String createJdbcUrl();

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
        LOGGER.warn("To register the driver go to File->Preferences. In the preferences go to KNIME->Database (Labs) "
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
        m_host = DEFAULT_HOST;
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

    /**
     * Gets if database name is mandatory or not.
     *
     * @return {@code true} if database name is mandatory
     */
    public abstract boolean isDatabaseNameMandatory();

    //************************* Save, Validate & Load Settings *************************

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        computeDatabaseUrl();

        m_authentication.saveSettingsTo(settings);

        final ConfigWO config = settings.addConfig(m_configName);
        saveSettingsToConfig(config);

        super.saveSettingsTo(settings);
    }

    private void computeDatabaseUrl() {
        setDBUrl(createJdbcUrl());
    }

    /**
     * Saves the server-based connector settings to the {@linkplain ConfigWO configuration}.
     * <p>
     * The method must be extended when additional parameters should be stored by a subclass.
     * </p>
     *
     * @param config the configuration object to save node settings.
     */
    protected void saveSettingsToConfig(final ConfigWO config) {
        config.addInt(KEY_DB_PORT, m_port);
        config.addString(KEY_DB_HOST, m_host);
        config.addString(KEY_DB_NAME, m_databaseName);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings, final VariableContext variableContext,
        final boolean includingExternalResources) throws InvalidSettingsException {
        super.validateSettings(settings, variableContext, includingExternalResources);

        m_authentication.validateSettings(settings);

        final ConfigRO config = settings.getConfig(m_configName);
        config.getString(KEY_DB_HOST);
        config.getInt(KEY_DB_PORT);
        config.getString(KEY_DB_NAME);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadValidatedSettingsFrom(settings);

        m_authentication.loadSettingsFrom(settings);

        final ConfigRO config = settings.getConfig(m_configName);
        m_host = config.getString(KEY_DB_HOST);
        m_port = config.getInt(KEY_DB_PORT);
        m_databaseName = config.getString(KEY_DB_NAME);

        computeDatabaseUrl();
    }

}
