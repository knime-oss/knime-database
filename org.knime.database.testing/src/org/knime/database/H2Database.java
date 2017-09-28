package org.knime.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

import org.h2.util.StringUtils;

public class H2Database {

	public static final String JDBC_DRIVER = "org.h2.Driver";

	private static final String DB_URL_PREFIX = "jdbc:h2:mem:";

	private final String m_name;

	private final String m_user;

	private final String m_password;

	private final boolean m_autoCommit;

	private final Map<String, String> m_properties;

	private final Collection<Connection> m_openConnections;

	public static Builder builder() {
		return new Builder();
	}

	public String getUrl() {
		return DB_URL_PREFIX + m_name;
	}

	public String getUser() {
		return m_user;
	}

	public String getPassword() {
		return m_password;
	}

	/**
	 * Create connection
	 *
	 * @return
	 * @throws SQLException
	 */
	public Connection connect() throws SQLException {
		System.out.println("Create connection...");
		final Connection connection = DriverManager.getConnection(getUrl(), m_user, m_password);
		connection.setAutoCommit(m_autoCommit);
		m_openConnections.add(connection);
		return connection;
	}

	/**
	 * Closes all connections.
	 *
	 * @throws SQLException
	 */
	public void dispose() throws SQLException {
		for (Connection connection : m_openConnections) {
			if (!connection.isClosed()) {
				connection.close();
			}
		}
	}

	private H2Database(String name, String user, String password, boolean autoCommit, Map<String, String> properties)
			throws ClassNotFoundException, SQLException {
		m_name = name;
		m_user = user;
		m_password = password;
		m_autoCommit = autoCommit;
		m_properties = new LinkedHashMap<String, String>(properties);
		m_openConnections = new HashSet<Connection>();

		initDatabase();
	}

	private void initDatabase() throws SQLException, ClassNotFoundException {
		System.out.println("Load driver...");
		Class.forName(JDBC_DRIVER);

		System.out.println("Initialize database...");
		String jdbcUrl = createJdbcUrl(m_name, m_properties);
		Connection connection = DriverManager.getConnection(jdbcUrl, m_user, m_password);
		m_openConnections.add(connection);
	}

	private String createJdbcUrl(final String name, final Map<String, String> properties) {
		if (name == null || name.isEmpty()) {
			throw new NullPointerException("The value of the \"name\" parameter can not be null or empty");
		}
		return new StringBuilder(DB_URL_PREFIX).append(name).append(createJdbcUrlParameterString(properties))
				.toString();
	}

	private String createJdbcUrlParameterString(final Map<String, String> properties) {
		if (properties == null || properties.isEmpty()) {
			return "";
		}
		final StringBuilder paramStringBuilder = new StringBuilder();
		for (final Map.Entry<String, String> property : properties.entrySet()) {
			if (property.getValue() != null) {
				paramStringBuilder.append(';').append(property.getKey()).append('=').append(property.getValue());
			}
		}
		return paramStringBuilder.toString();
	}

	public static enum CompatibilityMode {
		REGULAR, DB2, Derby, HSQLDB, MSSQLServer, MySQL, Oracle, PostgreSQL;
	}

	public static class Builder {

		private static final String PROP_INIT_SQL = "INIT";
		private static final String PROP_MODE = "MODE";

		private static final String DEFAULT_DB_NAME = "test";
		private static final String DEFAULT_USER = "sa";
		private static final String DEFAULT_PASSWORD = "";

		private String m_name = DEFAULT_DB_NAME;

		private String m_user = DEFAULT_USER;

		private String m_password = DEFAULT_PASSWORD;

		private boolean m_autoCommit = true;

		private final Map<String, String> m_properties = new LinkedHashMap<>();

		public Builder withName(final String name) {
			this.m_name = name;
			return this;
		}

		public Builder withUser(final String user) {
			m_user = user;
			return this;
		}

		public Builder withPassword(final String password) {
			m_password = password;
			return this;
		}

		public Builder withInitialSql(final String sql) {
			if (sql == null || sql.isEmpty()) {
				throw new IllegalArgumentException("The value of the \"sql\" argument can not be null or empty");
			}
			return withProperty(PROP_INIT_SQL, sql);
		}

		public Builder withInitialSqlFromFile(final String absolutePath) {
			if (absolutePath == null || absolutePath.isEmpty()) {
				throw new IllegalArgumentException(
						"The value of the \"absolutePath\" argument can not be null or empty");
			}
			return withProperty(PROP_INIT_SQL, String.format("RUNSCRIPT FROM '%s';", escapeSpecialChars(absolutePath)));
		}

		private String escapeSpecialChars(final String absolutePath) {
			return StringUtils.replaceAll(absolutePath, "\\", "/");
		}

		public Builder withMode(final CompatibilityMode compatibilityMode) {
			if (compatibilityMode == null) {
				throw new IllegalArgumentException("The \"compatibilityMode\" argument can not be null");
			}
			return withProperty(PROP_MODE, compatibilityMode.name());
		}

		public Builder withProperty(final String key, final String value) {
			if (key != null && value != null) {
				m_properties.put(key, normalizeString(value));
			}
			return this;
		}

		private String normalizeString(final String input) {
			if (input == null) {
				return null;
			} else {
				return input.replaceAll("\n", "").replaceAll(";", "\\\\;").trim();
			}
		}

		public Builder withoutAutoCommit() {
			m_autoCommit = false;
			return this;
		}

		public H2Database build() throws ClassNotFoundException, SQLException {
			return new H2Database(m_name, m_user, m_password, m_autoCommit, m_properties);
		}
	}

}
