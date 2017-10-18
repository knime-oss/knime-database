package org.knime.database.test.db;

import static org.knime.database.test.DBProperties.DATABASE;
import static org.knime.database.test.DBProperties.HOST;
import static org.knime.database.test.DBProperties.PASSWORD;
import static org.knime.database.test.DBProperties.PORT;
import static org.knime.database.test.DBProperties.SCRIPT_RESET_DB;
import static org.knime.database.test.DBProperties.USER;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.database.api.DBType;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.test.DBProperties;
import org.knime.database.test.db.AbstractDatabase.DatabaseVO;
import org.knime.database.test.validator.OracleDBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class OracleDatabase extends AbstractDatabase<OracleDBValidator> {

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

	public static class OracleBuilder extends AbstractRemoteBuilder<OracleBuilder, OracleDatabase> {

		private static final String DB_URL_PREFIX = "jdbc:oracle:thin:@";

		private String m_sid = PROPERTIES.get(DATABASE);

		@SuppressWarnings("boxing")
		private OracleBuilder() {
			super(DBType.ORACLE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST),
					Integer.valueOf(PROPERTIES.get(PORT)));
		}

		public OracleBuilder withSID(final String sid) {
			Objects.requireNonNull(sid);
			m_sid = sid;
			return this;
		}

		@Override
		@SuppressWarnings("resource")
		public OracleDatabase build() throws SQLException {
			final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
			final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_sid;
			return new OracleDatabase(new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_hasConnectionPool,
					m_connectionPoolSize, m_initialScript));
		}

	}

}
