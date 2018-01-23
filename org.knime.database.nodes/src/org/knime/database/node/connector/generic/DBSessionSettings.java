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

import java.io.Serializable;
import java.net.URL;
import java.util.Collection;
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
import org.knime.database.DBType;
import org.knime.database.agent.impl.DBAgentRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.impl.DefaultDBDriverRegistry;
import org.knime.database.node.attribute.Attributes;

/**
 * Data Transfer Object to exchange settings between the DB Connector's dialog and the model entities
 *
 * @author Viktor Buria, KNIME
 */
public class DBSessionSettings {

    private static final String CONFIG_SESSION_INFO = "session_info";

    private static final String CONFIG_JDBC_PARAMETERS = "jdbc_parameters";

    private static final String CONFIG_ADVANCED_PARAMETERS = "advanced_parameters";

    private static final String CONFIG_ATTRIBUTES = "attributes";

    private static final String KEY_DB_TYPE = "db_type";

    private static final String KEY_DB_DIALECT = "db_dialect";

    private static final String KEY_DB_DRIVER = "driver_name";

    private static final String KEY_DB_URL = "db_url";

    private String m_dbType;

    private String m_dialect;

    private String m_driver;

    private String m_dbUrl;

    private final Map<String, String> m_jdbcProperties = new HashMap<>();

    private final Map<String, String> m_advancedProperties = new HashMap<>();

    private final Map<String, Serializable> m_attributeValues = new HashMap<>();

    private final Map<String, Serializable> m_unmodifiableAttributeValues =
        Collections.unmodifiableMap(m_attributeValues);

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
    public String getDBType() {
        return m_dbType;
    }

    /**
     * Set database type
     *
     * @param dbType {@link DBType} name
     */
    public void setDBType(final String dbType) {
        this.m_dbType = dbType;
    }

    /**
     * Get database dialect
     *
     * @return the database dialect name
     */
    public String getDialect() {
        return m_dialect;
    }

    /**
     * Set database dialect
     *
     * @param dialect the name of database dialect
     */
    public void setDialect(final String dialect) {
        m_dialect = dialect;
    }

    /**
     * Get database driver
     *
     * @return DB driver name
     */
    public String getDriver() {
        return m_driver;
    }

