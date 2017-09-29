package org.knime.database.test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;

import org.h2.util.StringUtils;

/**
 *
 *
 * @author Viktor Buria, KNIME.com
 */
public class H2Database extends AbstractDatabase<DefaultDBValidator> {

	public static final String DRIVER = "org.h2.Driver";

	public static H2Builder builder() {
		return new H2Builder("sa", "", true);
	}

	private H2Database(final String url, final String user, final String password, final boolean autoCommit,
			final DefaultDBValidator dbValidator, final Connection initialConnection) {
		super(url, user, password, autoCommit, dbValidator, initialConnection);
	}

	@Override
	protected void cleanDatabase() throws SQLException {
		getInitialConnection().createStatement().execute("DROP ALL OBJECTS");
	}

	@Override
	public String getDriver() {
		return DRIVER;
	}

	public static enum Mode {
		REGULAR, DB2, Derby, HSQLDB, MSSQLServer, MySQL, Oracle, PostgreSQL;
	}

	public static class H2Builder extends AbstractBuilder<H2Builder, H2Database> {

		private static final String DB_URL_PREFIX = "jdbc:h2:mem:";
		private static final String PROP_INIT_SQL = "INIT";
		private static final String PROP_MODE = "MODE";

		private String m_name = "test";

		private H2Builder(final String user, final String password, final boolean autoCommit) {
			super(user, password, autoCommit);
		}

		@Override
		public H2Builder withInitialScript(final String script) {
			Objects.requireNonNull(script);
			return withProperty(PROP_INIT_SQL, script);
		}

		public H2Builder withInitialScriptFromFile(final String absolutePath) {
			Objects.requireNonNull(absolutePath);
			return withProperty(PROP_INIT_SQL, String.format("RUNSCRIPT FROM '%s';", escapeSpecialChars(absolutePath)));
		}

		private String escapeSpecialChars(final String absolutePath) {
			return StringUtils.replaceAll(absolutePath, "\\", "/");
		}

		@Override
		@SuppressWarnings("resource")
		public H2Database build() throws ClassNotFoundException, SQLException {
			final String url = DB_URL_PREFIX + m_name;
			final Connection initialConnection = initDatabase();
			final DefaultDBValidator dbValidator = new DefaultDBValidator(initialConnection);
			return new H2Database(url, m_user, m_password, m_autoCommit, dbValidator, initialConnection);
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

		public H2Builder withName(final String name) {
			Objects.requireNonNull(name);
			this.m_name = name;
			return this;
		}

		public H2Builder withMode(final Mode mode) {
			Objects.requireNonNull(mode);
			return withProperty(PROP_MODE, mode.name());
		}

	}

}
