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
import org.knime.database.test.validator.DefaultDBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class MySQLDatabase extends AbstractDatabase<DefaultDBValidator> {

	private static final DBProperties PROPERTIES = new DBProperties(DBType.MY_SQL);

	public static MySqlBuilder builder() {
		return new MySqlBuilder();
	}

	private MySQLDatabase(final DatabaseVO databaseVO) throws SQLException {
		super(databaseVO, connection -> new DefaultDBValidator(connection));
	}

	@Override
	protected void cleanDatabase(final Connection connection) throws SQLException {
		try (final Statement statement = connection.createStatement()) {
			statement.execute(PROPERTIES.get(SCRIPT_RESET_DB));
		}
	}

	public static class MySqlBuilder extends AbstractRemoteBuilder<MySqlBuilder, MySQLDatabase> {

		private static final String DB_URL_PREFIX = "jdbc:mysql://";

		private String m_database = PROPERTIES.get(DATABASE);

		@SuppressWarnings("boxing")
		private MySqlBuilder() {
			super(DBType.MY_SQL, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST),
					Integer.valueOf(PROPERTIES.get(PORT)));
			withJdbcProperty("useSSL", "false");
			withJdbcProperty("allowMultiQueries", "true");
		}

		public MySqlBuilder withDatabase(final String database) {
			Objects.requireNonNull(database);
			m_database = database;
			return this;
		}

		@Override
		@SuppressWarnings("resource")
		public MySQLDatabase build() throws SQLException {
			final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
			final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_database;
			return new MySQLDatabase(
					new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_hasConnectionPool, m_connectionPoolSize, m_initialScript));
		}

	}

}
