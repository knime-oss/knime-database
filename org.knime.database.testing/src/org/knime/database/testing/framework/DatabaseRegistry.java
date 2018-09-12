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
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.db2.dialect.Db2DBSQLDialect;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.h2.dialect.H2DBSQLDialect;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mssql.dialect.MSSQLServerDBSQLDialect;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.mysql.dialect.MySQLDBSQLDialect;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.oracle.dialect.OracleDBSQLDialect;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.postgres.dialect.PostgreSQLDBSQLDialect;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.extension.sqlite.dialect.SQLiteDBSQLDialect;
import org.knime.database.testing.framework.db.DB2Database;
import org.knime.database.testing.framework.db.H2Database;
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

    // Register proprietary IBM Db2, Oracle and Microsoft SQL Server drivers.
    static {
        if (!isInMemoryOnly()) {
            final List<DBDriverLocator> driverLocators = new ArrayList<>();
            if (isEnabled(Oracle.DB_TYPE)) {
                driverLocators.add(registerDriver(Oracle.DB_TYPE,
                    (driverFiles) -> new OracleDatabase.OracleDriverLocator(driverFiles)));
            }
            if (isEnabled(Db2.DB_TYPE)) {
                driverLocators
                    .add(registerDriver(Db2.DB_TYPE, (driverFiles) -> new DB2Database.DB2DriverLocator(driverFiles)));
            }
            if (isEnabled(MSSQLServer.DB_TYPE)) {
                driverLocators.add(registerDriver(MSSQLServer.DB_TYPE,
                    (driverFiles) -> new MSSQLServerDatabase.MSSQLServerOfficialDriverLocator(driverFiles)));
            }
            DBDriverRegistry.getInstance().registerUserDrivers(driverLocators);
        }
    }

    private static Database<?>[] availableDatabases;

    /**
     * Gets array of databases for an integration testing.
     * 
     * @return an array of {@link Database} objects.
     * @throws SQLException
     */
    public static synchronized Database<?>[] getAvailableDatabases() throws SQLException {
        if (availableDatabases != null) {
            return availableDatabases;
        }

        final List<Database<?>> databases = new ArrayList<>();
        if (isEnabled(H2.DB_TYPE)) {
            databases.add(H2Database.builder(H2DBSQLDialect.ID, "H2").build());
        }
        if (isEnabled(SQLite.DB_TYPE)) {
            databases.add(SQLiteDatabase.builder(SQLiteDBSQLDialect.ID, "SQLite").build());
        }
        if (!isInMemoryOnly()) {
            if (isEnabled(MySQL.DB_TYPE)) {
                databases.add(MySQLDatabase.builder(MySQLDBSQLDialect.ID, "MySQL 5").build());
                databases.add(MySQLDatabase.builder(MySQLDBSQLDialect.ID, "MySQL 8").build());
            }
            if (isEnabled(Postgres.DB_TYPE)) {
                databases.add(PostgreSQLDatabase.builder(PostgreSQLDBSQLDialect.ID, "PostgreSQL").build());
            }
            if (isEnabled(Oracle.DB_TYPE)) {
                databases.add(OracleDatabase.builder(OracleDBSQLDialect.ID, "Oracle ojdbc7").build());
            }
            if (isEnabled(MSSQLServer.DB_TYPE)) {
                databases.add(
                    MSSQLServerDatabase.builder(MSSQLServerDBSQLDialect.ID, "jTDS for Microsoft SQL Server").build());

                //TODO: Fix two broken tests in the DefaultParametrizedReaderTest.java test-suite 
                //  than uncomment the database configuration below.
                /*databases.add(
                    MSSQLServerDatabase.builder(MSSQLServerDBSQLDialect.ID, "Official Driver for Microsoft SQL Server")
                        .withProprietaryDriver().build());*/
            }
            if (isEnabled(Db2.DB_TYPE)) {
                databases.add(DB2Database.builder(Db2DBSQLDialect.ID, "IBM Db2").build());
            }
        }
        availableDatabases = databases.toArray(new Database<?>[0]);

        return availableDatabases;
    }

    private static DBDriverLocator registerDriver(final DBType type,
        final Function<String[], DBDriverLocator> driverLocatorFunction) {
        final String[] driverFiles = getDriverPaths(type);
        final DBDriverLocator driverLocator = driverLocatorFunction.apply(driverFiles);
        LOGGER.info("Registering " + driverLocator.getDriverId() + ": " + driverLocator.toString());
        return driverLocator;
    }

    private static Boolean isEnabled(final DBType dbType) {
        return Boolean.valueOf(DBProperties.get(DBProperties.ENABLE, dbType));
    }

    private static Boolean isInMemoryOnly() {
        return Boolean.valueOf(DBProperties.get(IN_MEMORY_ONLY));
    }

    private static String[] getDriverPaths(final DBType dbType) {
        return new String[]{DBProperties.get(DBProperties.DRIVER_PATH, dbType)};
    }

    private DatabaseRegistry() {
        throw new UnsupportedOperationException();
    }

}
