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
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;

public class DBProperties {

    public static final String ENABLE = "enable";

    public static final String HOST = "host";

    public static final String PORT = "port";

    public static final String DATABASE = "database";

    public static final String USER = "user";

    public static final String PASSWORD = "password";

    public static final String DRIVER_PATH = "driver.path";

    public static final String SCRIPT_RESET_DB = "script.reset_db";

    private static final String PREFIX = "knime.database.";

    static final String IN_MEMORY_ONLY = PREFIX + "in_memory_only";

    private static final Map<DBType, String> DB_TYPE_TO_PREFIX = new HashMap<>();
    static {
        DB_TYPE_TO_PREFIX.put(H2.DB_TYPE, PREFIX + "h2.");
        DB_TYPE_TO_PREFIX.put(SQLite.DB_TYPE, PREFIX + "sqlite.");
        DB_TYPE_TO_PREFIX.put(MySQL.DB_TYPE, PREFIX + "mysql.");
        DB_TYPE_TO_PREFIX.put(Postgres.DB_TYPE, PREFIX + "postgres.");
        DB_TYPE_TO_PREFIX.put(MSSQLServer.DB_TYPE, PREFIX + "mssql_server.");
        DB_TYPE_TO_PREFIX.put(Oracle.DB_TYPE, PREFIX + "oracle.");
        DB_TYPE_TO_PREFIX.put(Db2.DB_TYPE, PREFIX + "db2.");
    }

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

    private final DBType m_dbType;

    public DBProperties(final DBType dbType) {
        m_dbType = dbType;
    }

    public String get(final String key) {
        return get(key, m_dbType);
    }

    public static String get(final String key, final DBType dbType) {
        final String prefix = DB_TYPE_TO_PREFIX.get(dbType);
        final String propertyKey = prefix == null ? key : prefix + key;
        final String systemProperty = System.getProperty(propertyKey, System.getenv().get(propertyKey));
        return systemProperty != null ? systemProperty : DB_PROPERTIES.getProperty(propertyKey);
    }

}
