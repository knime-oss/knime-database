package org.knime.database.test;

import static org.knime.database.test.DBProperties.DATABASE;
import static org.knime.database.test.DBProperties.PASSWORD;
import static org.knime.database.test.DBProperties.RESET_SQL;
import static org.knime.database.test.DBProperties.USER;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import org.knime.database.api.DBType;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class H2Database extends AbstractDatabase<DefaultDBValidator> {

	private static final DBProperties PROPERTIES = new DBProperties(DBType.H2);

	public static H2Builder builder() {
		return new H2Builder();
	}

	private H2Database(final DBType dbType, final String url, final Properties jdbcProperties,
			final DefaultDBValidator dbValidator) {
		super(dbType, url, jdbcProperties, dbValidator);
	}

	@Override
	protected void cleanDatabase() throws SQLException {
		try (final Statement statement = getValidator().getConnection().createStatement()) {
			statement.execute(PROPERTIES.get(RESET_SQL));
		}
	}

	public static enum Mode {
		REGULAR, DB2, Derby, HSQLDB, MSSQLServer, MySQL, Oracle, PostgreSQL;
	}

	public static class H2Builder extends AbstractBuilder<H2Builder, H2Database> {

		private static final String DB_URL_PREFIX = "jdbc:h2:mem:";
		private static final String PROP_INIT_SQL = "INIT";
		private static final String PROP_MODE = "MODE";

		private String m_schema = PROPERTIES.get(DATABASE);

		private H2Builder() {
			super(DBType.H2, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD));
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
			return absolutePath.replaceAll("\\", "/");
		}

		public H2Builder withSchema(final String schema) {
			Objects.requireNonNull(schema);
			m_schema = schema;
			return this;
		}

		public H2Builder withMode(final Mode mode) {
			Objects.requireNonNull(mode);
			return withProperty(PROP_MODE, mode.name());
		}

		@Override
		@SuppressWarnings("resource")
		public H2Database build() throws SQLException {
			final String url = DB_URL_PREFIX + m_schema;
			final Connection validatorConnection = initDatabase();
			final DefaultDBValidator dbValidator = new DefaultDBValidator(validatorConnection);
			return new H2Database(m_dbType, url, m_jdbcProperties, dbValidator);
		}

		private Connection initDatabase() throws SQLException {
			final String jdbcUrl = createJdbcUrl(m_schema, m_properties);
			return createConnection(m_dbType, jdbcUrl, m_jdbcProperties);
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

	}

}
