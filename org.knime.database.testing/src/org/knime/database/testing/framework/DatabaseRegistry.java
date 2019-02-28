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
import org.knime.database.testing.framework.db.OracleDatabase.OracleTestDriverLocator;
import org.knime.database.testing.framework.db.PostgreSQLDatabase;
import org.knime.database.testing.framework.db.SQLiteDatabase;

/**
 * Helper class to handle databases for an integration testing needs.
 *
 * @author Viktor Buria
 */
public final class DatabaseRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseRegistry.class);

    // Register proprietary drivers.
    static {
        LOGGER.info("In memory flag:" + isInMemoryOnly());
        if (!isInMemoryOnly()) {
            final List<DBDriverLocator> driverLocators = new ArrayList<>();
            if (isEnabled(Oracle.DB_TYPE)) {
                driverLocators.add(registerDriver(Oracle.DB_TYPE, OracleTestDriverLocator::new));
            }
            if (isEnabled(Db2.DB_TYPE)) {
                driverLocators.add(registerDriver(Db2.DB_TYPE, DB2DriverLocator::new));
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
                LOGGER.info("H2 enabled");
                databases.add(H2Database.builder(H2DBSQLDialect.ID, H2DriverLocator.DRIVER_ID).build());
            }
            if (isEnabled(SQLite.DB_TYPE)) {
                LOGGER.info("SQLite enabled");
                databases.add(SQLiteDatabase.builder(SQLiteDBSQLDialect.ID, SQLiteDriverLocator.DRIVER_ID).build());
            }
            if (isEnabled(MSAccess.DB_TYPE)) {
                LOGGER.info("Access enabled");
                databases.add(MSAccessDatabase.builder(MSAccessDBSQLDialect.ID, MSAccessDriverLocator.DRIVER_ID).build());
            }
            if (!isInMemoryOnly()) {
                if (isEnabled(MySQL.DB_TYPE)) {
                    LOGGER.info("MySQL enabled");
                    databases.add(MySQLDatabase.builder(MySQLDBSQLDialect.ID, MySQL5DriverLocator.DRIVER_ID).build());
                    databases.add(MySQLDatabase.builder(MySQLDBSQLDialect.ID, MySQL8DriverLocator.DRIVER_ID).build());
                }
                if (isEnabled(Postgres.DB_TYPE)) {
                    LOGGER.info("Postgres enabled");
                    databases.add(PostgreSQLDatabase.builder(PostgreSQLDBSQLDialect.ID,
                        PostgresDriverLocator.DRIVER_ID).build());
                }
                if (isEnabled(Oracle.DB_TYPE)) {
                    LOGGER.info("Oracle enabled");
                    databases.add(OracleDatabase.builder(OracleDBSQLDialect.ID,
                        OracleTestDriverLocator.DRIVER_ID).build());
                }
                if (isEnabled(MSSQLServer.DB_TYPE)) {
                    LOGGER.info("MS SQL enabled");
                    databases.add(MSSQLServerDatabase
                        .builder(MSSQLServerDBSQLDialect.ID, MSSQLServerDriverLocator.DRIVER_ID).build());
                    databases.add(MSSQLServerDatabase
                        .builder(MSSQLServerDBSQLDialect.ID, MSSQLServerOfficialDriverLocator.DRIVER_ID)
                        .withProprietaryDriver().build());
                }
                if (isEnabled(Db2.DB_TYPE)) {
                    LOGGER.info("DB2 enabled");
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