    /**
     * Set database driver
     *
     * @param driver DB driver name
     */
    public void setDriver(final String driver) {
        this.m_driver = driver;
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

    /**
     * Gets the stored {@linkplain Attribute attribute} values.
     *
     * @return an unmodifiable {@linkplain Map mapping} of {@linkplain Attribute attribute}
     *         {@linkplain Attribute#getId() IDs} to values.
     */
    public Map<String, Serializable> getAttributeValues() {
        return m_unmodifiableAttributeValues;
    }

    /**
     * Transfers the {@linkplain Attribute attribute} values stored in this {@link DBSessionSettings} into the editable
     * argument {@linkplain Attribute attributes}.
     *
     * @param attributes the {@link Attribute} objects whose value is to be changed to what has been stored.
     */
    public void transferAttributeValuesOut(final Collection<Attribute<?>> attributes) {
        Attributes.injectEditableValues(m_attributeValues, attributes);
    }

    /**
     * Transfers the non-default {@linkplain Attribute attribute} values into this {@link DBSessionSettings}.
     *
     * @param attributes the {@link Attribute} objects whose non-default values to store.
     */
    public void transferAttributeValuesIn(final Collection<Attribute<?>> attributes) {
        m_attributeValues.clear();
        Attributes.extractNonDefaultValues(attributes, m_attributeValues);
    }

    //************************* Save, Validate & Load Settings *************************

    /**
     * Save settings into workspace
     *
     * @param settings the {@link ConfigWO} write only interface to store Node settings into workspace
     */
    public void saveSettingsTo(final ConfigWO settings) {
        final ConfigWO sessionInfoConfig = settings.addConfig(CONFIG_SESSION_INFO);
        sessionInfoConfig.addString(KEY_DB_TYPE, m_dbType);
        sessionInfoConfig.addString(KEY_DB_DIALECT, m_dialect);
        sessionInfoConfig.addString(KEY_DB_DRIVER, m_driver);
        sessionInfoConfig.addString(KEY_DB_URL, m_dbUrl);

        final ConfigWO jdbcConfig = sessionInfoConfig.addConfig(CONFIG_JDBC_PARAMETERS);
        saveParameters(m_jdbcProperties, jdbcConfig);

        final ConfigWO advancedConfig = sessionInfoConfig.addConfig(CONFIG_ADVANCED_PARAMETERS);
        saveParameters(m_advancedProperties, advancedConfig);

        Attributes.saveAttributeValues(m_attributeValues, sessionInfoConfig.addConfig(CONFIG_ATTRIBUTES));
    }

    private void saveParameters(final Map<String, String> parameters, final ConfigWO config) {
        parameters.forEach(config::addString);
    }

    /**
     * Validate settings before loading to model
     *
     * @param nodeSettings the {@link NodeSettingsRO} read only interface to access Node settings
     * @throws InvalidSettingsException will be thrown for invalid settings
     */
    public void validateSettings(final NodeSettingsRO nodeSettings) throws InvalidSettingsException {
        final Config sessionInfoConfig = nodeSettings.getConfig(CONFIG_SESSION_INFO);
        final DBSessionSettings sessionSettings = new DBSessionSettings();
        sessionSettings.setDBType(sessionInfoConfig.getString(KEY_DB_TYPE));
        sessionSettings.setDialect(sessionInfoConfig.getString(KEY_DB_DIALECT));
        sessionSettings.setDriver(sessionInfoConfig.getString(KEY_DB_DRIVER));
        sessionSettings.setDBUrl(sessionInfoConfig.getString(KEY_DB_URL));

        final ConfigRO jdbcConfig = sessionInfoConfig.getConfig(CONFIG_JDBC_PARAMETERS);
        final Map<String, String> jdbcProperties = new HashMap<>();
        loadParameters(jdbcProperties, jdbcConfig);
        sessionSettings.setAdvancedProperties(jdbcProperties);

        final ConfigRO advanvedConfig = sessionInfoConfig.getConfig(CONFIG_ADVANCED_PARAMETERS);
        final Map<String, String> advancedProperties = new HashMap<>();
        loadParameters(advancedProperties, advanvedConfig);
        sessionSettings.setAdvancedProperties(advancedProperties);

        sessionSettings.validate();
    }

    /**
     * Validates these database session settings.
     *
     * @throws InvalidSettingsException if the settings are invalid.
     */
    public void validate() throws InvalidSettingsException {
        final String dbType = m_dbType;
        if (StringUtils.isBlank(dbType) || !DBAgentRegistry.getInstance().getRegisteredDBType(dbType).isPresent()) {
            throw new InvalidSettingsException("Please choose a valid database type.");
        }

        final String dialect = m_dialect;
        if (StringUtils.isBlank(dialect) || !DBSQLDialectRegistry.getInstance().getDialect(dialect).isPresent()) {
            throw new InvalidSettingsException("Please choose a valid SQL dialect.");
        }

        final String driver = m_driver;
        if (StringUtils.isBlank(driver) || Objects.isNull(DefaultDBDriverRegistry.getInstance().getDriver(driver))) {
            throw new InvalidSettingsException("Please choose a valid driver name.");
        }

        final String dbUrl = m_dbUrl;
        if (StringUtils.isBlank(dbUrl) || !isValidateUrl(dbUrl)) {
            throw new InvalidSettingsException("Please enter a valid URL.");
        }

        if (m_advancedProperties.isEmpty()) {
            throw new InvalidSettingsException("Please enter valid advanced properties.");
        }
    }

    private boolean isValidateUrl(final String dbUrl) {
        return StringUtils.isNotBlank(dbUrl);
    }

    /**
     * Load settings from workspace
     *
     * @param settings the {@link ConfigRO} read only interface to access Node settings
     * @throws InvalidSettingsException will be thrown for invalid settings
     */
    public void loadSettingsFrom(final ConfigRO settings) throws InvalidSettingsException {
        final Config sessionInfoConfig = settings.getConfig(CONFIG_SESSION_INFO);
        m_dbType = sessionInfoConfig.getString(KEY_DB_TYPE);
        m_dialect = sessionInfoConfig.getString(KEY_DB_DIALECT);
        m_driver = sessionInfoConfig.getString(KEY_DB_DRIVER);
        m_dbUrl = sessionInfoConfig.getString(KEY_DB_URL);

        final ConfigRO jdbcConfig = sessionInfoConfig.getConfig(CONFIG_JDBC_PARAMETERS);
        loadParameters(m_jdbcProperties, jdbcConfig);

        final ConfigRO advancedConfig = sessionInfoConfig.getConfig(CONFIG_ADVANCED_PARAMETERS);
        loadParameters(m_advancedProperties, advancedConfig);

        if (sessionInfoConfig.containsKey(CONFIG_ATTRIBUTES)) {
            Attributes.loadAttributeValues(m_attributeValues, sessionInfoConfig.getConfig(CONFIG_ATTRIBUTES));
        }
    }

    private void loadParameters(final Map<String, String> parameters, final ConfigRO config)
        throws InvalidSettingsException {
        parameters.clear();
        for (String key : config.keySet()) {
            parameters.put(key, config.getString(key));
        }
    }

}
