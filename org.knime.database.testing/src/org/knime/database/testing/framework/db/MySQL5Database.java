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
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;
import org.knime.database.testing.framework.validator.MySQLDBValidator;

/**
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public final class MySQL5Database extends AbstractDatabase<DefaultDBValidator> {

    private static final DBProperties PROPERTIES = new DBProperties(MySQL.DB_TYPE);

    public static MySQLBuilder builder() {
        return new MySQLBuilder();
    }

    private MySQL5Database(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, MySQLDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(PROPERTIES.get(SCRIPT_RESET_DB));
        }
    }

    public static final class MySQLBuilder extends AbstractRemoteBuilder<MySQLBuilder, MySQL5Database> {

        private static final String DB_URL_PREFIX = "jdbc:mysql://";

        private String m_database = PROPERTIES.get(DATABASE);

        private MySQLBuilder() {
            super(MySQL.DB_TYPE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST),
                Integer.parseInt(PROPERTIES.get(PORT)));
            withJdbcProperty("useSSL", "false");
            withJdbcProperty("allowMultiQueries", "true");
        }

        public MySQLBuilder withDatabase(final String database) {
            Objects.requireNonNull(database);
            m_database = database;
            return this;
        }

        @Override
        public MySQL5Database build() throws SQLException {
            final String driverName = "MySQL 5 driver";
            final DBDriverWrapper driver =
                Objects.requireNonNull(DRIVER_REGISTRY.getDriver(driverName).get(), "Can't find the " + driverName);
            final String url = DB_URL_PREFIX + getHost() + ":" + getPort() + "/" + m_database;
            return new MySQL5Database(
                new DatabaseVO(getDbType(), driver, url, getJdbcProperties(), getInitialScript()));
        }

    }

}
