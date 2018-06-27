package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.HOST;
import static org.knime.database.testing.framework.DBProperties.PASSWORD;
import static org.knime.database.testing.framework.DBProperties.PORT;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;
import static org.knime.database.testing.framework.DBProperties.USER;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public final class PostgreSQLDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBProperties PROPERTIES = new DBProperties(Postgres.DB_TYPE);

    public static PostgreSQLBuilder builder() {
        return new PostgreSQLBuilder();
    }

    private PostgreSQLDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DefaultDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(String.format(PROPERTIES.get(SCRIPT_RESET_DB), getUser()));
        }
    }

    public static final class PostgreSQLBuilder extends AbstractRemoteBuilder<PostgreSQLBuilder, PostgreSQLDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:postgresql://";

        private String m_database = PROPERTIES.get(DATABASE);

        @SuppressWarnings("boxing")
        private PostgreSQLBuilder() {
            super(Postgres.DB_TYPE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST), Integer.parseInt(PROPERTIES.get(PORT)));
        }

        public PostgreSQLBuilder withDatabase(final String database) {
            Objects.requireNonNull(database);
            m_database = database;
            return this;
        }

        @Override
        public PostgreSQLDatabase build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(getDbType());
            final String url = DB_URL_PREFIX + getHost() + ":" + getPort() + "/" + m_database;
            return new PostgreSQLDatabase(new DatabaseVO(getDbType(), driver, url, getJdbcProperties(), getInitialScript()));
        }

    }

}
