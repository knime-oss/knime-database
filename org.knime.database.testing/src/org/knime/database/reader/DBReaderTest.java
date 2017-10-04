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
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterDuration;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDate;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDateTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterZonedDateTime;

@SuppressWarnings("javadoc")
public class DBReaderTest {

	private Connection createConnection() throws Exception {
		/*
		 * final DBConnectionProperties connectionProps = new
		 * DBConnectionProperties( "jdbc:oracle:thin:@localhost:49161:xe",
		 * "knime", "admin"); final DatabaseConnectionHelper
		 * databaseConnectionHelper = new
		 * DatabaseConnectionHelper(connectionProps, "oracle.jdbc.OracleDriver",
		 * "C:\\Users\\mor_kalla\\Desktop\\drivers\\ojdbc7.jar"); return
		 * databaseConnectionHelper.getConnectionFromConnectionManager();
		 */

		return null;
	}

	@Test
	@Ignore("For a local environment only")
	public void testReader() throws Exception {

		final DBReader reader = new DefaultDBReader(createConnection(), null);
		final ExecutionMonitor exec = new ExecutionMonitor();

		final DB2KNIMETypeConverterFactory[] dbConverters = { new DBTypeConverterLocalDateTime(),
				new DBTypeConverterDuration(), new DBTypeConverterLocalDate(), new DBTypeConverterLocalTime(),
				new DBTypeConverterZonedDateTime(TimeZone.getTimeZone(ZoneId.of("UTC"))) };
		final DBRowOutput dataRowOutput = reader.readTable(exec,
				new SQLQuery("SELECT \"datetime\", \"duration\", \"date\", \"time\", \"zoneddatetime\" FROM testdate"),
				null, dbConverters);

		while (dataRowOutput.hasNext()) {
			final DataRow dataRow = dataRowOutput.next();
			for (final DataCell dataCell : dataRow) {
				System.out.print(dataCell.getType() + " - " + dataCell.toString() + "  ,  ");
			}
			System.out.println();
		}

	}

}
