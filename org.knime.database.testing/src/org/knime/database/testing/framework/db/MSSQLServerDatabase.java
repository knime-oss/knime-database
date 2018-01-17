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
public final class MSSQLServerDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBProperties PROPERTIES = new DBProperties(DBType.MS_SQL_SERVER);

    public static MSSQLServerBuilder builder() {
        return new MSSQLServerBuilder();
    }

    private MSSQLServerDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, connection -> new DefaultDBValidator(connection));
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (final Statement statement = connection.createStatement()) {
            statement.execute(PROPERTIES.get(SCRIPT_RESET_DB));
        }
    }

    public static final class MSSQLServerBuilder extends AbstractRemoteBuilder<MSSQLServerBuilder, MSSQLServerDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:jtds:sqlserver://";

        private String m_database = PROPERTIES.get(DATABASE);

        @SuppressWarnings("boxing")
        private MSSQLServerBuilder() {
            super(DBType.MS_SQL_SERVER, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST), Integer.valueOf(PROPERTIES.get(PORT)));
        }

        public MSSQLServerBuilder withDatabase(final String database) {
            Objects.requireNonNull(database);
            m_database = database;
            return this;
        }

        @Override
        public MSSQLServerDatabase build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
            final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_database;
            return new MSSQLServerDatabase(new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_initialScript));
        }

    }

}
