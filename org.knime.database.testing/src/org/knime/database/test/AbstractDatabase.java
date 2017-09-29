package org.knime.database.test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 *
 *
 * @author Viktor Buria, KNIME.com
 */
public abstract class AbstractDatabase<V extends DBValidator> implements Database<V> {

	private final String m_url;

	private final String m_user;

	private final String m_password;

	private final boolean m_autoCommit;

	private final V m_dbValidator;

	private final boolean m_disposed = false;

	private final List<Connection> m_openConnections = new ArrayList<>();

	protected AbstractDatabase(final String url, final String user, final String password, final boolean autoCommit,
			final V dbValidator, final Connection initialConnection) {
		m_url = url;
		m_user = user;
		m_password = password;
		m_autoCommit = autoCommit;
		m_dbValidator = dbValidator;
		m_openConnections.add(initialConnection);
	}

	abstract protected void cleanDatabase() throws SQLException;

	@Override
	public String getUrl() {
		return m_url;
	}

	@Override
	public String getUser() {
		return m_user;
	}

	@Override
	public String getPassword() {
		return m_password;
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
		final Connection connection = DriverManager.getConnection(getUrl(), m_user, m_password);
		connection.setAutoCommit(m_autoCommit);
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

		protected String m_user;

		protected String m_password;

		protected boolean m_autoCommit = true;

		protected final Map<String, String> m_properties = new LinkedHashMap<>();


		/**Constructor for class AbstractBuilder.
		 * @param user
		 * @param password
		 * @param autoCommit
		 */
		public AbstractBuilder(final String user, final String password, final boolean autoCommit) {
			m_user = user;
			m_password = password;
			m_autoCommit = autoCommit;
		}

		@Override
		public B withUser(final String user) {
			Objects.requireNonNull(user);
			m_user = user;
			return (B) this;
		}

		@Override
		public B withPassword(final String password) {
			Objects.requireNonNull(password);
			m_password = password;
			return (B) this;
		}

		@Override
		public B withoutAutoCommit() {
			m_autoCommit = false;
			return (B) this;
		}

		@Override
		public B withProperty(final String key, final String value) {
			if (key != null && value != null) {
				m_properties.put(key, value);
			}
			return (B) this;
		}

	}

}
