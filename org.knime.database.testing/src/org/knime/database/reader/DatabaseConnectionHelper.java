package org.knime.database.reader;

import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.Driver;
import java.util.Properties;

import org.junit.Rule;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.connection.DBConnectionManager;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.DefaultDBConnectionManager;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.DriverDefinition;
import org.knime.database.test.DBSessionTestHelper;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class DatabaseConnectionHelper {

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Mock
	protected DriverDefinition m_driverDefinition = Mockito.mock(DriverDefinition.class);

	protected DBConnectionProperties m_connectionProps;
	protected KNIMEDBProperties m_knimedbProps;
	protected JdbcProperties m_jdbcProps;
	protected String m_driverFullClassName;
	protected String m_driverPath;

	protected DBConnectionManager m_connectionManager;

	protected DatabaseConnectionHelper() {

	}

	public DatabaseConnectionHelper(final DBConnectionProperties connectionProps, final KNIMEDBProperties knimedbProps,
			final JdbcProperties jdbcProps, final String driverFullClassName, final String driverPath) {
		m_connectionProps = connectionProps;
		m_knimedbProps = knimedbProps;
		m_jdbcProps = jdbcProps;
		m_driverFullClassName = driverFullClassName;
		m_driverPath = driverPath;
	}

	public DatabaseConnectionHelper(final String databaseURL, final String databaseUser, final String databasePasswd,
			final String driverFullClassName, final String driverPath) {
		this(new DBConnectionProperties(databaseURL, databaseUser, databasePasswd), driverFullClassName, driverPath);
	}

	public DatabaseConnectionHelper(final DBConnectionProperties connectionProps, final String driverFullClassName,
			final String driverPath) {
		m_connectionProps = connectionProps;
		m_knimedbProps = getDefaultKNIMEDBProperties();
		m_jdbcProps = getDefaultJdbcProperties();
		m_driverFullClassName = driverFullClassName;
		m_driverPath = driverPath;
	}

	private KNIMEDBProperties getDefaultKNIMEDBProperties() {
		return new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1"));
	}

	private JdbcProperties getDefaultJdbcProperties() {
		return new JdbcProperties(new Properties());
	}

	public Connection getConnectionFromConnectionManager() throws Exception {
		final DBConnectionManager connectionManager = createOrGetConnectionManager();
		return connectionManager.getConnection();
	}

	protected DBConnectionManager createOrGetConnectionManager() throws Exception {
		if (m_connectionManager == null) {
			final DBDriverWrapper driverWrapper = getDriverWrapper(m_driverFullClassName, m_driverPath);
			m_connectionManager = new DefaultDBConnectionManager(m_connectionProps, m_knimedbProps, m_jdbcProps,
					driverWrapper);
		}
		return m_connectionManager;
	}

	private DBDriverWrapper getDriverWrapper(final String classFullName, final String driverPath) throws Exception {

		Mockito.when(m_driverDefinition.getDriverClass()).thenReturn(classFullName);
		final Driver driver = loadDriver(classFullName, driverPath);
		final JdbcProperties jdbcProperties = new JdbcProperties(new Properties());
		final DBDriverWrapper driverWrapper = new DBDriverWrapper(m_driverDefinition, driver,
				DBSessionTestHelper.DEFAULT_PROPERTIES, jdbcProperties);

		return driverWrapper;
	}

	private Driver loadDriver(final String className, final String pathToJar)
			throws MalformedURLException, ClassNotFoundException, InstantiationException, IllegalAccessException {
		if (pathToJar.equals("") || pathToJar == null) {
			return null;
		}

		final URL[] urls = { new URL("jar:file:" + pathToJar + "!/") };
		final URLClassLoader classLoader = URLClassLoader.newInstance(urls);
		final Class<?> driverClass = classLoader.loadClass(className);

		final Driver driver = (Driver) driverClass.newInstance();
		return driver;
	}

}
