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

package org.knime.database.node.connector.file;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.VariableContext;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.DBSessionSettings;

/**
 * Settings for <em>file-based database connector node</em>.
 *
 * @author Viktor Buria
 */
public abstract class FileDBConnectorSettings extends DBSessionSettings {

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

    /**
     * Creates JDBC URL for a database session {@linkplain DBSessionSettings settings}.
     *
     * @return the {@link String } representation of generated JDBC URL. That URL will be used to established connection
     *         to a database.
     * @throws InvalidSettingsException if the settings for the JDBC url are invalid
     */
    protected abstract String createJdbcUrl() throws InvalidSettingsException;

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
        try {
            setDBUrl(createJdbcUrl());
        } catch (InvalidSettingsException ex) {
            //this shouldn't happen
            throw new IllegalStateException(ex);
        }

        final ConfigWO config = settings.addConfig(m_configName);

        saveSettingsToConfig(config);

        super.saveSettingsTo(settings);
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
    public void validateSettings(final NodeSettingsRO settings, final VariableContext variableContext,
        final boolean includingExternalResources) throws InvalidSettingsException {
        super.validateSettings(settings, variableContext, includingExternalResources);

        final ConfigRO config = settings.getConfig(m_configName);

        final DBLocationType location = DBLocationType.findOrElseNone(config.getString(KEY_DB_LOCATION));
        if (location == DBLocationType.NONE) {
            throw new InvalidSettingsException("Database location " + location + " cannot be found.");
        }

        config.getString(KEY_DB_PATH);
        config.getString(KEY_IN_MEMORY_DATABASE_NAME);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadValidatedSettingsFrom(settings);

        final ConfigRO config = settings.getConfig(m_configName);

        m_location = DBLocationType.findOrElseNone(config.getString(KEY_DB_LOCATION));
        m_path = config.getString(KEY_DB_PATH);
        m_inMemoryDatabase = config.getString(KEY_IN_MEMORY_DATABASE_NAME);

        final String jdbcUrl = createJdbcUrl();
        if (jdbcUrl == null && m_location == DBLocationType.FILE) {
            throw new InvalidSettingsException(
                String.format("Can't create a database URL for the %s database path.", m_path));
        }
        setDBUrl(jdbcUrl);
    }

}
