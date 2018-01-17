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
import org.knime.database.testing.framework.validator.OracleDBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public final class OracleDatabase extends AbstractDatabase<OracleDBValidator> {

    private static final DBProperties PROPERTIES = new DBProperties(DBType.ORACLE);

    public static OracleBuilder builder() {
        return new OracleBuilder();
    }

    private OracleDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, connection -> new OracleDBValidator(connection));
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (final Statement statement = connection.createStatement()) {
            statement.execute(PROPERTIES.get(SCRIPT_RESET_DB));
        }
    }

    public static final class OracleBuilder extends AbstractRemoteBuilder<OracleBuilder, OracleDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:oracle:thin:@";

        private String m_sid = PROPERTIES.get(DATABASE);

        @SuppressWarnings("boxing")
        private OracleBuilder() {
            super(DBType.ORACLE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST), Integer.valueOf(PROPERTIES.get(PORT)));
        }

        public OracleBuilder withSID(final String sid) {
            Objects.requireNonNull(sid);
            m_sid = sid;
            return this;
        }

        @Override
        public OracleDatabase build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
            final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_sid;
            return new OracleDatabase(new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_initialScript));
        }

    }

}
