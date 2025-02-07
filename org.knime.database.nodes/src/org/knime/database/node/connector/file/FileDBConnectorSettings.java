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

package org.knime.database.node.connector.file;

import static java.util.Collections.emptySet;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_DATABASE;
import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_FILE;
import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_LOCATION;
import static org.knime.database.driver.URLTemplates.resolveDriverUrl;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_URL_IS_BLANK;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_URL_TEMPLATE_IS_INVALID;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_PATH_IS_NOT_DEFINED;
import static org.knime.database.node.connector.ConnectorMessages.IN_MEMORY_DATABSE_NAME_IS_NOT_DEFINED;
import static org.knime.database.node.connector.file.FileDBConnectorHelper.computeDatabasePath;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.VariableContext;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.DBSessionSettings;
import org.knime.database.util.BlankTokenValueException;
import org.knime.database.util.NestedTokenException;
import org.knime.database.util.NoSuchTokenException;
import org.knime.database.util.StringTokenException;

/**
 * Settings for <em>file-based database connector node</em>.
 *
 * @author Viktor Buria
 */
public abstract class FileDBConnectorSettings extends DBSessionSettings {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(FileDBConnectorSettings.class);

    private static final DBLocationType DEFAULT_DB_LOCATION = DBLocationType.IN_MEMORY;

    /**
     * A node configuration key for a boolean flag that define that database file should be used to originate
     * connection.
     */
    static final String KEY_DB_LOCATION = "location";

    /**
     * A node configuration key to define a path to the database file.
     */
    static final String KEY_DB_PATH = "path";

    /**
     * A node configuration key to define a in-memory database name.
     */
    static final String KEY_IN_MEMORY_DATABASE_NAME = "in_memory_database_name";

    private final String m_configName;

    private DBLocationType m_location = DEFAULT_DB_LOCATION;

    private String m_path = "";

    private String m_inMemoryDatabase;

    @Override
    public String getDBUrl() throws InvalidSettingsException {
        return createJdbcUrl(emptySet());
    }

    /**
     * Creates a JDBC URL for a database session {@linkplain DBSessionSettings settings} object.
     * <p>
     * The default implementation of this method lets URL templates use the {@link #getLocation() location} property in
     * conditions with the {@linkplain DBLocationType#getUserFriendlyName() user friendly name of its values} and either
     * the computed path as {@code file} or the database name as {@code database}, depending on the chosen location.
     * </p>
     *
     * @param extensionsToRemove the file extensions to remove from the file path.
     * @return the {@link String} representation of the created JDBC URL which will be used for establishing connections
     *         to the database.
     * @throws InvalidSettingsException if the settings for the JDBC URL are invalid.
     */
    protected String createJdbcUrl(final Set<String> extensionsToRemove) throws InvalidSettingsException {
        final Optional<DBDriverWrapper> driver = DBDriverRegistry.getInstance().getDriver(getDriver());
        if (!driver.isPresent()) {
            return null;
        }
        final DBLocationType location = getLocation();
        final Map<String, String> tokenReplacements = new HashMap<>();
        if (location == DBLocationType.FILE) {
            tokenReplacements.put(VARIABLE_NAME_FILE, computeDatabasePath(getPath(), extensionsToRemove));
        } else {
            tokenReplacements.put(VARIABLE_NAME_DATABASE, getInMemoryDatabase());
        }
        final Map<String, String> variableValues = new HashMap<>(tokenReplacements);
        variableValues.put(VARIABLE_NAME_LOCATION, location.getUserFriendlyName());
        try {
            return resolveDriverUrl(driver.get().getURLTemplate(), variableValues, tokenReplacements);
        } catch (final BlankTokenValueException exception) {
            final String token = exception.getToken();
            String message = exception.getMessage();
            if (token != null) {
                switch (token) {
                    case VARIABLE_NAME_FILE:
                        message = DATABASE_PATH_IS_NOT_DEFINED;
                        break;
                    case VARIABLE_NAME_DATABASE:
                        message = IN_MEMORY_DATABSE_NAME_IS_NOT_DEFINED;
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
     * Constructs a {@link FileDBConnectorSettings} object.
     *
     * @param configName the name of configuration to save and loaded node settings for a current node.
     */
    public FileDBConnectorSettings(final String configName) {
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
     * Gets database location type.
     *
     * @return the {@linkplain DBLocationType database location}
     */
    public DBLocationType getLocation() {
        return m_location;
    }

    /**
     * Sets the given database location type.
     *
     * @param location the {@linkplain DBLocationType database location}
     */
    public void setLocation(final DBLocationType location) {
        m_location = location;
    }

    /**
     * Gets the database file path.
     *
     * @return the path to a database file
     */
    public String getPath() {
        return m_path;
    }

    /**
     * Sets the database file path.
     *
     * @param path the database file path
     */
    public void setPath(final String path) {
        m_path = path;
    }

    /**
     * Gets the name of in-memory database.
     *
     * @return the name of in-memory database
     */
    public String getInMemoryDatabase() {
        return m_inMemoryDatabase;
    }

    /**
     * Sets the name for in-memory database.
     *
     * @param database the name of in-memory database
     */
    public void setInMemoryDatabase(final String database) {
        m_inMemoryDatabase = database;
    }

    //************************* Save, Validate & Load Settings *************************

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        super.saveSettingsTo(settings);
        saveSettingsToConfig(settings.addConfig(m_configName));
    }

    /**
     * Saves the file-based connector settings to the {@linkplain ConfigWO configuration}.
     * <p>
     * The method must be extended when additional parameters should be stored by a subclass.
     * </p>
     *
     * @param config the configuration object to save node settings.
     */
    protected void saveSettingsToConfig(final ConfigWO config) {
        config.addString(KEY_DB_LOCATION, m_location.name());
        config.addString(KEY_DB_PATH, m_path);
        config.addString(KEY_IN_MEMORY_DATABASE_NAME, m_inMemoryDatabase);
    }

    @Override
    public void validate(final VariableContext variableContext) throws InvalidSettingsException {
        super.validate(variableContext);
        if (m_location == DBLocationType.NONE) {
            throw new InvalidSettingsException("Database location " + m_location + " is not a valid choice.");
        }
        if (isBlank(getDBUrl())) {
            throw new InvalidSettingsException(DATABASE_DRIVER_URL_IS_BLANK);
        }
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.validateSettings(settings);
        final ConfigRO config = settings.getConfig(m_configName);
        final String location = config.getString(KEY_DB_LOCATION);
        final DBLocationType locationConstant = DBLocationType.findOrElseNone(config.getString(KEY_DB_LOCATION));
        if (locationConstant == DBLocationType.NONE) {
            throw new InvalidSettingsException("Database location " + location + " cannot be found.");
        }
        // The URL is not validated because the template may change independently from the node's lifecycle.
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadSettingsFrom(settings);
        final ConfigRO config = settings.getConfig(m_configName);
        m_location = DBLocationType.findOrElseNone(config.getString(KEY_DB_LOCATION));
        m_path = config.getString(KEY_DB_PATH);
        m_inMemoryDatabase = config.getString(KEY_IN_MEMORY_DATABASE_NAME);
    }

}
