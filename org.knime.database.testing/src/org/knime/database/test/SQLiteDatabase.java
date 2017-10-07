package org.knime.database.test;

import static org.knime.database.test.DBProperties.PASSWORD;
import static org.knime.database.test.DBProperties.RESET_SQL;
import static org.knime.database.test.DBProperties.USER;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

import org.knime.database.api.DBType;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class SQLiteDatabase extends AbstractDatabase<DefaultDBValidator> {

	private static final DBProperties PROPERTIES = new DBProperties(DBType.SQL_LITE);

	public static SQLiteBuilder builder() {
		return new SQLiteBuilder();
	}

	private SQLiteDatabase(final DBType dbType, final String url, final Properties jdbcProperties,
			final DefaultDBValidator dbValidator) {
		super(dbType, url, jdbcProperties, dbValidator);
	}

	@Override
	protected void cleanDatabase() throws SQLException {
		try (final Statement statement = getValidator().getConnection().createStatement()) {
			statement.execute(PROPERTIES.get(RESET_SQL));
		}
	}

	public static class SQLiteBuilder extends AbstractBuilder<SQLiteBuilder, SQLiteDatabase> {

		private static final String DB_URL_PREFIX = "jdbc:sqlite::memory:";

		private SQLiteBuilder() {
			super(DBType.SQL_LITE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD));
		}

		@Override
		@SuppressWarnings("resource")
		public SQLiteDatabase build() throws SQLException {
			final String url = DB_URL_PREFIX;
			final Connection validatorConnection = createConnection(m_dbType, url, m_jdbcProperties);
			final DefaultDBValidator dbValidator = new DefaultDBValidator(validatorConnection);
			return new SQLiteDatabase(m_dbType, url, m_jdbcProperties, dbValidator);
		}

	}

}
