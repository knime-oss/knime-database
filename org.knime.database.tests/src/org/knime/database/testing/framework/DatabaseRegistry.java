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

import static java.util.Collections.emptyList;
import static java.util.Collections.singleton;
import static java.util.Collections.unmodifiableCollection;
import static java.util.Objects.requireNonNull;
import static org.knime.database.testing.framework.DBProperties.IN_MEMORY_ONLY;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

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
import org.knime.database.extensions.oracle.driver.OracleDriverLocator;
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
import org.knime.database.util.ThrowingBiFunction;

/**
 * Helper class to handle databases for an integration testing needs.
 *
 * @author Viktor Buria
 */
public final class DatabaseRegistry {

    /**
     * A description of a {@link DatabaseRegistry} initialization error.
     *
     * @author Noemi Balassa
     */
    public static class ErrorDescription {
        private final Database.ID m_id;

        private final Throwable m_throwable;

        /**
         * Constructs an {@link ErrorDescription} object.
         *
         * @param id the identifier of the database the registry was unable to initialize.
         * @param throwable the {@link Throwable} that describes the error.
         */
        ErrorDescription(final Database.ID id, final Throwable throwable) {
            m_id = requireNonNull(id, "id");
            m_throwable = requireNonNull(throwable, "throwable");
        }

        /**
         * Gets the identifier of the database the registry was unable to initialize.
         *
         * @return a {@link Database.ID} object.
         */
        public Database.ID getDatabaseId() {
            return m_id;
        }

        /**
         * Gets the {@link Throwable} that describes the error.
         *
         * @return a {@link Throwable} object.
         */
        public Throwable getThrowable() {
            return m_throwable;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseRegistry.class);

    // Register proprietary drivers.
    static {
        LOGGER.info("In memory flag:" + isInMemoryOnly());
        if (!isInMemoryOnly()) {
            final List<DBDriverLocator> driverLocators = new ArrayList<>();
            if (isEnabled(Db2.DB_TYPE)) {
                driverLocators.add(registerDriver(Db2.DB_TYPE, DB2DriverLocator::new));
            }
            DBDriverRegistry.getInstance().registerUserDrivers(driverLocators);
        }
    }

    /**
     * An array of databases for integration testing.
     */
    static final Database<?>[] AVAILABLE_DATABASES;

    private static Collection<ErrorDescription> initializationErrorDescriptions;
    static {
        final List<Database<?>> databases = new ArrayList<>();
        final List<ErrorDescription> errorDescriptions = new ArrayList<>();
        addDatabaseIfEnabled(H2.DB_TYPE, H2DBSQLDialect.ID, H2DriverLocator.DRIVER_ID,
            (dialect, driver) -> H2Database.builder(dialect, driver).build(), databases, errorDescriptions);
        addDatabaseIfEnabled(SQLite.DB_TYPE, SQLiteDBSQLDialect.ID, SQLiteDriverLocator.DRIVER_ID,
            (dialect, driver) -> SQLiteDatabase.builder(dialect, driver).build(), databases, errorDescriptions);
        addDatabaseIfEnabled(MSAccess.DB_TYPE, MSAccessDBSQLDialect.ID, MSAccessDriverLocator.DRIVER_ID,
            (dialect, driver) -> MSAccessDatabase.builder(dialect, driver).build(), databases, errorDescriptions);
        if (!isInMemoryOnly()) {
            // The addDatabaseIfEnabled method does not differentiate between
            // driver versions, so we need to check it ourself to prevent the
            // running mysql tests twice
            if (Boolean.parseBoolean(DBProperties.get("enable", "knime.database.mysql.5").orElse("false"))) {
                addDatabaseIfEnabled(MySQL.DB_TYPE, MySQLDBSQLDialect.ID, MySQL5DriverLocator.DRIVER_ID,
                    (dialect, driver) -> MySQLDatabase.builder(dialect, driver).build(), databases, errorDescriptions);
            }
            if (Boolean.parseBoolean(DBProperties.get("enable", "knime.database.mysql.8").orElse("false"))) {
                addDatabaseIfEnabled(MySQL.DB_TYPE, MySQLDBSQLDialect.ID, MySQL8DriverLocator.DRIVER_ID,
                    (dialect, driver) -> MySQLDatabase.builder(dialect, driver).build(), databases, errorDescriptions);
            }
            addDatabaseIfEnabled(Postgres.DB_TYPE, PostgreSQLDBSQLDialect.ID, PostgresDriverLocator.DRIVER_ID,
                (dialect, driver) -> PostgreSQLDatabase.builder(dialect, driver).build(), databases, errorDescriptions);
            addDatabaseIfEnabled(Oracle.DB_TYPE, OracleDBSQLDialect.ID, OracleDriverLocator.DRIVER_ID,
                (dialect, driver) -> OracleDatabase.builder(dialect, driver).build(), databases, errorDescriptions);
            addDatabaseIfEnabled(MSSQLServer.DB_TYPE, MSSQLServerDBSQLDialect.ID, MSSQLServerDriverLocator.DRIVER_ID,
                (dialect, driver) -> MSSQLServerDatabase.builder(dialect, driver).build(), databases,
                errorDescriptions);
            addDatabaseIfEnabled(MSSQLServer.DB_TYPE, MSSQLServerDBSQLDialect.ID,
                MSSQLServerOfficialDriverLocator.DRIVER_ID,
                (dialect, driver) -> MSSQLServerDatabase.builder(dialect, driver).withProprietaryDriver().build(),
                databases, errorDescriptions);
            addDatabaseIfEnabled(Db2.DB_TYPE, Db2DBSQLDialect.ID, DB2DriverLocator.DRIVER_ID,
                (dialect, driver) -> DB2Database.builder(dialect, driver).build(), databases, errorDescriptions);
        }
        AVAILABLE_DATABASES = databases.toArray(new Database<?>[0]);
        initializationErrorDescriptions =
            errorDescriptions.isEmpty() ? emptyList() : unmodifiableCollection(errorDescriptions);
    }

