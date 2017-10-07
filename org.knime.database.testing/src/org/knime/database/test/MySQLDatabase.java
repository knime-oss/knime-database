package org.knime.database.test;

import static org.knime.database.test.DBProperties.DATABASE;
import static org.knime.database.test.DBProperties.HOST;
import static org.knime.database.test.DBProperties.PASSWORD;
import static org.knime.database.test.DBProperties.PORT;
import static org.knime.database.test.DBProperties.RESET_SQL;
import static org.knime.database.test.DBProperties.USER;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.Properties;

import org.knime.database.api.DBType;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class MySQLDatabase extends AbstractDatabase<DefaultDBValidator> {

	private static final DBProperties PROPERTIES = new DBProperties(DBType.MY_SQL);

	public static MySqlBuilder builder() {
		return new MySqlBuilder();
	}

	private MySQLDatabase(final DBType dbType, final String url, final Properties jdbcProperties,
			final DefaultDBValidator dbValidator) {
		super(dbType, url, jdbcProperties, dbValidator);
	}

	@Override
	protected void cleanDatabase() throws SQLException {
		try (final Statement statement = getValidator().getConnection().createStatement()) {
			statement.execute(PROPERTIES.get(RESET_SQL));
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
			final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_database;
			final Connection validatorConnection = createConnection(m_dbType, url, m_jdbcProperties);
			final DefaultDBValidator dbValidator = new DefaultDBValidator(validatorConnection);
			return new MySQLDatabase(m_dbType, url, m_jdbcProperties, dbValidator);
		}

	}

}
