/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.api.writer;

import static org.knime.database.api.DataTableFromCSV.createDataTableMockFromCSV;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.CloseableDBSession;
import org.knime.database.api.DBSession;
import org.knime.database.api.DBType;
import org.knime.database.api.DBWriter;
import org.knime.database.api.DataTableFromCSV;
import org.knime.database.api.DeleteParameters;
import org.knime.database.api.InsertParameters;
import org.knime.database.api.MergeParameters;
import org.knime.database.api.UpdateParameters;
import org.knime.database.api.impl.DBTableName;
import org.knime.database.api.impl.writer.DefaultRowInput;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.test.AbstractParametrizedDBTest;
import org.knime.database.test.DBSessionTestHelper;
import org.knime.database.test.Database;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc", "boxing", "unchecked"})
public class DBWriter_BatchMode_DBTest  extends AbstractParametrizedDBTest {


	private final static int BATCH_SIZE = 3;
	private final static boolean FAIL_ON_ERROR = false;

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Rule
	public ExpectedException thrown= ExpectedException.none();

	@Mock
	private RowInput m_rowInput;

	public DBWriter_BatchMode_DBTest(final String testsetName, final Database<?> database) {
		super(testsetName, database);
	}

	@Test
	public void canInsertRowsToDatabase() throws Exception {
		//given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			createTable(session, executionMonitor, table);

			final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/insert.csv");
			final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			final Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			//when
			dbWriter.insert(executionMonitor, table, insertParameters);

			//then
			int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(5));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username='Steve'");
			Assert.assertThat(actualRowNumbers, Matchers.is(1));
		}
	}

	@Test
	public void canDeleteFromDatabase_whenRowCountIsGreaterThanBatchSize() throws Exception {
		//given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			createTable(session, executionMonitor, table);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/insert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/deleteRowCountGreaterThanBatchSize.csv");
			rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final DeleteParameters deleteParameters = new DeleteParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput, new String[] {"userid", "username"});

			//when
			dbWriter.delete(executionMonitor, table, deleteParameters);

			//then
			int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(3));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username='John' or username='Tiffany'");
			Assert.assertThat(actualRowNumbers, Matchers.is(0));
		}
	}

	@Test
	public void canDeleteFromDatabase_whenRowCountIsLessThanBatchSize() throws Exception {
		//given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			createTable(session, executionMonitor, table);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/insert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/deleteRowCountLessThanBatchSize.csv");
			rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final DeleteParameters deleteParameters = new DeleteParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput, new String[] {"userid", "username"});

			//when
			dbWriter.delete(executionMonitor, table, deleteParameters);

			//then
			int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(4));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username='John'");
			Assert.assertThat(actualRowNumbers, Matchers.is(0));
		}
	}

	@Test(expected=ExecutionException.class)
	@Ignore
	public void canDeleteFromDatabase_whenInterruptTheRowPolling() throws Exception {
		//given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			createTable(session, executionMonitor, table);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/insert.csv");
			final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			final Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/deleteRowCountLessThanBatchSize.csv");

			final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
			final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();
			Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
			Mockito.when(m_rowInput.poll()).thenReturn(dataRowList.get(0)).thenThrow(InterruptedException.class);

			final DeleteParameters deleteParameters = new DeleteParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, m_rowInput, new String[] {"userid", "username"});
			//when
			try {
				dbWriter.delete(executionMonitor, table, deleteParameters);
			}catch(final ExecutionException e){
				//then
				//TODO LEFTOVERS DELETE SHOULD I DELETE?
				final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
				Assert.assertThat(actualRowNumbers, Matchers.is(4));
				throw e;
			}
		}
	}


	@Test
	public void canUpdateDatabase_whenRowCountIsGreaterThanBatchSize() throws Exception {
		//given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			createTable(session, executionMonitor, table);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/insert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/updateRowCountGreaterThanBatchSize.csv");
			rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));

			final UpdateParameters updateParameters = new UpdateParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput, new String[] {"username"}, new String[] {"userid"});

			//when
			dbWriter.update(executionMonitor, table, updateParameters);

			//then
			int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(5));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah'");
			Assert.assertThat(actualRowNumbers, Matchers.is(2));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'William'");
			Assert.assertThat(actualRowNumbers, Matchers.is(1));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Emma'");
			Assert.assertThat(actualRowNumbers, Matchers.is(0));
		}
	}


	@Test
	public void canUpdateDatabase_whenRowCountIsLessThanBatchSize() throws Exception {
		//given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			createTable(session, executionMonitor, table);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/insert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/updateRowCountLessThanBatchSize.csv");
			rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));

			final UpdateParameters updateParameters = new UpdateParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput, new String[] {"username"}, new String[] {"userid"});

			//when
			dbWriter.update(executionMonitor, table, updateParameters);

			//then
			int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(5));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah'");
			Assert.assertThat(actualRowNumbers, Matchers.is(2));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Tiffany'");
			Assert.assertThat(actualRowNumbers, Matchers.is(1));
		}
	}



	@Test
	public void canMergeDatabase() throws Exception {
		//given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");

			createTable(session, executionMonitor, table);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/insert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/merge.csv");
			rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));

			final MergeParameters mergeParameters = new MergeParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput, new String[] {"username"}, new String[] {"userid"});

			//when
			dbWriter.merge(executionMonitor, table, mergeParameters);

			//TODO ORACLE MERGE PROBLEMS
			//then
			if (DBType.ORACLE.equals(m_type)) {
				int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
				Assert.assertThat(actualRowNumbers, Matchers.is(5));

				actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah'");
				Assert.assertThat(actualRowNumbers, Matchers.is(2));
			}else {
				int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
				Assert.assertThat(actualRowNumbers, Matchers.is(6));

				actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah'");
				Assert.assertThat(actualRowNumbers, Matchers.is(3));
			}
		}
	}

	@Test
	public void canMergeDatabase_WithPrimaryKeyProblemsInTheSameBatch() throws Exception {
		//given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");

			createTable(session, executionMonitor, table);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/insert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/batch/mergeWithDoubleInsertion.csv");
			rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));

			final MergeParameters mergeParameters = new MergeParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput, new String[] {"username"}, new String[] {"userid"});

			//when
			dbWriter.merge(executionMonitor, table, mergeParameters);

			//TODO ORACLE MERGE PROBLEMS
			//then
			if (DBType.ORACLE.equals(m_type)) {
				int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
				Assert.assertThat(actualRowNumbers, Matchers.is(5));

				actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah'");
				Assert.assertThat(actualRowNumbers, Matchers.is(1));
			}else {
				int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
				Assert.assertThat(actualRowNumbers, Matchers.is(6));

				actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah'");
				Assert.assertThat(actualRowNumbers, Matchers.is(2));
			}
		}
	}

	private void createTable(final DBSession session, final ExecutionMonitor executionMonitor, final DBTableName table)
			throws CanceledExecutionException, SQLException {

		final org.knime.database.structure.DBColumn userIdColumn = new org.knime.database.structure.DBColumn("userid", "INTEGER", false);
		final org.knime.database.structure.DBColumn userNameColumn = new org.knime.database.structure.DBColumn("username", "varchar(20)", false);
		final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] { userIdColumn, userNameColumn };

		final CreateTableParameters tableParameters = CreateTableParameters.builder(table, dbColumns,
				new DBKey[] {new DBKey("primarykey",new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

		final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
		structureManipulator.createTable(executionMonitor, tableParameters);

	}

}
