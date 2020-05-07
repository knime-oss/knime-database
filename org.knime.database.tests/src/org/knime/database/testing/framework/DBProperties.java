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

package org.knime.database.testing.framework;

import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;

/**
 * Database properties helper class for an integration testing. Database properties are evaluated in the following
 * order:
 * <ul>
 * <li>System properties
 * <li>Environment variables
 * <li>database.properties file in the src folder
 * <li>database-default.properties file in the src folder
 * </ul>
 *
 * @author Viktor Buria
 */
public final class DBProperties {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBProperties.class);

    /**
     * Enable or disable database from a testing cycle.
     */
    public static final String ENABLE = "enable";

    /**
     * Database host address.
     */
    public static final String HOST = "host";

    /**
     * Database port.
     */
    public static final String PORT = "port";

    /**
     * Database name.
     */
    public static final String DATABASE = "database";

    /**
     * Database user name.
     */
    public static final String USER = "user";

    /**
     * Database user password.
     */
    public static final String PASSWORD = "password";

    /**
     * File path to a database driver.
     */
    public static final String DRIVER_PATH = "driver.path";

    /**
     * SQL script to cleaning up a database after each executed test.
     */
    public static final String SCRIPT_RESET_DB = "script.reset_db";

    /**
     * Enables testing of in-memory databases only like H2, SQLite and MS Access(UCanAccess).
     *
     */
    public static final String IN_MEMORY_ONLY = "in_memory_only";

    private static final String PREFIX = "knime.database.";

    private static final String PROPERTIES_FILE = "/databases.properties";

    private static final String DEFAULT_PROPERTIES_FILE = "/databases-default.properties";

    private static final Properties DB_PROPERTIES;
    static {
        try (InputStream defaultInput = DBProperties.class.getResourceAsStream(DEFAULT_PROPERTIES_FILE);
                InputStream input = DBProperties.class.getResourceAsStream(PROPERTIES_FILE)) {
            final Properties defaultProperties = new Properties();
            defaultProperties.load(defaultInput);
            DB_PROPERTIES = new Properties(defaultProperties);
            DB_PROPERTIES.load(input);
            final StringWriter buf = new StringWriter();
            DB_PROPERTIES.list(new PrintWriter(buf));
            LOGGER.info("Properties: " + buf.toString());
        } catch (final Throwable ignored) {
            throw new IllegalStateException("Could not find property file: " + DEFAULT_PROPERTIES_FILE);
        }
    }

    /**
     * Finds common database property.
     *
     * @param key a name of the property to find
     * @return the property value
     */
    public static String get(final String key) {
        return get(key, PREFIX).orElseThrow(() -> new IllegalArgumentException("Cannot find value for the key " + key));
    }

    /**
     * Finds database property by database type only.
     *
     * @param key a name of the property to find
     * @param type the {@link DBType}
     * @return the property value
     */
    public static String get(final String key, final DBType type) {
        final String typeId = Objects.requireNonNull(type, "database type").getId();
        return get(key, PREFIX + typeId + ".").orElseThrow(() -> new IllegalArgumentException(
            "Cannot find value for the key '" + key + "' and the type '" + type.getId() + "'"));
    }

    /**
     * Finds property by database type, dialect and driver. If could not find than try to find property by database type
     * only.
     *
     * @param key a name of the property to find
     * @param id the {@link Database.ID}
     * @return the property value
     */
    public static String get(final String key, final Database.ID id) {
        final DBType type = Objects.requireNonNull(id, "database ID").getType();
        return get(key, PREFIX + type.getId() + "." + id.getDialect() + "." + id.getDriver() + ".")
            .orElseGet(() -> get(key, PREFIX + type.getId() + ".").orElseThrow(() -> new IllegalArgumentException(
                "Cannot find value for the key '" + key + "' and the database '" + id + "'")));
    }

    /**
     * Raw access to the test properties, in most cases it is better to use
     * {@link #get(String, org.knime.database.testing.framework.Database.ID)} or {@link #get(String, DBType)}.
     *
     * @param key the key to look up
     * @param prefix the prefix of the key
     * @return An {@link Optional} containing the resulting value or {@link Optional#empty()} if it was not found
     */
    public static Optional<String> get(final String key, final String prefix) {
        final String propertyKey = prefix + key;
        final String systemProperty = System.getProperty(propertyKey, System.getenv().get(propertyKey));
        if (systemProperty != null) {
            LOGGER
                .info("System or environment property found for key: " + propertyKey + " with value " + systemProperty);
        }
        return Optional.ofNullable(systemProperty != null ? systemProperty : DB_PROPERTIES.getProperty(propertyKey));
    }

    private DBProperties() {
        throw new UnsupportedOperationException();
    }

}
