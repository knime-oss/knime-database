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

package org.knime.database.api.foreverydatabase.writer;

import static org.knime.database.api.DataTableFromCSV.createDataTableMockFromCSV;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.DBSession;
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
public class DefaultDBWriterDBTest_SingleMode  extends AbstractParametrizedDBTest {


	private final static int BATCH_SIZE = 1;
	private final static boolean FAIL_ON_ERROR = false;

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Rule
	public ExpectedException thrown= ExpectedException.none();

	@Mock
	private RowInput m_rowInput;

	public DefaultDBWriterDBTest_SingleMode(final String testsetName, final Database<?> database) {
		super(testsetName, database);
	}

	@Test
	public void canInsertRowsToDatabase() throws Exception {
		//given
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			final org.knime.database.structure.DBColumn userIdColumn = new org.knime.database.structure.DBColumn("userid", "INTEGER", false);
			final org.knime.database.structure.DBColumn userNameColumn = new org.knime.database.structure.DBColumn("username", "varchar(20)", false);
			final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] { userIdColumn, userNameColumn };

			final CreateTableParameters tableParameters = CreateTableParameters.builder(table, dbColumns,
					new DBKey[] {new DBKey("primarykey",new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/simpleInsert.csv");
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
	public void canDeleteFromDatabase() throws Exception {
		//given
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			final org.knime.database.structure.DBColumn userIdColumn = new org.knime.database.structure.DBColumn("userid", "INTEGER", false);
			final org.knime.database.structure.DBColumn userNameColumn = new org.knime.database.structure.DBColumn("username", "varchar(20)", false);
			final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] { userIdColumn, userNameColumn };

			final CreateTableParameters tableParameters = CreateTableParameters.builder(table, dbColumns,
					new DBKey[] {new DBKey("primarykey",new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/simpleInsert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/delete.csv");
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
	public void canDeleteFromDatabase_whenInterruptTheRowPolling() throws Exception {
		//given
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			final org.knime.database.structure.DBColumn userIdColumn = new org.knime.database.structure.DBColumn("userid", "INTEGER", false);
			final org.knime.database.structure.DBColumn userNameColumn = new org.knime.database.structure.DBColumn("username", "varchar(20)", false);
			final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] { userIdColumn, userNameColumn };

			final CreateTableParameters tableParameters = CreateTableParameters.builder(table, dbColumns,
					new DBKey[] {new DBKey("primarykey",new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/simpleInsert.csv");
			final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			final Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/delete.csv");

			final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
			final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();
			Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
			Mockito.when(m_rowInput.poll()).thenReturn(dataRowList.get(0), dataRowList.get(1)).thenThrow(InterruptedException.class);

			final DeleteParameters deleteParameters = new DeleteParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, m_rowInput, new String[] {"userid", "username"});
			//when
			try {
				dbWriter.delete(executionMonitor, table, deleteParameters);
			}catch(final ExecutionException e){
				//then
				final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
				Assert.assertThat(actualRowNumbers, Matchers.is(4));
				throw e;
			}
		}
	}


	@Test
	public void canUpdateDatabase() throws Exception {
		//given
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			final org.knime.database.structure.DBColumn userIdColumn = new org.knime.database.structure.DBColumn("userid", "INTEGER", false);
			final org.knime.database.structure.DBColumn userNameColumn = new org.knime.database.structure.DBColumn("username", "varchar(20)", false);
			final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] { userIdColumn, userNameColumn };

			final CreateTableParameters tableParameters = CreateTableParameters.builder(table, dbColumns,
					new DBKey[] {new DBKey("primarykey",new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/simpleInsert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/update.csv");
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
		}
	}


	@Test
	public void canMergeDatabase() throws Exception {
		//given
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)){

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			DBWriterTestHelper.addConvertersToTheGivenTypeConverterRegistry(session.getTypeConverterRegistry());

			final DBTableName table = new DBTableName("users", "");
			final org.knime.database.structure.DBColumn userIdColumn = new org.knime.database.structure.DBColumn("userid", "INTEGER", false);
			final org.knime.database.structure.DBColumn userNameColumn = new org.knime.database.structure.DBColumn("username", "varchar(20)", false);
			final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] { userIdColumn, userNameColumn };

			final CreateTableParameters tableParameters = CreateTableParameters.builder(table, dbColumns,
					new DBKey[] {new DBKey("primarykey",new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/simpleInsert.csv");
			DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			Optional<Long> rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));
			final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput);

			final DBWriter dbWriter = session.getDBWriter();

			dbWriter.insert(executionMonitor, table, insertParameters);

			dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterfunctional/single/merge.csv");
			rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			rowCount = Optional.of(new Long(dataTableFromCSV.getDataRows().size()));

			final MergeParameters mergeParameters = new MergeParameters(BATCH_SIZE, FAIL_ON_ERROR, rowCount, rowInput, new String[] {"username"}, new String[] {"userid"});

			//when
			dbWriter.merge(executionMonitor, table, mergeParameters);

			//then
			int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(6));

			actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah'");
			Assert.assertThat(actualRowNumbers, Matchers.is(3));
		}
	}

}
