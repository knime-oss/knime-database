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

import static org.knime.database.testing.framework.DBProperties.IN_MEMORY_ONLY;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.driver.DBDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.locator.OracleTestDriverLocator;
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.db2.dialect.Db2DBSQLDialect;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.h2.H2DriverLocator;
import org.knime.database.extension.h2.dialect.H2DBSQLDialect;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.msaccess.MSAccessDriverLocator;
import org.knime.database.extension.msaccess.dialect.MSAccessDBSQLDialect;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mssql.MSSQLServerDriverLocator;
import org.knime.database.extension.mssql.dialect.MSSQLServerDBSQLDialect;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.mysql.dialect.MySQLDBSQLDialect;
import org.knime.database.extension.mysql.driver.MySQL5DriverLocator;
import org.knime.database.extension.mysql.driver.MySQL8DriverLocator;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.oracle.dialect.OracleDBSQLDialect;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.postgres.PostgresDriverLocator;
import org.knime.database.extension.postgres.dialect.PostgreSQLDBSQLDialect;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.extension.sqlite.SQLiteDriverLocator;
import org.knime.database.extension.sqlite.dialect.SQLiteDBSQLDialect;
import org.knime.database.extensions.sqlserver.driver.MSSQLServerOfficialDriverLocator;
import org.knime.database.testing.framework.db.DB2Database;
import org.knime.database.testing.framework.db.DB2Database.DB2DriverLocator;
import org.knime.database.testing.framework.db.H2Database;
import org.knime.database.testing.framework.db.MSAccessDatabase;
import org.knime.database.testing.framework.db.MSSQLServerDatabase;
import org.knime.database.testing.framework.db.MySQLDatabase;
import org.knime.database.testing.framework.db.OracleDatabase;
import org.knime.database.testing.framework.db.PostgreSQLDatabase;
import org.knime.database.testing.framework.db.SQLiteDatabase;

/**
 * Helper class to handle databases for an integration testing needs.
 *
 * @author Viktor Buria
 */
public final class DatabaseRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseRegistry.class);

    // Register proprietary IBM Db2 driver.
    static {
        if (!isInMemoryOnly()) {
            final List<DBDriverLocator> driverLocators = new ArrayList<>();
            if (isEnabled(Db2.DB_TYPE)) {
                driverLocators.add(registerDriver(Db2.DB_TYPE, DB2Database.DB2DriverLocator::new));
            }
            DBDriverRegistry.getInstance().registerUserDrivers(driverLocators);
        }
    }

    /**
     * An array of databases for integration testing.
     */
    public static final Database<?>[] AVAILABLE_DATABASES;
    static {
        final List<Database<?>> databases = new ArrayList<>();
        try {

            if (isEnabled(H2.DB_TYPE)) {
                databases.add(H2Database.builder(H2DBSQLDialect.ID, H2DriverLocator.DRIVER_ID).build());
            }
            if (isEnabled(SQLite.DB_TYPE)) {
                databases.add(SQLiteDatabase.builder(SQLiteDBSQLDialect.ID, SQLiteDriverLocator.DRIVER_ID).build());
            }
            if (isEnabled(MSAccess.DB_TYPE)) {
                databases.add(MSAccessDatabase.builder(MSAccessDBSQLDialect.ID, MSAccessDriverLocator.DRIVER_ID).build());
            }
            if (!isInMemoryOnly()) {
                if (isEnabled(MySQL.DB_TYPE)) {
                    databases.add(MySQLDatabase.builder(MySQLDBSQLDialect.ID, MySQL5DriverLocator.DRIVER_ID).build());
                    databases.add(MySQLDatabase.builder(MySQLDBSQLDialect.ID, MySQL8DriverLocator.DRIVER_ID).build());
                }
                if (isEnabled(Postgres.DB_TYPE)) {
                    databases.add(PostgreSQLDatabase.builder(PostgreSQLDBSQLDialect.ID,
                        PostgresDriverLocator.DRIVER_ID).build());
                }
                if (isEnabled(Oracle.DB_TYPE)) {
                    databases.add(OracleDatabase.builder(OracleDBSQLDialect.ID, OracleTestDriverLocator.DRIVER_ID).build());
                }
                if (isEnabled(MSSQLServer.DB_TYPE)) {
                    databases.add(MSSQLServerDatabase
                        .builder(MSSQLServerDBSQLDialect.ID, MSSQLServerDriverLocator.DRIVER_ID).build());
                    databases.add(MSSQLServerDatabase
                        .builder(MSSQLServerDBSQLDialect.ID, MSSQLServerOfficialDriverLocator.DRIVER_ID)
                        .withProprietaryDriver().build());
                }
                if (isEnabled(Db2.DB_TYPE)) {
                    databases.add(DB2Database.builder(Db2DBSQLDialect.ID, DB2DriverLocator.DRIVER_ID).build());
                }
            }
        } catch (final SQLException e) {
            throw new RuntimeException("Cannot initialize available databases.", e);
        }
        AVAILABLE_DATABASES = databases.toArray(new Database<?>[0]);
    }

    private static DBDriverLocator registerDriver(final DBType type,
        final Function<String[], DBDriverLocator> driverLocatorFunction) {
        final String[] driverFiles = getDriverPaths(type);
        final DBDriverLocator driverLocator = driverLocatorFunction.apply(driverFiles);
        LOGGER.info("Registering " + driverLocator.getDriverId() + ": " + driverLocator);
        return driverLocator;
    }

    private static Boolean isEnabled(final DBType type) {
        return Boolean.valueOf(DBProperties.get(DBProperties.ENABLE, type));
    }

    private static Boolean isInMemoryOnly() {
        return Boolean.valueOf(DBProperties.get(IN_MEMORY_ONLY));
    }

    private static String[] getDriverPaths(final DBType type) {
        return new String[]{DBProperties.get(DBProperties.DRIVER_PATH, type)};
    }

    private DatabaseRegistry() {
        throw new UnsupportedOperationException();
    }

}
