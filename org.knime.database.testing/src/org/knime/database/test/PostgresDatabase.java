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
public class PostgresDatabase extends AbstractDatabase<DefaultDBValidator> {

	private static final DBProperties PROPERTIES = new DBProperties(DBType.POSTGRES);

	public static PostgresBuilder builder() {
		return new PostgresBuilder();
	}

	private PostgresDatabase(final DBType dbType, final String url, final Properties jdbcProperties,
			final DefaultDBValidator dbValidator) {
		super(dbType, url, jdbcProperties, dbValidator);
	}

	@Override
	protected void cleanDatabase() throws SQLException {
		try (final Statement statement = getValidator().getConnection().createStatement()) {
			statement.execute(String.format(PROPERTIES.get(RESET_SQL), getUser()));
		}
	}

	public static class PostgresBuilder extends AbstractRemoteBuilder<PostgresBuilder, PostgresDatabase> {

		private static final String DB_URL_PREFIX = "jdbc:postgresql://";

		private String m_database = PROPERTIES.get(DATABASE);

		@SuppressWarnings("boxing")
		private PostgresBuilder() {
			super(DBType.POSTGRES, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST),
					Integer.valueOf(PROPERTIES.get(PORT)));
		}

		public PostgresBuilder withDatabase(final String database) {
			Objects.requireNonNull(database);
			m_database = database;
			return this;
		}

		@Override
		@SuppressWarnings("resource")
		public PostgresDatabase build() throws SQLException {
			final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_database;
			final Connection validatorConnection = createConnection(m_dbType, url, m_jdbcProperties);
			final DefaultDBValidator dbValidator = new DefaultDBValidator(validatorConnection);
			return new PostgresDatabase(m_dbType, url, m_jdbcProperties, dbValidator);
		}

	}

}
