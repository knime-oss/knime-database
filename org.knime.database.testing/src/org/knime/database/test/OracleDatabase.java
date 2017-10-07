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
public class OracleDatabase extends AbstractDatabase<OracleDBValidator> {

	private static final DBProperties PROPERTIES = new DBProperties(DBType.ORACLE);

	public static OracleBuilder builder() {
		return new OracleBuilder();
	}

	private OracleDatabase(final DBType dbType, final String url, final Properties jdbcProperties,
			final OracleDBValidator dbValidator) {
		super(dbType, url, jdbcProperties, dbValidator);
	}

	@Override
	protected void cleanDatabase() throws SQLException {
		try (final Statement statement = getValidator().getConnection().createStatement()) {
			statement.execute(PROPERTIES.get(RESET_SQL));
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
			final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_sid;
			final Connection validatorConnection = createConnection(m_dbType, url, m_jdbcProperties);
			final OracleDBValidator dbValidator = new OracleDBValidator(validatorConnection);
			return new OracleDatabase(m_dbType, url, m_jdbcProperties, dbValidator);
		}

	}

}
