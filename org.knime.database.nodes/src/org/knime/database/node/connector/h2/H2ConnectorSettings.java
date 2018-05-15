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
 *   Nov 11, 2017 (viktor): created
 */
package org.knime.database.node.connector.h2;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.util.Arrays;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.core.util.pathresolve.ResolverUtil;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.DBSessionSettings;

/**
 * Data Transfer Object to exchange settings between the H2 Database Connector's dialog and the model entities.
 *
 * @author Viktor Buria
 */
class H2ConnectorSettings extends DBSessionSettings {

    private static final String URL_PREFIX = "jdbc:h2:";

    private static final String[] FILE_EXCLUDES = {".h2.db", ".mv.db"};

    private static final DBLocationType DEFAULT_DB_LOCATION = DBLocationType.file;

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
    static final String KEY_IN_MEMORY_DB_NAME = "in-memory_db_name";

    private DBLocationType m_location = DEFAULT_DB_LOCATION;

    private String m_path = "";

    private String m_inMemoryDatabaseName = "test";

    /**
     * Constructs a {@link H2ConnectorSettings} object.
     */
    H2ConnectorSettings() {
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
    public String getInMemoryDatabaseName() {
        return m_inMemoryDatabaseName;
    }

    /**
     * Sets the name for in-memory database.
     *
     * @param database the name of in-memory database
     */
    public void setInMemoryDatabaseName(final String database) {
        m_inMemoryDatabaseName = database;
    }

    //************************* Save, Validate & Load Settings *************************

    @Override
    public void saveDialogSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        if (m_location == DBLocationType.file) {
            if (StringUtils.isBlank(m_path)) {
                throw new InvalidSettingsException("Database file path is blank");

            } else if (createJdbcUrl(m_path) == null) {
                throw new InvalidSettingsException(
                    "Database file must be a local file, but " + m_path + " seems to be a remote file");
            }
        } else if (m_location == DBLocationType.in_memory) {

            if (StringUtils.isBlank(m_inMemoryDatabaseName)) {
                throw new InvalidSettingsException("In-memory database name is blank");
            }
        }

        saveSettingsTo(settings);
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        final Config h2Config = settings.addConfig("h2-connection");
        h2Config.addString(KEY_DB_LOCATION, m_location.name());
        h2Config.addString(KEY_DB_PATH, m_path);
        h2Config.addString(KEY_IN_MEMORY_DB_NAME, m_inMemoryDatabaseName);

        computeDatabaseUrl();

        super.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.validateSettings(settings);

        final Config h2Config = settings.getConfig("h2-connection");

        final String location = h2Config.getString(KEY_DB_LOCATION);
        if (DBLocationType.findOrElseNone(location) == DBLocationType.none) {
            throw new InvalidSettingsException("Database location" + location + "cannot be found.");
        }
        h2Config.getString(KEY_DB_PATH);
        h2Config.getString(KEY_IN_MEMORY_DB_NAME);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadValidatedSettingsFrom(settings);

        final Config h2Config = settings.getConfig("h2-connection");
        m_location = DBLocationType.findOrElseNone(h2Config.getString(KEY_DB_LOCATION));
        m_path = h2Config.getString(KEY_DB_PATH);
        m_inMemoryDatabaseName = h2Config.getString(KEY_IN_MEMORY_DB_NAME);

        computeDatabaseUrl();
    }

    private void computeDatabaseUrl() {

        if (m_location == DBLocationType.file) {
            setDBUrl(createJdbcUrl(m_path));

        } else if (m_location == DBLocationType.in_memory) {
            setDBUrl(URL_PREFIX + "mem:" + m_inMemoryDatabaseName);
        }
    }

    /**
     * Create a JDBC URL from the given connection settings.
     *
     * @param dbPath the location of H2 database file
     * @return the JDBC URL based on the given settings, must be {@code null} when URL cannot be created.
     */
    private String createJdbcUrl(final String dbPath) {
        String path;
        try {
            final URL url = new URL(dbPath);
            final URI uri =
                new URI(url.getProtocol(), url.getHost(), URLDecoder.decode(url.getPath(), UTF_8.name()), null);

            File resolveURItoLocalFile = ResolverUtil.resolveURItoLocalFile(uri);
            if (resolveURItoLocalFile == null) {
                // Database file must be a local file, but URL seems to be a remote file.
                return null;
            }
            resolveURItoLocalFile = resolveURItoLocalFile.getCanonicalFile();

            path = removeFileExtension(resolveURItoLocalFile.getAbsolutePath());
        } catch (IOException | URISyntaxException e) {
            path = removeFileExtension(dbPath);
        }
        return URL_PREFIX + path;
    }

    private String removeFileExtension(final String path) {
        final String pathInLowerCase = path.toLowerCase();

        final Optional<String> fileExtension =
            Arrays.stream(FILE_EXCLUDES).filter(pathInLowerCase::endsWith).findFirst();

        return fileExtension.map(e -> path.substring(0, path.length() - e.length())).orElse(path);
    }

}
