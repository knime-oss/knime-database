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

package org.knime.database.testing.framework;

import static java.util.Collections.emptyList;
import static java.util.Collections.unmodifiableCollection;
import static java.util.Objects.requireNonNull;
import static org.knime.database.testing.framework.DBProperties.IN_MEMORY_ONLY;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.TestResources;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.deprecated.mysql.driver.MySQL5DriverLocator;
import org.knime.database.extension.deprecated.mysql.driver.MySQL8DriverLocator;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.testing.framework.db.H2Database.H2Builder;
import org.knime.database.testing.framework.db.H2Database.H2BuilderFactory;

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
            m_id = id;
            m_throwable = requireNonNull(throwable, "throwable");
        }

        /**
         * Gets the identifier of the database the registry was unable to initialize.
         *
         * @return a {@link Database.ID} object or <code>null</code> if its a general exception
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

    /**
     * An array of databases for integration testing.
     */
    static final Database<?>[] AVAILABLE_DATABASES;

    /**
     * {@link H2BuilderFactory}.
     */
    private static final H2BuilderFactory H2_BUILDER_FACTORY;

    private static Collection<ErrorDescription> initializationErrorDescriptions;
    static {
        final DatabaseBuilderRegistry builderRegistry = DatabaseBuilderRegistry.getInstance();
        H2_BUILDER_FACTORY = getH2Builder(builderRegistry);
        final List<Database<?>> databases = new ArrayList<>();
        final List<ErrorDescription> errorDescriptions = new ArrayList<>();
        addDatabaseIfEnabled(H2.DB_TYPE, builderRegistry, databases, errorDescriptions);
        addDatabaseIfEnabled(MSAccess.DB_TYPE, builderRegistry, databases, errorDescriptions);
        addDatabaseIfEnabled(SQLite.DB_TYPE, builderRegistry, databases, errorDescriptions);
        if (!isInMemoryOnly()) {
            addDatabaseIfEnabled(Db2.DB_TYPE, builderRegistry, databases, errorDescriptions);
            addDatabaseIfEnabled(MSSQLServer.DB_TYPE, builderRegistry, databases, errorDescriptions);
            // The addDatabaseIfEnabled method does not differentiate between
            // driver versions, so we need to check it ourself to prevent the
            // running mysql tests twice
            if (Boolean.parseBoolean(DBPropertyProvider.getInstance().get("enable", "knime.database.mysql.5.").orElse("false"))) {
                addDatabaseIfEnabled(MySQL.DB_TYPE, MySQL5DriverLocator.DRIVER_ID, builderRegistry, databases, errorDescriptions);
            }
            final boolean mysql9Enabled = Boolean.parseBoolean(DBPropertyProvider.getInstance().get("enable", "knime.database.mysql.9.").orElse("false"));
            final String mysql9DriverId = DBDriverRegistry.getInstance().getLatestDriver(MySQL.DB_TYPE).getDriverDefinition().getId();
            if (mysql9Enabled) {
                addDatabaseIfEnabled(MySQL.DB_TYPE, mysql9DriverId, builderRegistry, databases, errorDescriptions);
            }
            final boolean mysql8Enabled = Boolean.parseBoolean(DBPropertyProvider.getInstance().get("enable", "knime.database.mysql.8.").orElse("false"));
            if (mysql8Enabled) {
                addDatabaseIfEnabled(MySQL.DB_TYPE, "built-in-mysql-8.0.29", builderRegistry, databases, errorDescriptions);
            }
            final boolean mysql8DeprecatedEnabled = Boolean.parseBoolean(
                DBPropertyProvider.getInstance().get("enable", "knime.database.mysql.8.deprecated.").orElse("false"));
            if (mysql8DeprecatedEnabled) {
                addDatabaseIfEnabled(MySQL.DB_TYPE, MySQL8DriverLocator.DRIVER_ID, builderRegistry, databases, errorDescriptions);
            }
            addDatabaseIfEnabled(Oracle.DB_TYPE, builderRegistry, databases, errorDescriptions);
            // Pin postgres tests to the latest (non-deprecated) registered driver, otherwise the suite
            // would run once per driver registered for Postgres.DB_TYPE (e.g. 42.7.3 + 42.7.11).
            final String postgresLatestDriverId =
                DBDriverRegistry.getInstance().getLatestDriver(Postgres.DB_TYPE).getDriverDefinition().getId();
            addDatabaseIfEnabled(Postgres.DB_TYPE, postgresLatestDriverId, builderRegistry, databases,
                errorDescriptions);
            final Optional<DBType> optinalSnowflake =
                    DBTypeRegistry.getInstance().getRegisteredDBType(TestResources.SNOWFLAKE_DB_TYPE);
            if (optinalSnowflake.isPresent()) {
                addDatabaseIfEnabled(optinalSnowflake.get(), builderRegistry, databases, errorDescriptions);
            }
        }
        if (databases.isEmpty()) {
            errorDescriptions.add(new ErrorDescription(null,
                new IllegalStateException("No database available for testing")));
        }
        AVAILABLE_DATABASES = databases.toArray(new Database<?>[0]);
        initializationErrorDescriptions =
            errorDescriptions.isEmpty() ? emptyList() : unmodifiableCollection(errorDescriptions);
    }

    /** Gets the configured {@link H2Builder} for standard tests.
     *
     * @return the {@link H2Builder}
     */
    public static H2Builder getH2Builder() {
        return H2_BUILDER_FACTORY.get().withDBProperties(DBPropertyProvider.getInstance());
    }

    /**
     * Returns the {@link H2BuilderFactory} or throws an {@link IllegalStateException}.
     *
     * @param builderRegistry {@link DatabaseRegistry} to search for the {@link H2BuilderFactory}
     * @return the {@link H2BuilderFactory}
     */
    static H2BuilderFactory getH2Builder(final DatabaseBuilderRegistry builderRegistry) {
        final Collection<DatabaseBuilderFactory> h2Builders = builderRegistry.getBuilder(H2.DB_TYPE);
        if (h2Builders.size() != 1) {
            throw new IllegalStateException("No or too many H2BuilderFactorys found");
        }
        return (H2BuilderFactory)h2Builders.iterator().next();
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

    private static void addDatabaseIfEnabled(final DBType type, final DatabaseBuilderRegistry builderRegistry,
        final Collection<Database<?>> databases, final Collection<ErrorDescription> errorDescriptions) {
        addDatabaseIfEnabled(type, null, builderRegistry, databases, errorDescriptions);
    }

    private static void addDatabaseIfEnabled(final DBType type, final String driverID,
        final DatabaseBuilderRegistry builderRegistry, final Collection<Database<?>> databases,
        final Collection<ErrorDescription> errorDescriptions) {
        if (isEnabled(type)) {
            requireNonNull(type, "type");
            requireNonNull(builderRegistry, "builderRegistry");
            requireNonNull(databases, "databases");
            requireNonNull(errorDescriptions, "errorDescriptions");
            LOGGER.infoWithFormat("%s is enabled.", type.getName());
            final Collection<DatabaseBuilderFactory> builders = builderRegistry.getBuilder(type);
            if (builders.isEmpty()) {
                errorDescriptions.add(new ErrorDescription(Database.id(type, "unknown", "unknown"),
                    new IllegalArgumentException("DatabaseBuilderFactory not available")));
            }
            //add only the databases that match the driver id if given
            builders.stream().filter(b -> driverID == null || driverID.equals(b.getID().getDriver())).forEach(b -> {
                try {
                    databases.add(b.get().withDBProperties(DBPropertyProvider.getInstance()).build());
                } catch (final Throwable throwable) {
                    errorDescriptions.add(new ErrorDescription(b.getID(), throwable));
                }
            });
        }
    }

    private static boolean isEnabled(final DBType type) {
        return Boolean.parseBoolean(DBPropertyProvider.getInstance().get(DBProperties.ENABLE, type));
    }

    private static boolean isInMemoryOnly() {
        return Boolean.parseBoolean(DBPropertyProvider.getInstance().get(IN_MEMORY_ONLY));
    }

    private DatabaseRegistry() {
        throw new UnsupportedOperationException();
    }

}
