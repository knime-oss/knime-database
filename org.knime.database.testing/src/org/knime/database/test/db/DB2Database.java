package org.knime.database.test.db;

import static org.knime.database.test.DBProperties.DATABASE;
import static org.knime.database.test.DBProperties.HOST;
import static org.knime.database.test.DBProperties.PASSWORD;
import static org.knime.database.test.DBProperties.PORT;
import static org.knime.database.test.DBProperties.SCRIPT_RESET_DB;
import static org.knime.database.test.DBProperties.USER;

import java.sql.Connection;
import java.sql.ResultSet;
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
public class DB2Database extends AbstractDatabase<DefaultDBValidator> {

	private static final DBProperties PROPERTIES = new DBProperties(DBType.IBM_DB2);

	public static DB2Builder builder() {
		return new DB2Builder();
	}

	private DB2Database(final DatabaseVO databaseVO) throws SQLException {
		super(databaseVO, connection -> new DefaultDBValidator(connection));
	}

	@Override
	protected void cleanDatabase(final Connection connection) throws SQLException {
		try (final Statement statement = connection.createStatement();
				final ResultSet rs = statement.executeQuery(String.format(PROPERTIES.get(SCRIPT_RESET_DB), getUser()));
				final Statement cleanStatement = connection.createStatement()) {
			while (rs.next()) {
				cleanStatement.execute(rs.getString(1));
			}
		}
	}

	public static class DB2Builder extends AbstractRemoteBuilder<DB2Builder, DB2Database> {

		private static final String DB_URL_PREFIX = "jdbc:db2://";

		private String m_database = PROPERTIES.get(DATABASE);

		@SuppressWarnings("boxing")
		private DB2Builder() {
			super(DBType.IBM_DB2, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST),
					Integer.valueOf(PROPERTIES.get(PORT)));
		}

		public DB2Builder withDatabase(final String database) {
			Objects.requireNonNull(database);
			m_database = database;
			return this;
		}

		@Override
		@SuppressWarnings("resource")
		public DB2Database build() throws SQLException {
			final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
			final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_database;
			return new DB2Database(new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_hasConnectionPool,
					m_connectionPoolSize, m_initialScript));
		}

	}

}
