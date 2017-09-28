package org.knime.database.connection;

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
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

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
	
	protected DatabaseConnectionHelper(){ 
		
	}
	
	public DatabaseConnectionHelper(DBConnectionProperties connectionProps, KNIMEDBProperties knimedbProps, JdbcProperties jdbcProps, String driverFullClassName, String driverPath){
		this.m_connectionProps = connectionProps;
		this.m_knimedbProps = knimedbProps;
		this.m_jdbcProps = jdbcProps;
		this.m_driverFullClassName = driverFullClassName;
		this.m_driverPath = driverPath;
	}
	
	public DatabaseConnectionHelper(String databaseURL, String databaseUser, String databasePasswd,  String driverFullClassName, String driverPath){
		this(new DBConnectionProperties(databaseURL, databaseUser, databasePasswd) ,driverFullClassName, driverPath);
	}
	
	public DatabaseConnectionHelper(DBConnectionProperties connectionProps, String driverFullClassName, String driverPath){
		this.m_connectionProps = connectionProps;
		this.m_knimedbProps = getDefaultKNIMEDBProperties();
		this.m_jdbcProps = getDefaultJdbcProperties();
		this.m_driverFullClassName = driverFullClassName;
		this.m_driverPath = driverPath;
	}
	
	private KNIMEDBProperties getDefaultKNIMEDBProperties(){
		return new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1"));
	}
	
	private JdbcProperties getDefaultJdbcProperties(){
		return new JdbcProperties(new Properties());
	}
	
		
	public Connection getConnectionFromConnectionManager() throws Exception{
		DBConnectionManager connectionManager = createOrGetConnectionManager();
		return connectionManager.getConnection();
	}
	
	protected DBConnectionManager createOrGetConnectionManager() throws Exception{
		if (m_connectionManager == null){
			final DBDriverWrapper driverWrapper = getDriverWrapper(m_driverFullClassName, m_driverPath);
			m_connectionManager = new DefaultDBConnectionManager(m_connectionProps, m_knimedbProps, m_jdbcProps,driverWrapper);
		}
		return m_connectionManager;
	}
	
	private DBDriverWrapper getDriverWrapper(String classFullName, String driverPath) throws Exception{
		
		Mockito.when(m_driverDefinition.getDriverClass()).thenReturn(classFullName);
		final Driver driver = loadDriver(classFullName, driverPath); 
		final DBDriverWrapper driverWrapper = new DBDriverWrapper(m_driverDefinition, driver);
		
		return driverWrapper;
		
	}
	
	private Driver loadDriver(String className, String pathToJar)
			throws MalformedURLException, ClassNotFoundException, InstantiationException, IllegalAccessException {
		if (pathToJar.equals("") || pathToJar == null){
			return null;
		}
		
		URL[] urls = { new URL("jar:file:" + pathToJar + "!/") };
		URLClassLoader classLoader = URLClassLoader.newInstance(urls);
		Class<?> driverClass = classLoader.loadClass(className);
		
		Driver driver = (Driver) driverClass.newInstance();
		return driver;
	}
	
	
	
	
}
