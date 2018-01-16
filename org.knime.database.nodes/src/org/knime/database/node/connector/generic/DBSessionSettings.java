/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   11 ����. 2017 �. (viktor): created
 */
package org.knime.database.node.connector.generic;

import java.net.URL;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.agent.driver.DefaultDriverRegistry;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.driver.DriverRegistry;

/**
 * Data Transfer Object to exchange settings between the DB Connector's dialog and the model entities
 *
 * @author Viktor Buria, KNIME
 */
public class DBSessionSettings {

    private static final DriverRegistry DRIVER_REGISTRY = DefaultDriverRegistry.getInstance();

    private static final String CONFIG_SESSION_INFO = "session_info";

    private static final String CONFIG_JDBC_PARAMETERS = "jdbc_parameters";

    private static final String CONFIG_ADVANCED_PARAMETERS = "advanced_parameters";

    private static final String KEY_DB_TYPE = "db_type";

    private static final String KEY_DB_DIALECT = "db_dialect";

    private static final String KEY_DRIVER_NAME = "driver_name";

    private static final String KEY_DB_URL = "db_url";

    private String m_dbTypeName;

    private String m_dbDialectName;

    private String m_dbDriverName;

    private String m_dbUrl;

    private final Map<String, String> m_jdbcProperties = new HashMap<>();

    private final Map<String, String> m_advancedProperties = new HashMap<>();

    /**
     * Default Constructor
     */
    public DBSessionSettings() {
    }

    /**
     * Get database type
     *
     * @return the {@link DBType}'s name
     */
    public String getDBTypeName() {
        return m_dbTypeName;
    }

    /**
     * Set database type
     *
     * @param dbTypeName {@link DBType} name
     */
    public void setDBTypeName(final String dbTypeName) {
        this.m_dbTypeName = dbTypeName;
    }

    /**
     * Get database dialect
     *
     * @return the database dialect name
     */
    public String getDBDialectName() {
        return m_dbDialectName;
    }

    /**
     * Set database dialect
     *
     * @param dbDialectName the name of database dialect
     */
    public void setDBDialectName(final String dbDialectName) {
        m_dbDialectName = dbDialectName;
    }

    /**
     * Get database driver
     *
     * @return DB driver name
     */
    public String getDriverName() {
        return m_dbDriverName;
    }

    /**
     * Set database driver
     *
     * @param driverName DB driver name
     */
    public void setDriverName(final String driverName) {
        this.m_dbDriverName = driverName;
    }

    /**
     * Get database URL
     *
     * @return database {@link URL} as a String
     */
    public String getDBUrl() {
        return m_dbUrl;
    }

    /**
     * Set database URL
     *
     * @param dbUrl database {@link URL} as a String
     */
    public void setDBUrl(final String dbUrl) {
        this.m_dbUrl = dbUrl;
    }

    /**
     * Get JDBC driver properties
     *
     * @return JDBC driver properties as Map
     */
    public Map<String, String> getJdbcProperties() {
        return Collections.unmodifiableMap(m_jdbcProperties);
    }

    /**
     * Set JDBC driver properties
     *
     * @param jdbcProperties JDBC driver properties as Map
     */
    public void setJdbcProperties(final Map<String, String> jdbcProperties) {
        m_jdbcProperties.clear();
        m_jdbcProperties.putAll(jdbcProperties);
    }

    /**
     * Get advanced properties
     *
     * @return advanced properties as Map
     */
    public Map<String, String> getAdvancedProperties() {
        return Collections.unmodifiableMap(m_advancedProperties);
    }

    /**
     * Set advanced properties
     *
     * @param advancedProperties advanced properties as Map
     */
    public void setAdvancedProperties(final Map<String, String> advancedProperties) {
        m_advancedProperties.clear();
        m_advancedProperties.putAll(advancedProperties);
    }

    //************************* Save, Validate & Load Settings *************************

    /**
     * Save settings to workspace
     *
     * @param settings
     */
    public void saveSettingsTo(final ConfigWO settings) {
        final ConfigWO sessionInfoConfig = settings.addConfig(CONFIG_SESSION_INFO);
        sessionInfoConfig.addString(KEY_DB_TYPE, m_dbTypeName);
        sessionInfoConfig.addString(KEY_DB_DIALECT, m_dbDialectName);
        sessionInfoConfig.addString(KEY_DRIVER_NAME, m_dbDriverName);
        sessionInfoConfig.addString(KEY_DB_URL, m_dbUrl);

        final ConfigWO jdbcConfig = sessionInfoConfig.addConfig(CONFIG_JDBC_PARAMETERS);
        saveParameters(m_jdbcProperties, jdbcConfig);

        final ConfigWO advanvedConfig = sessionInfoConfig.addConfig(CONFIG_ADVANCED_PARAMETERS);
        saveParameters(m_advancedProperties, advanvedConfig);
    }

