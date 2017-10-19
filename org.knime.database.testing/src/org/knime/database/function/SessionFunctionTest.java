package org.knime.database.function;

import static org.knime.database.api.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import java.util.stream.Collectors;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBRowOutput;
import org.knime.database.api.DBSession;
import org.knime.database.api.DBWriter;
import org.knime.database.api.DataTableFromCSV;
import org.knime.database.api.InsertParameters;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.UpdateParameters;
import org.knime.database.api.impl.DefaultDBSchemaObject;
import org.knime.database.api.impl.writer.DefaultRowInput;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.test.AbstractParametrizedDBTest;
import org.knime.database.test.DBSessionTestHelper;
import org.knime.database.test.Database;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.converter.binary.DBTypeConverterBinary;
import org.knime.database.types.converter.bit.DBTypeConverterBoolean;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterDuration;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDate;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDateTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterPeriod;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterZonedDateTime;
import org.knime.database.types.converter.numeric.DBTypeConverterDouble;
import org.knime.database.types.converter.numeric.DBTypeConverterInteger;
import org.knime.database.types.converter.numeric.DBTypeConverterLong;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class SessionFunctionTest extends AbstractParametrizedDBTest {


	public SessionFunctionTest(final String testName, final Database<?> database) {
		super(testName, database);
	}

	@Test
	public void canInsertToDatabase() throws Exception {

		//given
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

	        addConverterFactoriesToTypeRegistry(session.getTypeConverterRegistry());

			final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("user1", "");
			final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] {
					new org.knime.database.structure.DBColumn("userid", "INTEGER", false),
					new org.knime.database.structure.DBColumn("username", "varchar(20)", false)
			};

			final CreateTableParameters tableParameters = CreateTableParameters.builder(dbSchemaObject, dbColumns, new DBKey[0]).build();
			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			final ExecuteParameters executeParameters = makeDataFromCSVFile("src\\csv\\functional\\insertDuplicateErrors.csv");
			final InsertParameters insertParameters = new InsertParameters(3, false, executeParameters.getRowCount(), executeParameters.getRowInput());

			final DBWriter dbWriter = session.getDBWriter();

			//when
			dbWriter.insert(executionMonitor, dbSchemaObject, insertParameters);

			//then
			final Map<Integer, List<String>> readedData = readData(session, executionMonitor, "SELECT userid, username FROM user1");
			final List<Integer> userIdColumnData = readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
			final List<String> userNameColumnData = readedData.get(1);

			Assert.assertThat(userIdColumnData, CoreMatchers.hasItems(1, 2, 3, 4, 5, 6, 7, 8));
			Assert.assertThat(userNameColumnData, CoreMatchers.hasItems("John", "Sarah", "Monica", "Steve", "Tiffany", "John", "Monica", "Sarah"));
		}
	}


	@Test
	public void canUpdateDatabase() throws Exception {

		//given
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

	        addConverterFactoriesToTypeRegistry(session.getTypeConverterRegistry());

			final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("user1", "");
			final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] {
					new org.knime.database.structure.DBColumn("userid", "INTEGER", false),
					new org.knime.database.structure.DBColumn("username", "varchar(20)", false)
			};

			final CreateTableParameters tableParameters = CreateTableParameters.builder(dbSchemaObject, dbColumns, new DBKey[0]).build();
			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			ExecuteParameters executeParameters = makeDataFromCSVFile("src\\csv\\functional\\insertDuplicateErrors.csv");
			final InsertParameters insertParameters = new InsertParameters(3, false, executeParameters.getRowCount(), executeParameters.getRowInput());

			final DBWriter dbWriter = session.getDBWriter();
			dbWriter.insert(executionMonitor, dbSchemaObject, insertParameters);

			executeParameters = makeDataFromCSVFile("src\\csv\\functional\\update.csv");
			final UpdateParameters updateParameters = new UpdateParameters(3, false, executeParameters.getRowCount(), executeParameters.getRowInput(), new String[] {"username"}, new String[] {"userid"} );

			//when
			dbWriter.update(executionMonitor, dbSchemaObject, updateParameters);

			//then
			final Map<Integer, List<String>> readedData = readData(session, executionMonitor, "SELECT userid, username FROM user1");
			final List<Integer> userIdColumnData = readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
			final List<String> userNameColumnData = readedData.get(1);
			Assert.assertThat(userIdColumnData, CoreMatchers.hasItems(1, 2, 3, 4, 5, 6, 7, 8));
			Assert.assertThat(userNameColumnData, CoreMatchers.hasItems("John", "Sarah", "Monica", "Steve", "Tiffany", "William", "Emma", "Mia"));

		}
	}


	private void addConverterFactoriesToTypeRegistry(final DBTypeConverterRegistry typeConverterRegistry) {

		//FIXME typeregister add converters somewhere else, and binary converter const param
		 typeConverterRegistry.add( new KNIME2DBTypeConverterFactory[] {
				 						new DBTypeConverterInteger(),
				 						new DBTypeConverterBoolean(),
				 						new DBTypeConverterDuration(),
				 						new DBTypeConverterLocalDate(),
				 						new DBTypeConverterLocalDateTime(),
				 						new DBTypeConverterLocalTime(),
				 						new DBTypeConverterZonedDateTime(TimeZone.getDefault()),
				 						new DBTypeConverterPeriod(),
				 						new DBTypeConverterDouble(),
				 						new DBTypeConverterLong(),
				 						new DBTypeConverterBinary(null)
		 							} );
	}

	private Map<Integer, List<String>> readData(final DBSession session, final ExecutionMonitor executionMonitor, final String sqlSelectStmt) throws CanceledExecutionException, SQLException, IOException {

		final DBReader dbReader = session.getDBReader();
		final SQLQuery sqlQuery = new SQLQuery(sqlSelectStmt);
		final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();

		final DBMetaDataReader metaDataReader = session.getDBMetaDataReader();
		final DBDataObject dbDataOBject = metaDataReader.getDBDataObject(executionMonitor, sqlQuery);

		final DBColumn[] columns = dbDataOBject.getDBTableSpec().getColumns();
		final int columnCount = dbDataOBject.getDBTableSpec().getColumnCount();
		final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[columnCount];
		final KNIMEDBProperties knimeProps = session.getKNIMEDBProperties();
		final DBTypeConverterRegistry typeConverterRegistry =  session.getTypeConverterRegistry();

		final Map<Integer, List<String>> readDataMap = new HashMap<>();

		for (int i=0;i < columnCount; i++) {
			converterFactories[i] = typeConverterRegistry.getConverter(knimeProps, columns[i].getColumnType() );
			readDataMap.put(i, new ArrayList<>());
		}

		final DBRowOutput dbRowOutput = dbReader.readTable(executionMonitor, sqlQuery, blobFactory, converterFactories);

		while (dbRowOutput.hasNext()) {
			final DataRow dataRow = dbRowOutput.next();
			for (int i=0; i<columnCount; i++) {
				readDataMap.get(i).add(dataRow.getCell(i).toString());
			}
		}
		return readDataMap;
	}

	private ExecuteParameters makeDataFromCSVFile(final String path) throws IOException {

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(path);
		final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
		final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

		final DefaultRowInput rowInput = new DefaultRowInput(dataTableSpec, dataRowList);
		final Optional<Long> rowCount = Optional.of(new Long(dataRowList.size()));

		return new ExecuteParameters(rowInput, rowCount);
	}


	private class ExecuteParameters{

		private final RowInput m_rowInput;
		private final Optional<Long> m_rowCount;



		/**Constructor for class ExecuteParameters.
		 * @param rowInput
		 * @param rowCount
		 */
		public ExecuteParameters(final RowInput rowInput, final Optional<Long> rowCount) {
			super();
			m_rowInput = rowInput;
			m_rowCount = rowCount;
		}
		/**
		 * @return the rowInput
		 */
		public RowInput getRowInput() {
			return m_rowInput;
		}
		/**
		 * @return the rowCount
		 */
		public Optional<Long> getRowCount() {
			return m_rowCount;
		}
	}


}