    /**
     * Gets the first available database found of the given database type.
     *
     * @param type the type of the database to get.
     * @return an {@link Optional} describing the database, or an empty {@link Optional} if there is no available
     *         database of the given type.
     */
    public static Optional<Database<?>> getFirstAvailableDatabaseOf(final DBType type) {
        requireNonNull(type, "type");
        return Stream.of(AVAILABLE_DATABASES).filter(database -> type.equals(database.getId().getType())).findFirst();
    }

    /**
     * Gets the first available database found of the given database type and driver.
     *
     * @param type the type of the database to get.
     * @param driver the driver ID of the database to get.
     * @return an {@link Optional} describing the database, or an empty {@link Optional} if there is no available
     *         database of the given type and driver.
     */
    public static Optional<Database<?>> getFirstAvailableDatabaseOf(final DBType type, final String driver) {
        requireNonNull(type, "type");
        requireNonNull(driver, "driver");
        return Stream.of(AVAILABLE_DATABASES).filter(database -> {
            final Database.ID id = database.getId();
            return type.equals(id.getType()) && driver.equals(id.getDriver());
        }).findFirst();
    }

    /**
     * Gets the description of the errors that occurred during the initialization of the {@link DatabaseRegistry} class.
     *
     * @return a collection of {@link ErrorDescription} objects, which is empty if no error occurred.
     * @throws UnsupportedOperationException if this method is called more than once.
     */
    public static Collection<ErrorDescription> getInitializationErrorDescriptions() {
        final Collection<ErrorDescription> errorDescriptions = initializationErrorDescriptions;
        if (errorDescriptions == null) {
            throw new UnsupportedOperationException("The initialization error descriptions can be obtained only once.");
        }
        initializationErrorDescriptions = null;
        return errorDescriptions;
    }

    private static void addDatabaseIfEnabled(final DBType type, final String dialect, final String driver,
        final ThrowingBiFunction<String, String, Database<?>, SQLException> databaseFunction,
        final Collection<Database<?>> databases, final Collection<ErrorDescription> errorDescriptions) {
        if (isEnabled(type)) {
            requireNonNull(type, "type");
            requireNonNull(dialect, "dialect");
            requireNonNull(driver, "driver");
            requireNonNull(databaseFunction, "databaseFunction");
            requireNonNull(databases, "databases");
            requireNonNull(errorDescriptions, "errorDescriptions");
            LOGGER.infoWithFormat("%s is enabled.", type.getName());
            try {
                databases.add(databaseFunction.apply(dialect, driver));
            } catch (final Throwable throwable) {
                errorDescriptions.add(new ErrorDescription(Database.id(type, dialect, driver), throwable));
            }
        }
    }

    private static DBDriverLocator registerDriver(final DBType type,
        final Function<Collection<String>, DBDriverLocator> driverLocatorFunction) {
        final DBDriverLocator driverLocator = driverLocatorFunction.apply(getDriverPaths(type));
        LOGGER.info("Registering " + driverLocator.getDriverId() + ": " + driverLocator);
        return driverLocator;
    }

    private static boolean isEnabled(final DBType type) {
        return Boolean.parseBoolean(DBProperties.get(DBProperties.ENABLE, type));
    }

    private static boolean isInMemoryOnly() {
        return Boolean.parseBoolean(DBProperties.get(IN_MEMORY_ONLY));
    }

    private static Collection<String> getDriverPaths(final DBType type) {
        return singleton(DBProperties.get(DBProperties.DRIVER_PATH, type));
    }

    private DatabaseRegistry() {
        throw new UnsupportedOperationException();
    }

}
