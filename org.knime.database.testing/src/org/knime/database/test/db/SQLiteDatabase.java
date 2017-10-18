package org.knime.database.test.db;

import static org.knime.database.test.DBProperties.PASSWORD;
import static org.knime.database.test.DBProperties.SCRIPT_RESET_DB;
import static org.knime.database.test.DBProperties.USER;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.database.api.DBType;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.test.DBProperties;
import org.knime.database.test.db.AbstractDatabase.DatabaseVO;
import org.knime.database.test.validator.DefaultDBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class SQLiteDatabase extends AbstractDatabase<DefaultDBValidator> {

	private static final DBProperties PROPERTIES = new DBProperties(DBType.SQL_LITE);

	public static SQLiteBuilder builder() {
		return new SQLiteBuilder();
	}

	private SQLiteDatabase(final DatabaseVO databaseVO) throws SQLException {
		super(databaseVO, connection -> new DefaultDBValidator(connection));
	}

	@Override
	protected void cleanDatabase(final Connection connection) throws SQLException {
		try (final Statement statement = connection.createStatement()) {
			statement.execute(PROPERTIES.get(SCRIPT_RESET_DB));
		}
	}

	public static class SQLiteBuilder extends AbstractBuilder<SQLiteBuilder, SQLiteDatabase> {

		//private static final String DB_URL_PREFIX = "jdbc:sqlite:file:memdb1?mode=memory&cache=shared";
		private static final String DB_URL_PREFIX = "jdbc:sqlite::memory:";

		private SQLiteBuilder() {
			super(DBType.SQL_LITE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD));
		}

		@Override
		@SuppressWarnings("resource")
		public SQLiteDatabase build() throws SQLException {
			final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
			final String url = DB_URL_PREFIX;
			return new SQLiteDatabase(
					new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_hasConnectionPool, m_connectionPoolSize, m_initialScript));
		}

	}

}
