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

package org.knime.database.node.connector;

import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DIALECT_IS_NOT_FOUND;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_COMPATIBLE;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_FOUND;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_TYPE_IS_NOT_FOUND;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_URL_IS_NOT_DEFINED;

import java.io.Serializable;
import java.net.URL;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.component.attribute.Attributes;

/**
 * DTO to exchange the database session settings between the Database Connector's dialog and the model entities.
 *
 * @author Viktor Buria
 */
public class DBSessionSettings {

    private static final String CONFIG_SESSION_INFO = "session_info";

    private static final String CONFIG_ATTRIBUTES = "attributes";

    private static final String KEY_DB_TYPE = "db_type";

    private static final String KEY_DB_DIALECT = "db_dialect";

    private static final String KEY_DB_DRIVER = "db_driver";

    private static final String KEY_DB_URL = "db_url";

    private String m_dbType;

    private String m_dialect;

    private String m_driver;

    private String m_dbUrl;

    private final Map<String, Serializable> m_attributeValues = new HashMap<>();

    private final Map<String, Serializable> m_unmodifiableAttributeValues =
        Collections.unmodifiableMap(m_attributeValues);

    /**
     * Constructs a {@link DBSessionSettings} object.
     */
    public DBSessionSettings() {
    }

    /**
     * Gets the current {@linkplain DBType#getId() database type ID}.
     *
     * @return an ID of the {@link DBType}.
     */
    public String getDBType() {
        return m_dbType;
    }

    /**
     * Sets the current {@linkplain DBType#getId() database type ID}.
     *
     * @param dbType the new database type ID
     */
    public void setDBType(final String dbType) {
        this.m_dbType = dbType;
    }

    /**
     * Gets the current {@linkplain DBSQLDialect#getId() database dialect ID}.
     *
     * @return a ID of the {@link DBSQLDialect}
     */
    public String getDialect() {
        return m_dialect;
    }

    /**
     * Sets the current {@linkplain DBSQLDialect#getId() database dialect ID}.
     *
     * @param dialect the new database dialect ID
     */
    public void setDialect(final String dialect) {
        m_dialect = dialect;
    }

    /**
     * Gets the current {@linkplain DBDriverDefinition#getId() database driver ID}.
     *
     * @return a ID of the current database driver
     */
    public String getDriver() {
        return m_driver;
    }

    /**
     * Sets the current {@linkplain DBDriverDefinition#getId() database driver ID}.
     *
     * @param driver the new database driver ID
     */
    public void setDriver(final String driver) {
        this.m_driver = driver;
    }

    /**
     * Gets the current database {@link URL}.
     *
     * @return the database {@link URL} as a {@link String}
     */
    public String getDBUrl() {
        return m_dbUrl;
    }

    /**
     * Sets the current database {@link URL}.
     *
     * @param dbUrl the new database URL
     */
    public void setDBUrl(final String dbUrl) {
        this.m_dbUrl = dbUrl;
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
     * Saves settings into the {@link NodeSettings}.
     *
     * @param settings the {@link NodeSettings} object
     */
    public void saveSettingsTo(final NodeSettingsWO settings) {
        final ConfigWO sessionInfoConfig = settings.addConfig(CONFIG_SESSION_INFO);
        sessionInfoConfig.addString(KEY_DB_TYPE, m_dbType);
        sessionInfoConfig.addString(KEY_DB_DIALECT, m_dialect);
        sessionInfoConfig.addString(KEY_DB_DRIVER, m_driver);
        sessionInfoConfig.addString(KEY_DB_URL, m_dbUrl);
        Attributes.saveAttributeValues(m_attributeValues, sessionInfoConfig.addConfig(CONFIG_ATTRIBUTES));
    }

    /**
     * Validates settings before loading from the {@link NodeSettings}.
     *
     * @param settings the {@link NodeSettings} object
     * @param variableContext the provider of the currently available variables.
     * @param includingExternalResources whether to validate property values whose derivation requires external
     *            resources.
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void validateSettings(final NodeSettingsRO settings, final VariableContext variableContext,
        final boolean includingExternalResources) throws InvalidSettingsException {
        final DBSessionSettings sessionSettings = new DBSessionSettings();
        sessionSettings.loadSettingsFrom(settings);
        sessionSettings.validate(variableContext, includingExternalResources);
    }

    /**
     * Validates these database session settings.
     *
     * @param variableContext the provider of the currently available variables.
     * @param includingExternalResources whether to validate property values whose derivation requires external
     *            resources.
     * @throws InvalidSettingsException if the database settings are invalid
     */
    public void validate(final VariableContext variableContext, final boolean includingExternalResources)
        throws InvalidSettingsException {
        final String dbTypeId = StringUtils.stripToEmpty(m_dbType);
        final DBType dbType = (dbTypeId.isEmpty() ? Optional.<DBType> empty()
            : DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId))
                .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_TYPE_IS_NOT_FOUND, dbTypeId)));

        final String dialect = m_dialect;
        if (StringUtils.isBlank(dialect)
            || !DBSQLDialectRegistry.getInstance().getFactory(dbType, dialect).isPresent()) {
            throw new InvalidSettingsException(String.format(DATABASE_DIALECT_IS_NOT_FOUND, dialect));
        }

        final String driver = m_driver;
        if (StringUtils.isBlank(driver) || !DBDriverRegistry.getInstance().getDriver(driver).isPresent()) {
            throw new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, driver));
        } else {
            final DBDriverWrapper driverWrapper = DBDriverRegistry.getInstance().getDriver(driver)
                .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, driver)));
            final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
            if (!DBType.DEFAULT.equals(dbType) && !dbType.equals(driverDefinition.getDBType())) {
                throw new InvalidSettingsException(
                    String.format(DATABASE_DRIVER_IS_NOT_COMPATIBLE, driver, dbType.getName()));
            }
        }

        if (StringUtils.isBlank(m_dbUrl)) {
            throw new InvalidSettingsException(DATABASE_URL_IS_NOT_DEFINED);
        }

        Attributes.validate(m_attributeValues, variableContext, includingExternalResources, dbTypeId, driver, dialect);
    }

    /**
     * Loads validated settings from the {@link NodeSettings}.
     *
     * @param settings the {@link NodeSettings} object
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        loadSettingsFrom(settings);
    }

    /**
     * Loads settings from a {@link NodeSettingsRO} object.
     *
     * @param settings the {@link NodeSettingsRO} object to load settings from.
     * @throws InvalidSettingsException if any of the settings keys is not available or a setting is invalid.
     */
    protected void loadSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        final Config sessionInfoConfig = settings.getConfig(CONFIG_SESSION_INFO);
        m_dbType = sessionInfoConfig.getString(KEY_DB_TYPE);
        m_dialect = sessionInfoConfig.getString(KEY_DB_DIALECT);
        m_driver = sessionInfoConfig.getString(KEY_DB_DRIVER);
        m_dbUrl = sessionInfoConfig.getString(KEY_DB_URL);
        if (sessionInfoConfig.containsKey(CONFIG_ATTRIBUTES)) {
            Attributes.loadAttributeValues(m_attributeValues, sessionInfoConfig.getConfig(CONFIG_ATTRIBUTES));
        }
    }
}
