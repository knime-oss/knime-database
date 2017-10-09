package org.knime.database.test;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.connection.DBConnectionManager;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.DefaultDBConnectionManager;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.drivers.DBDriverWrapper;
import org.knime.database.test.DBValidator.DBValidatorSupplier;

/**
 *
 * @author Viktor Buria, KNIME.com
 * @param <V>
 */
public abstract class AbstractDatabase<V extends DBValidator> implements Database<V> {

	private final DBType m_dbType;

	private final DBDriverWrapper m_driver;

	private final String m_url;

	private final Properties m_jdbcProperties;

	private final boolean m_hasConnectionPool;

	private final int m_connectionPoolSize;

	private final Connection m_janitorConnection;

	private final V m_dbValidator;

	private final DBConnectionManager m_connectionManager;

	private final List<Connection> m_openConnections = new ArrayList<>();

	private boolean m_disposed = false;

	protected AbstractDatabase(final DatabaseVO databaseVO, final DBValidatorSupplier<V> dbValidatorSupplier)
			throws SQLException {
		m_dbType = databaseVO.getDbType();
		m_driver = databaseVO.getDriver();
		m_url = databaseVO.getUrl();
		m_jdbcProperties = cloneProperties(databaseVO.getJdbcProperties());
		m_hasConnectionPool = databaseVO.hasConnectionPool();
		m_connectionPoolSize = databaseVO.getConnectionPoolSize();
		m_janitorConnection = createSimpleConnection(m_driver, getJanitorConnectionUrl(databaseVO), m_jdbcProperties);
		m_dbValidator = dbValidatorSupplier.createValidator(m_janitorConnection);
		m_connectionManager = createConnectionManager(m_driver, m_url, m_jdbcProperties, m_connectionPoolSize);
	}

	abstract protected void cleanDatabase(Connection connection) throws SQLException;

	private String getJanitorConnectionUrl(final DatabaseVO databaseVO) {
		return databaseVO.getInitialUrl() == null ? databaseVO.getUrl() : databaseVO.getInitialUrl();
	}

	private Properties cloneProperties(final Properties properties) {
		final Properties clonedProperties = new Properties();
		clonedProperties.putAll(properties);
		return clonedProperties;
	}

	private DBConnectionManager createConnectionManager(final DBDriverWrapper driver, final String url,
			final Properties jdbcProperties, final int connectionPoolSize) {
		final DBConnectionProperties connectionProps = new DBConnectionProperties(url, getUser(), getPassword());
		final KNIMEDBProperties knimeProps = new KNIMEDBProperties(connectionPoolSize, "\"",
				new SQLQuery(m_dbValidator.getValidateConnectionQuery()));
		final JdbcProperties jdbcProps = new JdbcProperties(jdbcProperties);
		final DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimeProps,
				jdbcProps, driver);
		return connectionManager;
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

	/**
	 * {@inheritDoc}
	 */
	@Override
	public synchronized Connection connect() throws SQLException {
		checkDisposed();
		final Connection connection = createConnection(m_driver, m_url, m_jdbcProperties, m_hasConnectionPool);
		m_openConnections.add(connection);
		return connection;
	}

	private Connection createConnection(final DBDriverWrapper driver, final String url, final Properties jdbcProperties,
			final boolean pooledConnection) throws SQLException {
		return pooledConnection ? createPooledConnection() : createSimpleConnection(driver, url, jdbcProperties);
	}

	private Connection createPooledConnection() throws SQLException {
		return m_connectionManager.getConnection();
	}

	private Connection createSimpleConnection(final DBDriverWrapper driver, final String url,
			final Properties jdbcProperties) throws SQLException {
		final Connection connection = driver.getDriver().connect(url, jdbcProperties);
		return connection;
	}	
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public synchronized void reset() throws SQLException {
		checkDisposed();
		cleanDatabase(m_janitorConnection);
		closeConnections();
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public synchronized void dispose() throws SQLException {
		reset();
		m_janitorConnection.close();
		m_disposed = true;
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

	protected static class DatabaseVO {

		private final DBType m_dbType;

		private final DBDriverWrapper m_driver;

		private final String m_url;

		private final Properties m_jdbcProperties;

		private final boolean m_connectionPool;

		private final int m_connectionPoolSize;

		private final String m_initialScript;

		private String m_initialUrl;

		/**
		 * Constructor for class DatabaseVO.
		 *
		 * @param dbType
		 * @param driver
		 * @param url
		 * @param jdbcProperties
		 * @param connectionPool
		 * @param initialScript
		 */
		public DatabaseVO(final DBType dbType, final DBDriverWrapper driver, final String url,
				final Properties jdbcProperties, final boolean connectionPool, final int connectionPoolSize,
				final String initialScript) {
			m_dbType = dbType;
			m_driver = driver;
			m_url = url;
			m_jdbcProperties = jdbcProperties;
			m_connectionPool = connectionPool;
			m_connectionPoolSize = connectionPoolSize;
			m_initialScript = initialScript;
		}

		public DBType getDbType() {
			return m_dbType;
		}

		public DBDriverWrapper getDriver() {
			return m_driver;
		}

		public String getUrl() {
			return m_url;
		}

		public Properties getJdbcProperties() {
			return m_jdbcProperties;
		}

		public boolean hasConnectionPool() {
			return m_connectionPool;
		}

		public int getConnectionPoolSize() {
			return m_connectionPoolSize;
		}

		public String getInitialScript() {
			return m_initialScript;
		}

		public DatabaseVO withInitialUrl(final String initialUrl) {
			m_initialUrl = initialUrl;
			return this;
		}

		public String getInitialUrl() {
			return m_initialUrl;
		}

	}

}
