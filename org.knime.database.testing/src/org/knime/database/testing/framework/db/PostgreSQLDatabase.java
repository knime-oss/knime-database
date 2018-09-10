package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.postgres.dialect.PostgreSQLDBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 * PostgreSQL database wrapper class.
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public final class PostgreSQLDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBType DB_TYPE = Postgres.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    public static PostgreSQLBuilder builder() {
        return builder(PostgreSQLDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    public static PostgreSQLBuilder builder(final String dialect, final String driver) {
        return new PostgreSQLBuilder(dialect, driver);
    }

    private PostgreSQLDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DefaultDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(String.format(DBProperties.get(SCRIPT_RESET_DB, getId()), getUser()));
        }
    }

    public static final class PostgreSQLBuilder extends AbstractRemoteBuilder<PostgreSQLBuilder, PostgreSQLDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:postgresql://";

        private String m_database;

        private PostgreSQLBuilder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);

            withDatabase(DBProperties.get(DATABASE, getId()));
        }

        public PostgreSQLBuilder withDatabase(final String database) {
            m_database = Objects.requireNonNull(database, "database");
            return this;
        }

        @Override
        public PostgreSQLDatabase build() throws SQLException {
            final String url = DB_URL_PREFIX + getHost() + ":" + getPort() + "/" + m_database;
            return new PostgreSQLDatabase(
                new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties(), getInitialScript()));
        }

    }

}
