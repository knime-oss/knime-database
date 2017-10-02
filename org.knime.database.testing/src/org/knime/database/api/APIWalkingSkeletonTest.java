package org.knime.database.api;

import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.impl.DefaultDBReader;
import org.knime.database.test.H2Database;
import org.knime.database.types.DB2KNIMETypeConverter;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;


//@RunWith(MockitoJUnitRunner.class)

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class APIWalkingSkeletonTest {

	// @Rule
	// public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Mock
	private DBSession m_dbSession;

	@Mock
	private ExecutionMonitor m_executionMonitor;

	@Mock
	DB2KNIMETypeConverterFactory m_db2KNIMETypeConverterFactory;

	@Mock
	DB2KNIMETypeConverter m_db2KNIMETypeConverter;

	@Mock
	Connection m_connection;

	/**
	 *
	 */
	@Before
	public void createMocks() {
		MockitoAnnotations.initMocks(this);
	}

	@Test
	public void canReadDataFromH2DB() throws Exception {

		// given

		Mockito.when(m_db2KNIMETypeConverterFactory.getConverter(Mockito.any(), Mockito.any(), Mockito.any(),
				Mockito.anyInt())).thenReturn(m_db2KNIMETypeConverter);

		final DataType dataType = DataType.getType(StringCell.class);
		Mockito.when(m_db2KNIMETypeConverterFactory.getKNIMEType()).thenReturn(dataType);

		final StringCell stringCellJohn = new StringCell("John");
		final StringCell stringCellSarah = new StringCell("Sarah");

		Mockito.when(m_db2KNIMETypeConverter.readValue(Mockito.any(), Mockito.anyInt())).thenReturn(stringCellJohn,stringCellSarah);

		final KNIMEDBProperties knimeDBProperties =new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1"));

	     final String init = "CREATE TABLE USER(username VARCHAR (256)); "
	                + "INSERT INTO USER(username) VALUES ('John'); "
	                + "INSERT INTO USER(username) VALUES ('Sarah')";

		final Connection connection = H2Database.builder().withInitialScript(init).build().connect();

		Mockito.when(m_dbSession.getDBReader()).thenReturn(new DefaultDBReader(connection, knimeDBProperties));

		final SQLType sqlType = JDBCType.VARCHAR;
		Mockito.when(m_db2KNIMETypeConverterFactory.getSupportedSQLType()).thenReturn(sqlType);

		final DB2KNIMETypeConverterFactory[] db2KNIMETypeConverterFactories = { m_db2KNIMETypeConverterFactory };
		final DBReader dbReader = m_dbSession.getDBReader();
		final SQLQuery sqlQuery = new SQLQuery("SELECT username FROM user");
		final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();

		// when
		final DBRowOutput dbRowOutput = dbReader.readTable(m_executionMonitor, sqlQuery, blobFactory,
				db2KNIMETypeConverterFactories);

		// then
		final Iterator<DataRow> dataRows = dbRowOutput.iterator();
		final List<String> dataRowList = new ArrayList<>();

		while (dataRows.hasNext()) {
			final DataRow dataRow = dataRows.next();
			dataRowList.add(dataRow.getCell(0).toString());
		}

		Assert.assertThat(dataRowList, CoreMatchers.hasItems("John", "Sarah"));

	}

}
