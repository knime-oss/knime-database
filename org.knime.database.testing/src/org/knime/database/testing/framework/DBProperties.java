/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.testing.framework;

import java.io.InputStream;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

import org.knime.database.DBType;

/**
 * Database properties helper class for an integration testing.
 * 
 * @author Viktor Buria
 */
public final class DBProperties {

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

    private static Optional<String> get(final String key, final String prefix) {
        final String propertyKey = prefix + key;
        final String systemProperty = System.getProperty(propertyKey, System.getenv().get(propertyKey));
        return Optional.ofNullable(systemProperty != null ? systemProperty : DB_PROPERTIES.getProperty(propertyKey));
    }

    private DBProperties() {
        throw new UnsupportedOperationException();
    }

}
