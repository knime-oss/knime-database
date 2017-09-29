package org.knime.database.test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;

/**
 *
 *
 * @author Viktor Buria, KNIME.com
 */
public class DerbyDatabase extends AbstractDatabase<DefaultDBValidator> {

	public static final String DRIVER = "org.apache.derby.jdbc.EmbeddedDriver";

	public static DerbyBuilder builder() {
		return new DerbyBuilder("sa", "", true);
	}

	private DerbyDatabase(final String url, final String user, final String password, final boolean autoCommit,
			final DefaultDBValidator dbValidator, final Connection initialConnection) {
		super(url, user, password, autoCommit, dbValidator, initialConnection);
	}

	@Override
	protected void cleanDatabase() throws SQLException {
		try {
			DriverManager.getConnection(getUrl() + ";drop=true", getUser(), getPassword());
		} catch (final Exception e) {
			//DO NOTHING
		}
	}

	@Override
	public String getDriver() {
		return DRIVER;
	}

	public static class DerbyBuilder extends AbstractBuilder<DerbyBuilder, DerbyDatabase> {

		private static final String DB_URL_PREFIX = "jdbc:derby:memory:";

		private String m_name = "test";

		private String m_initialScript;

		private DerbyBuilder(final String user, final String password, final boolean autoCommit) {
			super(user, password, autoCommit);
			withProperty("create", "true");
		}

		@Override
		public DerbyBuilder withInitialScript(final String script) {
			Objects.requireNonNull(script);
			m_initialScript = script;
			return this;
		}

		@Override
		@SuppressWarnings("resource")
		public DerbyDatabase build() throws ClassNotFoundException, SQLException {
			final String url = DB_URL_PREFIX + m_name;
			final Connection initialConnection = initDatabase();
			final DefaultDBValidator dbValidator = new DefaultDBValidator(initialConnection);
			if (m_initialScript != null) {
				initialConnection.createStatement().execute(m_initialScript);
			}
			return new DerbyDatabase(url, m_user, m_password, m_autoCommit, dbValidator, initialConnection);
		}

		private Connection initDatabase() throws SQLException, ClassNotFoundException {
			Class.forName(DRIVER);

			final String jdbcUrl = createJdbcUrl(m_name, m_properties);
			final Connection connection = DriverManager.getConnection(jdbcUrl, m_user, m_password);
			return connection;
		}

		private String createJdbcUrl(final String name, final Map<String, String> properties) {
			Objects.requireNonNull(name);
			return new StringBuilder(DB_URL_PREFIX).append(name).append(createJdbcUrlParameterString(properties))
					.toString();
		}

		private String createJdbcUrlParameterString(final Map<String, String> properties) {
			Objects.requireNonNull(properties);
			final StringBuilder paramsBuilder = new StringBuilder();
			for (final Map.Entry<String, String> property : properties.entrySet()) {
				if (property.getValue() != null) {
					paramsBuilder.append(';').append(property.getKey()).append('=')
							.append(normalizeString(property.getValue()));
				}
			}
			return paramsBuilder.toString();
		}

		private String normalizeString(final String input) {
			return input == null ? null : input.replaceAll("\n", "").replaceAll(";", "\\\\;").trim();
		}

		public DerbyBuilder withName(final String name) {
			Objects.requireNonNull(name);
			this.m_name = name;
			return this;
		}

	}

}
