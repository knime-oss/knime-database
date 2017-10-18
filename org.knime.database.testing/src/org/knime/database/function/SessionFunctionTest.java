package org.knime.database.function;

import static org.knime.database.api.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.JDBCType;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runners.Parameterized.Parameters;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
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
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.test.AbstractParametrizedDBTest;
import org.knime.database.test.DBSessionTestHelper;
import org.knime.database.test.Database;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.converter.DefaultDB2KNIMETypeConverter;
import org.knime.database.types.converter.numeric.DBTypeConverterInteger;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class SessionFunctionTest extends AbstractParametrizedDBTest {


	@Parameters(name = "{index}: {0}")
	public static Iterable<Object[]> data() throws SQLException {
		return generateData();
	}

	public SessionFunctionTest(final String testName, final Database<?> database) {
		super(testName, database);
	}

	@Test
	@Ignore
	public void canWorkInFlow() throws Exception {
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			// DBSessionInformation

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			final DBSchemaObject table = new DefaultDBSchemaObject("user1", "");

			final CreateTableParameters tableParameters = CreateTableParameters
					.builder(table,
							new DBColumn[] { new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", false) }, new DBKey[0])
					.build();
			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			ExecuteParameters executeParameters = makeDataFromCSVFile("src\\csv\\functional\\insertDuplicateErrors.csv");
			final InsertParameters insertParameters = new InsertParameters(3, false, executeParameters.getRowCount(), executeParameters.getRowInput());

			final DBWriter dbWriter = session.getDBWriter();
			final DBReader dbReader = session.getDBReader();

			final KNIMEDBProperties knimeProps = session.getKNIMEDBProperties();

			dbWriter.insert(executionMonitor, table, insertParameters);

			//reader
			final SQLQuery sqlQuery = new SQLQuery("SELECT userid, username FROM user1");
			final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();

			final DBTypeConverterRegistry converterRegistry = new DefaultDBTypeConverterRegistry();
			converterRegistry.add( new DB2KNIMETypeConverterFactory[] {new DefaultDB2KNIMETypeConverter(), new DBTypeConverterInteger()} );

			final DBMetaDataReader metaDataReader = session.getDBMetaDataReader();
			final ResultSetMetaData metaData = metaDataReader.readQueryMetaData(executionMonitor, sqlQuery);


			final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[metaData.getColumnCount()];
			for (int i=0;i <metaData.getColumnCount();i++) {
				converterFactories[i] = converterRegistry.getConverter(knimeProps, JDBCType.valueOf(metaData.getColumnType(i+1)) );
			}

			DBRowOutput dbRowOutput = dbReader.readTable(executionMonitor, sqlQuery, blobFactory, converterFactories);

			List<String> dataRowUserNameResultList = new ArrayList<>();
			List<Integer> dataRowUserIdResultList = new ArrayList<>();

			dbRowOutput.hasNext();
			dbRowOutput.hasNext();

			while (dbRowOutput.hasNext()) {
				final DataRow dataRow = dbRowOutput.next();
				dataRowUserIdResultList.add(Integer.parseInt(dataRow.getCell(0).toString()));
				dataRowUserNameResultList.add(dataRow.getCell(1).toString());
			}

			dbRowOutput.hasNext();

			Assert.assertThat(dataRowUserIdResultList, CoreMatchers.hasItems(1, 2, 3, 4, 5, 6, 7, 8));
			Assert.assertThat(dataRowUserNameResultList, CoreMatchers.hasItems("John", "Sarah", "Monica", "Steve", "Tiffany", "John", "Monica", "Sarah"));

			executeParameters = makeDataFromCSVFile("src\\csv\\functional\\update.csv");
			final UpdateParameters updateParameters = new UpdateParameters(3, false, executeParameters.getRowCount(), executeParameters.getRowInput(), new String[] {"username"}, new String[] {"userid"} );
			dbWriter.update(executionMonitor, table, updateParameters);
			dbRowOutput = dbReader.readTable(executionMonitor, sqlQuery, blobFactory, converterFactories);

			dataRowUserNameResultList = new ArrayList<>();
			dataRowUserIdResultList = new ArrayList<>();

			dbRowOutput.hasNext();
			dbRowOutput.hasNext();

			while (dbRowOutput.hasNext()) {
				final DataRow dataRow = dbRowOutput.next();
				dataRowUserIdResultList.add(Integer.parseInt(dataRow.getCell(0).toString()));
				dataRowUserNameResultList.add(dataRow.getCell(1).toString());
			}

			dbRowOutput.hasNext();

			Assert.assertThat(dataRowUserIdResultList, CoreMatchers.hasItems(1, 2, 3, 4, 5, 6, 7, 8));
			Assert.assertThat(dataRowUserNameResultList, CoreMatchers.hasItems("John", "Sarah", "Monica", "Steve", "Tiffany", "William", "Emma", "Mia"));


			// Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
			// Mockito.when(m_rowInput.poll()).thenAnswer(AdditionalAnswers.returnsElementsOf(dataRowList));
			// Mockito.when(m_dbSchemaObject.getName()).thenReturn("users");
			// Mockito.when(m_dbSchemaObject.getSchemaName()).thenReturn("schemaName");

		}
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

	private class ReadingData{



	}


}
