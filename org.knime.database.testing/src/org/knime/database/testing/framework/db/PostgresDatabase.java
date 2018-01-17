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

import org.knime.database.api.DBType;
import org.knime.database.api.agent.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public final class PostgresDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBProperties PROPERTIES = new DBProperties(DBType.POSTGRES);

    public static PostgresBuilder builder() {
        return new PostgresBuilder();
    }

    private PostgresDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, connection -> new DefaultDBValidator(connection));
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (final Statement statement = connection.createStatement()) {
            statement.execute(String.format(PROPERTIES.get(SCRIPT_RESET_DB), getUser()));
        }
    }

    public static final class PostgresBuilder extends AbstractRemoteBuilder<PostgresBuilder, PostgresDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:postgresql://";

        private String m_database = PROPERTIES.get(DATABASE);

        @SuppressWarnings("boxing")
        private PostgresBuilder() {
            super(DBType.POSTGRES, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST), Integer.valueOf(PROPERTIES.get(PORT)));
        }

        public PostgresBuilder withDatabase(final String database) {
            Objects.requireNonNull(database);
            m_database = database;
            return this;
        }

        @Override
        public PostgresDatabase build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
            final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_database;
            return new PostgresDatabase(new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_initialScript));
        }

    }

}
