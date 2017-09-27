package org.knime.database.reader;

import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.Driver;
import java.time.ZoneId;
import java.util.Properties;
import java.util.TimeZone;

import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBRowOutput;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.impl.DefaultDBReader;
import org.knime.database.connection.DBConnectionManager;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.DefaultDBConnectionManager;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.DriverDefinition;
import org.knime.database.types.DB2KNIMETypeConverter;
import org.knime.database.types.converter.date.legacy.DBTypeConverterTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterDuration;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDate;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDateTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterZonedDateTime;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

public class DBReaderTest {

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();
	
	@Mock
	private DriverDefinition m_driverDefinition;
	
	private Connection createConnection() throws Exception{
		final DBConnectionProperties connectionProps = new DBConnectionProperties(
				"jdbc:oracle:thin:@localhost:49161:xe", "knime", "admin");
		final KNIMEDBProperties knimedbProps = new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1"));
		final JdbcProperties jdbcProps = new JdbcProperties(new Properties());
		
		
		Mockito.when(m_driverDefinition.getDriverClass()).thenReturn("oracle.jdbc.OracleDriver");
		final Driver driverOjdbc7 = loadDriver("oracle.jdbc.OracleDriver", "C:\\Users\\mor_kalla\\Desktop\\drivers\\ojdbc7.jar"); 
		final DBDriverWrapper driverOjdbc7Wrapper = new DBDriverWrapper(m_driverDefinition, driverOjdbc7);

		DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps, jdbcProps,
				driverOjdbc7Wrapper);
		return connectionManager.getConnection();
	}
		
	
	
	@Test
	@Ignore("For a local environment only")
	public void testReader() throws Exception {
	
		DBReader reader = new DefaultDBReader(createConnection(), null);
		ExecutionMonitor exec = new ExecutionMonitor();
		
		DB2KNIMETypeConverter[] dbConverters = {new DBTypeConverterLocalDateTime(), 
												new DBTypeConverterDuration(), 
												new DBTypeConverterLocalDate(), 
												new DBTypeConverterLocalTime(), 
												new DBTypeConverterZonedDateTime(TimeZone.getTimeZone(ZoneId.of("UTC")))};		
		DBRowOutput dataRowOutput = reader.readTable(exec, new SQLQuery("SELECT \"datetime\", \"duration\", \"date\", \"time\", \"zoneddatetime\" FROM testdate"), null, dbConverters);
		
		for (DataRow dataRow : dataRowOutput) {
			for (DataCell dataCell : dataRow) {
				System.out.print(dataCell.getType() + " - " + dataCell.toString() + "  ,  ");
			}
			System.out.println();
		}
		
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
