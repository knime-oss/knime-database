package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.mysql.dialect.MySQLDBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;
import org.knime.database.testing.framework.validator.MySQLDBValidator;

/**
 * MySQL database wrapper class.
 *
 * @author Viktor Buria
 */
public final class MySQLDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBType DB_TYPE = MySQL.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    /**
     * Creates a MySQL database builder object.
     * 
     * @return the {@link MySQLBuilder} object
     */
    public static MySQLBuilder builder() {
        return builder(MySQLDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    /**
     * Creates a MySQL database builder object with predefined dialect and driver.
     * 
     * @param dialect the database dialect
     * @param driver the database driver ID
     * @return the {@link MySQLBuilder} object
     */
    public static MySQLBuilder builder(final String dialect, final String driver) {
        return new MySQLBuilder(dialect, driver);
    }

    private MySQLDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, MySQLDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(DBProperties.get(SCRIPT_RESET_DB, getId()));
        }
    }

    /**
     * Builder for the MySQL database object.
     * 
     * @author Viktor Buria
     */
    public static final class MySQLBuilder
        extends AbstractRemoteBuilder<MySQLBuilder, MySQLDatabase, DefaultDBValidator> {

        private static final String DB_URL_PREFIX = "jdbc:mysql://";

        private String m_database;

        private MySQLBuilder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);

            withDatabase(DBProperties.get(DATABASE, getId()));

            withJdbcProperty("useSSL", "false");
            withJdbcProperty("allowPublicKeyRetrieval", "true");
            withJdbcProperty("allowMultiQueries", "true");
        }

        /**
         * Sets a database name.
         * 
         * @param database the database name
         * @return self
         */
        public MySQLBuilder withDatabase(final String database) {
            m_database = Objects.requireNonNull(database, "database");
            return this;
        }

        @Override
        public MySQLDatabase build() throws SQLException {
            final String url = DB_URL_PREFIX + getHost() + ":" + getPort() + "/" + m_database;
            return new MySQLDatabase(new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties()));
        }

    }

}
