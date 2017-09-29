package org.knime.database.connection;

import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Driver;
import java.util.Properties;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.DriverDefinition;
import org.knime.database.test.H2Database;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

public class DefaultDBConnectionManagerDBTest {

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Mock
	private DriverDefinition m_driverDefinition;

	@Test
	public void canCreateH2Connection() throws Exception {
		// given
		final H2Database database = H2Database.builder().build();
		final DBConnectionProperties connectionProps = new DBConnectionProperties(database.getUrl(), database.getUser(),
				database.getPassword());
		final KNIMEDBProperties knimedbProps = new KNIMEDBProperties(10, "", new SQLQuery("SELECT 1"));
		final JdbcProperties jdbcProps = new JdbcProperties(new Properties());
		Mockito.when(m_driverDefinition.getDriverClass()).thenReturn(H2Database.DRIVER);
		final Driver driver = (Driver) Class.forName(H2Database.DRIVER).newInstance();
		final DBDriverWrapper driverWrapper = new DBDriverWrapper(m_driverDefinition, driver);

		// when
		DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps, jdbcProps,
				driverWrapper);
		Connection actual = connectionManager.getConnection();

		// then
		Assert.assertThat(actual.isValid(5), CoreMatchers.is(Boolean.TRUE));
		Assert.assertThat(actual.getMetaData().getDatabaseProductName(), CoreMatchers.is("H2"));
	}

	@Test
	@Ignore("For a local environment only")
	public void canCreateOracleConnection() throws Exception {
		// given
		final DBConnectionProperties connectionProps = new DBConnectionProperties("jdbc:oracle:thin:@localhost:1521:XE",
				"HR", "hr");
		final KNIMEDBProperties knimedbProps = new KNIMEDBProperties(10, "", new SQLQuery("SELECT 1"));
		final JdbcProperties jdbcProps = new JdbcProperties(new Properties());
		Mockito.when(m_driverDefinition.getDriverClass()).thenReturn("oracle.jdbc.OracleDriver");
		final Driver driver = loadDriver("oracle.jdbc.OracleDriver", "R:\\Bin\\db-drivers\\oracle\\ojdbc7.jar");
		final DBDriverWrapper driverWrapper = new DBDriverWrapper(m_driverDefinition, driver);

		// when
		DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps, jdbcProps,
				driverWrapper);
		Connection actual = connectionManager.getConnection();

		// then
		Assert.assertThat(actual.isValid(5), CoreMatchers.is(Boolean.TRUE));
		Assert.assertThat(actual.getMetaData().getDatabaseProductName(), CoreMatchers.is("Oracle"));
	}

	@Test
	@Ignore("For a local environment only")
	public void canLoadDifferentVersionsOfOracleDriver() throws Exception {
		// given
		final DBConnectionProperties connectionProps = new DBConnectionProperties("jdbc:oracle:thin:@localhost:1521:XE",
				"HR", "hr");
		final KNIMEDBProperties knimedbProps = new KNIMEDBProperties(10, "", new SQLQuery("SELECT 1"));
		final JdbcProperties jdbcProps = new JdbcProperties(new Properties());
		Mockito.when(m_driverDefinition.getDriverClass()).thenReturn("oracle.jdbc.OracleDriver");

		// when
		final Driver driverOjdbc6 = loadDriver("oracle.jdbc.OracleDriver",
				"R:\\Bin\\db-drivers\\oracle\\old\\ojdbc6.jar");
		final DBDriverWrapper driverOjdbc6Wrapper = new DBDriverWrapper(m_driverDefinition, driverOjdbc6);
		DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps, jdbcProps,
				driverOjdbc6Wrapper);
		Connection actual = connectionManager.getConnection();

		// then
		DatabaseMetaData metaData = actual.getMetaData();
		Assert.assertThat(metaData.getDriverName(), CoreMatchers.is("Oracle JDBC driver"));
		Assert.assertThat(metaData.getDriverMajorVersion(), CoreMatchers.is(11));
		Assert.assertThat(metaData.getDriverMinorVersion(), CoreMatchers.is(2));

		// when
		final Driver driverOjdbc7 = loadDriver("oracle.jdbc.OracleDriver", "R:\\Bin\\db-drivers\\oracle\\ojdbc7.jar");
		final DBDriverWrapper driverOjdbc7Wrapper = new DBDriverWrapper(m_driverDefinition, driverOjdbc7);
		connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps, jdbcProps,
				driverOjdbc7Wrapper);
		actual = connectionManager.getConnection();

		// then
		metaData = actual.getMetaData();
		Assert.assertThat(metaData.getDriverName(), CoreMatchers.is("Oracle JDBC driver"));
		Assert.assertThat(metaData.getDriverMajorVersion(), CoreMatchers.is(12));
		Assert.assertThat(metaData.getDriverMinorVersion(), CoreMatchers.is(1));
	}

	private Driver loadDriver(String className, String pathToJar)
			throws MalformedURLException, ClassNotFoundException, InstantiationException, IllegalAccessException {
		URL[] urls = { new URL("jar:file:" + pathToJar + "!/") };
		URLClassLoader classLoader = URLClassLoader.newInstance(urls);
		Class<?> driverClass = classLoader.loadClass(className);

		Driver driver = (Driver) driverClass.newInstance();
		return driver;
	}

}
