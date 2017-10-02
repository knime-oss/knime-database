package org.knime.database.test;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import org.knime.database.api.DBType;
import org.knime.database.drivers.DBDriverWrapper;
import org.knime.database.drivers.DefaultDriverRegistry;
import org.knime.database.drivers.DriverRegistry;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public abstract class AbstractDatabase<V extends DBValidator> implements Database<V> {

	private static final String JDBC_PROPERTY_USER = "user";
	private static final String JDBC_PROPERTY_PASSWORD = "password";

	private static final DriverRegistry DRIVER_REGISTRY = new DefaultDriverRegistry();

	private final DBType m_dbType;

	private final DBDriverWrapper m_driver;

	private final String m_url;

	private final Properties m_jdbcProperties;

	private final V m_dbValidator;

	private final boolean m_disposed = false;

	private final List<Connection> m_openConnections = new ArrayList<>();

	protected AbstractDatabase(final DBType dbType, final String url, final Properties jdbcProperties,
			final V dbValidator) {
		m_dbType = dbType;
		m_driver = DRIVER_REGISTRY.getLatestDriver(dbType);
		m_url = url;
		m_jdbcProperties = cloneProperties(jdbcProperties);
		m_dbValidator = dbValidator;
		m_openConnections.add(dbValidator.getConnection());
	}

	private Properties cloneProperties(final Properties properties) {
		final Properties clonedProperties = new Properties();
		clonedProperties.putAll(properties);
		return clonedProperties;
	}

	abstract protected void cleanDatabase() throws SQLException;

	protected static Connection createConnection(final DBType dbType, final String url, final Properties jdbcProperties)
			throws SQLException {
		final DBDriverWrapper driverWrapper = DRIVER_REGISTRY.getLatestDriver(dbType);
		final Connection connection = driverWrapper.getDriver().connect(url, jdbcProperties);
		return connection;
	}

	@Override
	public DBType getDbType() {
		return m_dbType;
	}

	@Override
	public DBDriverWrapper getDriver() {
		return m_driver;
	}

	@Override
	public String getUrl() {
		return m_url;
	}

	@Override
	public String getUser() {
		return m_jdbcProperties.getProperty(JDBC_PROPERTY_USER);
	}

	@Override
	public String getPassword() {
		return m_jdbcProperties.getProperty(JDBC_PROPERTY_PASSWORD);
	}

	@Override
	public V getValidator() {
		return m_dbValidator;
	}

	protected Connection getInitialConnection() {
		return m_openConnections.get(0);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public synchronized Connection connect() throws SQLException {
		checkDisposed();
		final Connection connection = createConnection(getDbType(), getUrl(), m_jdbcProperties);
		m_openConnections.add(connection);
		return connection;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public synchronized void dispose() throws SQLException {
		checkDisposed();
		cleanDatabase();
		closeConnections();
	}

	private void checkDisposed() {
		if (m_disposed) {
			throw new IllegalStateException("Database has been disposed allready");
		}
	}

	private void closeConnections() throws SQLException {
		for (final Connection connection : m_openConnections) {
			if (!connection.isClosed()) {
				connection.close();
			}
		}
		m_openConnections.clear();
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	protected static abstract class AbstractBuilder<B extends Builder, D extends Database> implements Builder<B, D> {

		protected final DBType m_dbType;

		protected final Map<String, String> m_properties = new LinkedHashMap<>();

		protected final Properties m_jdbcProperties = new Properties();

		/**
		 * Constructor for class AbstractBuilder.
		 *
		 * @param user
		 * @param password
		 * @param autoCommit
		 */
		public AbstractBuilder(final DBType dbType, final String user, final String password) {
			m_dbType = dbType;
			withJdbcProperty(JDBC_PROPERTY_USER, user);
			withJdbcProperty(JDBC_PROPERTY_PASSWORD, password);
		}

		@Override
		public B withUser(final String user) {
			Objects.requireNonNull(user);
			withJdbcProperty(JDBC_PROPERTY_USER, user);
			return (B) this;
		}

		@Override
		public B withPassword(final String password) {
			Objects.requireNonNull(password);
			withJdbcProperty(JDBC_PROPERTY_PASSWORD, password);
			return (B) this;
		}

		@Override
		public B withProperty(final String key, final String value) {
			Objects.requireNonNull(key);
			Objects.requireNonNull(value);
			m_properties.put(key, value);
			return (B) this;
		}

		@Override
		public B withJdbcProperty(final String key, final String value) {
			Objects.requireNonNull(key);
			Objects.requireNonNull(value);
			m_jdbcProperties.put(key, value);
			return (B) this;
		}

	}

}
