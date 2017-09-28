package org.knime.database.reader;

import java.sql.Connection;
import java.time.ZoneId;
import java.util.TimeZone;

import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBRowOutput;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.impl.DefaultDBReader;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.DatabaseConnectionHelper;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterDuration;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDate;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDateTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterZonedDateTime;

public class DBReaderTest {
	
	private Connection createConnection() throws Exception{
		final DBConnectionProperties connectionProps = new DBConnectionProperties(
				"jdbc:oracle:thin:@localhost:49161:xe", "knime", "admin");		
		DatabaseConnectionHelper databaseConnectionHelper = new DatabaseConnectionHelper(connectionProps, "oracle.jdbc.OracleDriver", 
																						 "C:\\Users\\mor_kalla\\Desktop\\drivers\\ojdbc7.jar");
		return databaseConnectionHelper.getConnectionFromConnectionManager();
	}		
	
	
	@Test
	@Ignore("For a local environment only")
	public void testReader() throws Exception {
	
		DBReader reader = new DefaultDBReader(createConnection(), null);
		ExecutionMonitor exec = new ExecutionMonitor();
		
		DB2KNIMETypeConverterFactory[] dbConverters = {new DBTypeConverterLocalDateTime(), 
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
		
	
}
