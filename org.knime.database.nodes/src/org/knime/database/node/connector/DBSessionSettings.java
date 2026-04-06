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

package org.knime.database.node.connector;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DIALECT_IS_NOT_FOUND;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_COMPATIBLE;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_FOUND;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_NONE_REGISTERED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_TYPE_IS_NOT_FOUND;

import java.io.Serializable;
import java.net.URL;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.message.Message;
import org.knime.core.node.message.MessageBuilder;
import org.knime.core.node.util.CheckUtils;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.DeprecatedDriverInfo;
import org.knime.database.node.component.attribute.Attributes;

/**
 * DTO to exchange the database session settings between the Database Connector's dialog and the model entities.
 *
 * @author Viktor Buria
 */
public abstract class DBSessionSettings {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBSessionSettings.class);

    private static final String CONFIG_SESSION_INFO = "session_info";

    private static final String CONFIG_ATTRIBUTES = "attributes";

    private static final String KEY_DB_TYPE = "db_type";

    private static final String KEY_DB_DIALECT = "db_dialect";

    private static final String KEY_DB_DRIVER = "db_driver";

    private static final String KEY_LATEST_DB_DRIVER = "db_driver_latest";

    /**
     * Structural pre-load check: verifies that required ID fields are non-blank, without consulting any registry.
     * <p>
     * Intentionally kept lightweight so that {@link #validateSettings(NodeSettingsRO)} always passes for
     * structurally valid settings. This ensures {@code loadModelSettingsFrom} is not skipped during workflow
     * loading even when an extension that provides a driver is not installed. Whether the referenced
     * type/dialect/driver are actually installed is checked separately in
     * {@link #validatePrimaryIdsInstalled(String, String, String, boolean)}, which is called at configuration
     * time via {@link #validate(VariableContext)}.
     * </p>
     * <p>
     * See AP-22158: loading an executed node whose driver has been moved to an optional extension used to leave
     * the node model with default settings because the full registry check threw before
     * {@code loadModelSettingsFrom} could run.
     * </p>
     */
    private static void validatePrimaryIdsNonEmpty(final String dbTypeId, final String dialectId,
        final String driverId, final boolean useLatestDriver) throws InvalidSettingsException {
        CheckUtils.checkSetting(StringUtils.isNotBlank(dbTypeId), DATABASE_TYPE_IS_NOT_FOUND, dbTypeId);
        CheckUtils.checkSetting(StringUtils.isNotBlank(dialectId), DATABASE_DIALECT_IS_NOT_FOUND, dialectId);
        CheckUtils.checkSetting(useLatestDriver || StringUtils.isNotBlank(driverId), DATABASE_DRIVER_IS_NOT_FOUND,
            driverId);
    }

    /**
     * Full configuration-time check: verifies that the given type, dialect, and driver IDs are registered and
     * mutually compatible, and emits an actionable error when a deprecated driver extension is missing.
     * <p>
     * Called from {@link #validate(VariableContext)}, which is invoked during node configuration. Keeping these
     * registry lookups out of {@link #validateSettings(NodeSettingsRO)} (which uses
     * {@link #validatePrimaryIdsNonEmpty} instead) prevents a missing driver from blocking settings load and
     * ensures the informative "install extension X" message appears at configuration time rather than silently
     * leaving the node model with default values.
     * </p>
     * <p>
     * See AP-22158.
     * </p>
     */
    private static void validatePrimaryIdsInstalled(final String dbTypeId, final String dialectId,
        final String driverId, final boolean useLatestDriver) throws InvalidSettingsException {
        final DBType dbType = (StringUtils.isEmpty(dbTypeId) ? Optional.<DBType> empty()
            : DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId))
                .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_TYPE_IS_NOT_FOUND, dbTypeId)));

        final boolean isDialectValid =
            !isBlank(dialectId) && DBSQLDialectRegistry.getInstance().getFactory(dbType, dialectId).isPresent();
        CheckUtils.checkSetting(isDialectValid, DATABASE_DIALECT_IS_NOT_FOUND, dialectId);

        final var driverRegistry = DBDriverRegistry.getInstance();
        if (useLatestDriver) {
            final DBDriverWrapper driver = driverRegistry.getLatestDriver(dbType);
            CheckUtils.checkSettingNotNull(driver, DATABASE_DRIVER_NONE_REGISTERED, dbType.getName());
        } else {
            if (isBlank(driverId) || !driverRegistry.getDriver(driverId).isPresent()) {
                final Optional<DeprecatedDriverInfo> deprecatedDriverInfo =
                        driverRegistry.getMissingDeprecatedDriverInfo(driverId);
                if (deprecatedDriverInfo.isPresent()) {
                    final DeprecatedDriverInfo info = deprecatedDriverInfo.get();
                    final MessageBuilder builder = Message.builder();
                    final Optional<Message> message = builder.withSummary("Deprecated driver with id " + info.id()
                        + " has been moved to the " + info.featureName()
                        + " extension which needs to be installed manually.")
                        .addResolutions("Install the '" + info.featureName() + "' extension. For further details "
                            + "see the KNIME Database Extension Guide.").build();
                    throw message.orElseThrow().toInvalidSettingsException();
                }
                throw new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, driverId));
            }
            final DBDriverWrapper driverWrapper = driverRegistry.getDriver(driverId)
                .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, driverId)));
            final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
            final boolean isDBTypeCompatible =
                    DBType.DEFAULT.equals(dbType) || dbType.equals(driverDefinition.getDBType());
            CheckUtils.checkSetting(isDBTypeCompatible, DATABASE_DRIVER_IS_NOT_COMPATIBLE, driverId, dbType.getName());
        }
    }

    private String m_dbType;

    private String m_dialect;

    private String m_driver;

    private final Map<String, Serializable> m_attributeValues = new HashMap<>();

    private final Map<String, Serializable> m_unmodifiableAttributeValues =
        Collections.unmodifiableMap(m_attributeValues);

    private boolean m_useLatestDriver = true;

    /**
     * Constructs a {@link DBSessionSettings} object.
     */
    protected DBSessionSettings() {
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
     * Gets the current {@linkplain DBDriverDefinition#getId() database driver ID} or the latest driver id if
     * {@link #useLatestDriver()} returns <code>true</code>.
     * .
     *
     * @return a ID of the current database driver
     * @see #useLatestDriver()
     */
    public String getDriver() {
        if (useLatestDriver() && getDBType() != null) {
            final var dbType = DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType(getDBType());
            final DBDriverWrapper driver = DBDriverRegistry.getInstance().getLatestDriver(dbType);
            if (driver != null) {
                final var driverId = driver.getDriverDefinition().getId();
                LOGGER.debug("Latest driver selected. Using driver id: " + driverId);
                return driverId;
            }
            LOGGER.warn("Latest driver selected but no driver found in registry for DB type: " + dbType);
        }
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
     * Flag that indicates if the latest driver should be used.
     *
     * @param useLatest <code>true</code> if the latest driver should be used
     * @since 5.4
     */
    public void setUseLatestDriver(final boolean useLatest) {
        m_useLatestDriver = useLatest;
    }

    /**
     * Indicates if the latest driver should be used.
     *
     * @return <code>true</code> if the latest driver should be used
     * @since 5.4
     */
    public boolean useLatestDriver() {
        return m_useLatestDriver;
    }

    /**
     * Gets the current database {@link URL}.
     *
     * @return the database URL string.
     * @throws InvalidSettingsException if the settings are not valid.
     */
    public abstract String getDBUrl() throws InvalidSettingsException;

    /**
     * Gets the stored {@linkplain Attribute attribute} values.
     *
     * @return an unmodifiable {@linkplain Map mapping} of {@linkplain Attribute attribute}
     *         {@linkplain Attribute#getId() IDs} to values.
     */
    public Map<String, ? extends Serializable> getAttributeValues() {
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
        final NodeSettingsWO sessionInfoSettings = settings.addNodeSettings(CONFIG_SESSION_INFO);
        DBSessionAttributesCompatibilityHelper.addVersionSettings(sessionInfoSettings);
        sessionInfoSettings.addString(KEY_DB_TYPE, m_dbType);
        sessionInfoSettings.addString(KEY_DB_DIALECT, m_dialect);
        sessionInfoSettings.addString(KEY_DB_DRIVER, m_driver);
        sessionInfoSettings.addBoolean(KEY_LATEST_DB_DRIVER, m_useLatestDriver);
        Attributes.saveAttributeValues(m_attributeValues, sessionInfoSettings.addConfig(CONFIG_ATTRIBUTES));
        addSessionInfoSettings(sessionInfoSettings);
    }

    /**
     * Validates settings before loading from the {@link NodeSettings}.
     *
     * @param settings the {@link NodeSettings} object
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        final NodeSettingsRO sessionInfoSettings = settings.getNodeSettings(CONFIG_SESSION_INFO);
        final String dbType = sessionInfoSettings.getString(KEY_DB_TYPE);
        final String dialect = sessionInfoSettings.getString(KEY_DB_DIALECT);
        final String driver = sessionInfoSettings.getString(KEY_DB_DRIVER);
        final boolean useLatestDriver = sessionInfoSettings.getBoolean(KEY_LATEST_DB_DRIVER, false);
        validatePrimaryIdsNonEmpty(dbType, dialect, driver, useLatestDriver);
        validateSessionInfoSettings(sessionInfoSettings);
        if (sessionInfoSettings.containsKey(CONFIG_ATTRIBUTES)) {
            final Map<String, Serializable> attributeValues = new HashMap<>();
            Attributes.loadAttributeValues(attributeValues, sessionInfoSettings.getNodeSettings(CONFIG_ATTRIBUTES));
            Attributes.validateWithoutExternalResources(attributeValues, dbType, driver, dialect);
        }
    }

    /**
     * Validates these database session settings.
     *
     * @param variableContext the provider of the currently available variables.
     * @throws InvalidSettingsException if the database settings are invalid
     */
    public void validate(final VariableContext variableContext) throws InvalidSettingsException {
        validatePrimaryIdsInstalled(m_dbType, m_dialect, m_driver, m_useLatestDriver);
        Attributes.validate(m_attributeValues, variableContext, m_dbType, m_driver, m_dialect);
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
     * Adds more session info data to the settings.
     * <p>
     * The default implementation of this methods does not add any additional data to the settings.
     * </p>
     *
     * @param sessionInfoSettings the session info settings which are to be written to a store.
     */
    protected void addSessionInfoSettings(final NodeSettingsWO sessionInfoSettings) {
        //can be overwritten for add additional session settings
    }

    /**
     * Gets more session info data from the settings.
     * <p>
     * The default implementation of this methods does not get any additional data from the settings.
     * </p>
     *
     * @param sessionInfoSettings the session info settings read from a store.
     * @throws InvalidSettingsException if any of the settings keys is not available or a setting is invalid.
     */
    protected void getSessionInfoSettings(final NodeSettingsRO sessionInfoSettings) throws InvalidSettingsException {
        //can be overwritten for get additional session settings
    }

    /**
     * Loads settings from a {@link NodeSettingsRO} object.
     *
     * @param settings the {@link NodeSettingsRO} object to load settings from.
     * @throws InvalidSettingsException if any of the settings keys is not available or a setting is invalid.
     */
    protected void loadSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        final NodeSettingsRO sessionInfoSettings = settings.getNodeSettings(CONFIG_SESSION_INFO);
        m_dbType = sessionInfoSettings.getString(KEY_DB_TYPE);
        m_dialect = sessionInfoSettings.getString(KEY_DB_DIALECT);
        m_driver = sessionInfoSettings.getString(KEY_DB_DRIVER);
        m_useLatestDriver = sessionInfoSettings.getBoolean(KEY_LATEST_DB_DRIVER, false);
        if (sessionInfoSettings.containsKey(CONFIG_ATTRIBUTES)) {
            Attributes.loadAttributeValues(m_attributeValues, sessionInfoSettings.getNodeSettings(CONFIG_ATTRIBUTES));
        }

        DBSessionAttributesCompatibilityHelper
            .setBackwardCompatibleAttributeValues(m_dbType, m_attributeValues, sessionInfoSettings);
        getSessionInfoSettings(sessionInfoSettings);
    }

    /**
     * Validates more session info data in the settings.
     * <p>
     * The default implementation of this methods does not validate any additional data in the settings.
     * </p>
     *
     * @param sessionInfoSettings the session info settings to validate.
     * @throws InvalidSettingsException if any of the settings keys is not available or a setting is invalid.
     */
    protected void validateSessionInfoSettings(final NodeSettingsRO sessionInfoSettings)
        throws InvalidSettingsException {
        //can be overwritten for additional validation
    }
}