    private void saveParameters(final Map<String, String> parameters, final ConfigWO config) {
        parameters.entrySet().forEach(entry -> {
            config.addString(entry.getKey(), entry.getValue());
        });
    }

    /**
     * Validate settings before loading to model
     *
     * @param nodeSettings NodeSettings
     * @throws InvalidSettingsException
     */
    public void validateSettings(final NodeSettingsRO nodeSettings) throws InvalidSettingsException {
        final Config sessionInfoConfig = nodeSettings.getConfig(CONFIG_SESSION_INFO);
        final DBSessionSettings sessionSettings = new DBSessionSettings();
        sessionSettings.setDBTypeName(sessionInfoConfig.getString(KEY_DB_TYPE));

        //TODO: [AP-8655]: Remove the "default" during the task integration phase
        sessionSettings.setDBDialectName(sessionInfoConfig.getString(KEY_DB_DIALECT, "default"));

        sessionSettings.setDriverName(sessionInfoConfig.getString(KEY_DRIVER_NAME));
        sessionSettings.setDBUrl(sessionInfoConfig.getString(KEY_DB_URL));

        final ConfigRO jdbcConfig = sessionInfoConfig.getConfig(CONFIG_JDBC_PARAMETERS);
        final Map<String, String> jdbcProperties = new HashMap<>();
        loadParameters(jdbcProperties, jdbcConfig);
        sessionSettings.setAdvancedProperties(jdbcProperties);

        final ConfigRO advanvedConfig = sessionInfoConfig.getConfig(CONFIG_ADVANCED_PARAMETERS);
        final Map<String, String> advancedProperties = new HashMap<>();
        loadParameters(advancedProperties, advanvedConfig);
        sessionSettings.setAdvancedProperties(advancedProperties);

        validateSessionSettings(sessionSettings);
    }

    /**
     * Validate database session settings
     *
     * @param sessionSettings database session settings
     * @throws InvalidSettingsException
     */
    public void validateSessionSettings(final DBSessionSettings sessionSettings) throws InvalidSettingsException {
        Objects.requireNonNull(sessionSettings, "DBSessionSettings must not be null");

        final String dbTypeName = sessionSettings.getDBTypeName();
        if (StringUtils.isBlank(dbTypeName) || Objects.isNull(DRIVER_REGISTRY.getRegisteredDBTypeBy(dbTypeName))) {
            throw new InvalidSettingsException("Please enter a valid DB type");
        }

        final String dbDialectName = sessionSettings.getDBDialectName();
        if (StringUtils.isBlank(dbDialectName)) {
            //TODO: AP-8655: Add proper validation
            throw new InvalidSettingsException("Please enter a valid DB dialect");
        }

        final String driverName = sessionSettings.getDriverName();
        if (StringUtils.isBlank(driverName) || Objects.isNull(DRIVER_REGISTRY.getDriver(driverName))) {
            throw new InvalidSettingsException("Please enter a valid driver name");
        }

        final String dbUrl = sessionSettings.getDBUrl();
        if (StringUtils.isBlank(dbUrl) || !isValidateUrl(dbUrl)) {
            throw new InvalidSettingsException("Please enter a valid URL");
        }

        if (sessionSettings.getAdvancedProperties().isEmpty()) {
            throw new InvalidSettingsException("Please enter valid advanced properties");
        }
    }

    private boolean isValidateUrl(final String dbUrl) {
        return StringUtils.isNotBlank(dbUrl);
    }

    /**
     * Load settings from workspace
     *
     * @param settings NodeSettings
     * @throws InvalidSettingsException
     */
    public void loadSettingsFrom(final ConfigRO settings) throws InvalidSettingsException {
        final Config sessionInfoConfig = settings.getConfig(CONFIG_SESSION_INFO);
        m_dbTypeName = sessionInfoConfig.getString(KEY_DB_TYPE);

        //TODO: AP-8655: Remove the "default" value
        m_dbDialectName = sessionInfoConfig.getString(KEY_DB_DIALECT, "default");

        m_dbDriverName = sessionInfoConfig.getString(KEY_DRIVER_NAME);
        m_dbUrl = sessionInfoConfig.getString(KEY_DB_URL);

        final ConfigRO jdbcConfig = sessionInfoConfig.getConfig(CONFIG_JDBC_PARAMETERS);
        loadParameters(m_jdbcProperties, jdbcConfig);

        final ConfigRO advanvedConfig = sessionInfoConfig.getConfig(CONFIG_ADVANCED_PARAMETERS);
        loadParameters(m_advancedProperties, advanvedConfig);
    }

    private void loadParameters(final Map<String, String> parameters, final ConfigRO config)
        throws InvalidSettingsException {
        parameters.clear();
        for (String key : config.keySet()) {
            parameters.put(key, config.getString(key));
        }
    }

}
