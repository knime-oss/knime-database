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

package org.knime.database.api;

import static org.knime.database.api.DataTableFromCSV.createDataTableMockFromCSV;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.impl.DBTableName;
import org.knime.database.api.impl.DefaultDBStatementGenerator;
import org.knime.database.api.impl.DefaultDBStatementManipulator;
import org.knime.database.api.impl.writer.DefaultDBWriter;
import org.knime.database.connection.DBConnectionManager;
import org.knime.database.test.AbstractDBTest;
import org.knime.database.test.db.H2Database;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.converter.DefaultKNIME2DBTypeConverter;
import org.knime.database.types.converter.numeric.DBTypeConverterInteger;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;
import org.mockito.AdditionalAnswers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"boxing", "javadoc","unchecked"})
public class DefaultDBWriterDBTest extends AbstractDBTest {

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Rule
	public ExpectedException thrown= ExpectedException.none();

	@Mock
	private ExecutionMonitor m_executionMonitor;

	@Mock
	private DBTableName m_dbTable;

	@Mock
	private RowInput m_rowInput;

	@Mock
	private InsertParameters m_insertParameters;

	@Mock
	private DeleteParameters m_deleteParameters;

	@Mock
	private UpdateParameters m_updateParameters;

	@Mock
	private MergeParameters m_mergeParameters;

	@Mock
	private KNIMEDBProperties knimeDBProperties;

	@Mock
	private DMLStatusListener m_dmlStatusListener;

	@Mock
	private DMLWarningListener m_dmlWarningListener;

	private Connection m_connection;

	@Mock
	private DBConnectionManager m_dbConnectionManager;

	private DBWriter createWriter() throws SQLException {
		final DefaultDBTypeConverterRegistry converterRegistry = new DefaultDBTypeConverterRegistry();
		final KNIME2DBTypeConverterFactory[] knime2DBConverterFactories = {new DBTypeConverterInteger(), new DefaultKNIME2DBTypeConverter()};
		converterRegistry.add(knime2DBConverterFactories);
        final KNIMEDBProperties dbprops = new KNIMEDBProperties(1, "", new SQLQuery("SELECT"));

        final DBStatementManipulator dbStatementManipulator = new DefaultDBStatementManipulator();
		final DBStatementGenerator dbStatementGenerator = new DefaultDBStatementGenerator(dbStatementManipulator);

        Mockito.when(m_dbConnectionManager.getConnection()).thenReturn(m_connection);

		return new DefaultDBWriter(m_dbConnectionManager, dbprops, converterRegistry, dbStatementGenerator);
	}



	private void mockCommonParameters(final DataTableFromCSV dataTableFromCSV) throws InterruptedException {
		final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
		final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

		Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
		Mockito.when(m_rowInput.poll()).thenAnswer(AdditionalAnswers.returnsElementsOf(dataRowList));
		Mockito.when(m_dbTable.getName()).thenReturn("users");
		Mockito.when(m_dbTable.getSchemaName()).thenReturn("");
	}

	private void commonInsertInit() throws SQLException, IOException, InterruptedException {
		final String script = "CREATE TABLE asd (id NUMBER(8), CONSTRAINT asd_pk PRIMARY KEY (id)); CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, asd NUMBER(8),  CONSTRAINT users_pk PRIMARY KEY (userid),CONSTRAINT asd_fk FOREIGN KEY (asd) REFERENCES asd(id)); INSERT INTO asd VALUES(1);";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/insert.csv");
		mockCommonParameters(dataTableFromCSV);
	}

	@Test
	public void canInsertRowsToH2Database_whenModeIsBatchWithoutFailOnError() throws Exception {
		//given
		commonInsertInit();

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);

		//then
		int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(5));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username='Steve'");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}

	@Test
	public void canInsertRowsToH2Database_whenModeIsSingleWithoutFailOnError() throws Exception {
		//given
		commonInsertInit();

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(1);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);

		//then
		int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(5));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username='Steve'");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}


	@Test(expected = SQLException.class)
	public void failOnInsertRowsToH2Database_whenModeIsBatchWithFailOnError() throws Exception{
		commonInsertInit();

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(true);

		final DBWriter dbWriter = createWriter();

		//when
		try {
			dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);
		}catch(final SQLException e) {
			final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(0));

			throw e;
		}
	}



	@Test(expected = SQLException.class)
	public void failOnInsertRowsToH2Database_whenThereIsAnInvalidColumn() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20), CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/insertInvalidColumn.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);

	}

	@Test(expected = CanceledExecutionException.class)
	public void canInsertRowsUntilErrorToH2Database_whenModeIsBatchAndExecutionCanceledWithoutFailOnError() throws Exception {
		//given
		commonInsertInit();

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		Mockito.doNothing().doNothing().doNothing().doThrow(CanceledExecutionException.class).when(m_executionMonitor).checkCanceled();

		//when
		try {
			dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);
		}catch(final CanceledExecutionException e) {
			final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(3));
			throw e;
		}
	}

	@Test(expected = CanceledExecutionException.class)
	public void failInsertRowsToH2Database_whenModeIsBatchAndExecutionCanceledWithFailOnError() throws Exception {
		//given
		commonInsertInit();

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(true);

		final DBWriter dbWriter = createWriter();

		Mockito.doNothing().doNothing().doNothing().doThrow(CanceledExecutionException.class).when(m_executionMonitor).checkCanceled();

		//when
		try {
			dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);
		}catch(final CanceledExecutionException e) {
			final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(0));
			throw e;
		}
	}

	@Test
	public void canDeleteFromH2Database_whenModeIsBatch() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20)); " +
						      "INSERT INTO users(userid, username) VALUES(2, 'Sarah'); "+
							  "INSERT INTO users(userid, username) VALUES(1, 'John'); ";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/delete.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_deleteParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_deleteParameters.batchSize()).thenReturn(10);
		Mockito.when(m_deleteParameters.whereColumns()).thenReturn(new String[] {"userid", "username"});

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.delete(m_executionMonitor, m_dbTable, m_deleteParameters);

		//then
		final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}

	@Test
	public void canDeleteFromH2Database_whenModeisSingle() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20)); " +
						      "INSERT INTO users(userid, username) VALUES(2, 'Sarah'); "+
							  "INSERT INTO users(userid, username) VALUES(1, 'John'); ";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/delete.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_deleteParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_deleteParameters.batchSize()).thenReturn(1);
		Mockito.when(m_deleteParameters.whereColumns()).thenReturn(new String[] {"userid", "username"});

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.delete(m_executionMonitor, m_dbTable, m_deleteParameters);

		//then
		final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}

	@Test(expected=ExecutionException.class)
	public void failDeleteFromH2Database_whenInterruptTheRowPollingWithoutFailOnError() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20)); " +
						      "INSERT INTO users(userid, username) VALUES(2, 'Sarah'); "+
							  "INSERT INTO users(userid, username) VALUES(1, 'John'); ";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/delete.csv");

		Mockito.when(m_deleteParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_deleteParameters.batchSize()).thenReturn(1);
		Mockito.when(m_deleteParameters.whereColumns()).thenReturn(new String[] {"userid", "username"});
		Mockito.when(m_deleteParameters.failOnError()).thenReturn(false);

		final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
		final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();
		Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
		Mockito.when(m_rowInput.poll()).thenReturn(dataRowList.get(0), dataRowList.get(1)).thenThrow(InterruptedException.class);
		Mockito.when(m_dbTable.getName()).thenReturn("users");
		Mockito.when(m_dbTable.getSchemaName()).thenReturn("");

		final DBWriter dbWriter = createWriter();

		//when
		try {
			dbWriter.delete(m_executionMonitor, m_dbTable, m_deleteParameters);
		}catch(final ExecutionException e){
			//then
			final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(1));
			throw e;
		}
	}

	@Test(expected=ExecutionException.class)
	public void failDeleteFromH2Database_whenInterruptTheRowPollingWithFailOnError() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20)); " +
						      "INSERT INTO users(userid, username) VALUES(2, 'Sarah'); "+
							  "INSERT INTO users(userid, username) VALUES(1, 'John'); ";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/delete.csv");

		Mockito.when(m_deleteParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_deleteParameters.batchSize()).thenReturn(1);
		Mockito.when(m_deleteParameters.whereColumns()).thenReturn(new String[] {"userid", "username"});
		Mockito.when(m_deleteParameters.failOnError()).thenReturn(true);

		final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
		final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();
		Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
		Mockito.when(m_rowInput.poll()).thenReturn(dataRowList.get(0), dataRowList.get(1)).thenThrow(InterruptedException.class);
		Mockito.when(m_dbTable.getName()).thenReturn("users");
		Mockito.when(m_dbTable.getSchemaName()).thenReturn("");

		final DBWriter dbWriter = createWriter();

		//when
		try {
			dbWriter.delete(m_executionMonitor, m_dbTable, m_deleteParameters);
		}catch(final ExecutionException e){
			//then
			final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(2));
			throw e;
		}

	}


	@Test
	public void canUpdateH2Database() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20), age NUMBER(2), weight NUMBER(3), height NUMBER(3)); " +
							  "INSERT INTO users(userid, username, age, weight, height) VALUES(1, 'John', 22, 70, 170); " +
							  "INSERT INTO users(userid, username, age, weight, height) VALUES(2, 'Steve', 25, 80, 170); " +
							  "INSERT INTO users(userid, username, age, weight, height) VALUES(3, 'Sarah', 30, 60, 160);";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/update.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_updateParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_updateParameters.batchSize()).thenReturn(10);
		Mockito.when(m_updateParameters.whereColumns()).thenReturn(new String[] {"height"});
		Mockito.when(m_updateParameters.setColumns()).thenReturn(new String[] {"weight", "age"});

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.update(m_executionMonitor, m_dbTable, m_updateParameters);

		//then
		int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE age = 26 and weight=75");
		Assert.assertThat(actualRowNumbers, Matchers.is(2));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah' and height=160");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}



	private void commonMergeDatabaseInit() throws Exception {
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20), age NUMBER(2), weight NUMBER(3), height NUMBER(3), CONSTRAINT users_pk PRIMARY KEY (userid)); " +
				  "INSERT INTO users(userid, username, age, weight, height) VALUES(1, 'John', 22, 70, 170); " +
				  "INSERT INTO users(userid, username, age, weight, height) VALUES(2, 'Steve', 25, 80, 175); " +
				  "INSERT INTO users(userid, username, age, weight, height) VALUES(3, 'Sarah', 30, 60, 160);";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/merge.csv");
		mockCommonParameters(dataTableFromCSV);
	}


	@Test
	public void canMergeH2Database_whenModeisBatch() throws Exception {
		//given
		commonMergeDatabaseInit();

		Mockito.when(m_mergeParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_mergeParameters.batchSize()).thenReturn(3);
		Mockito.when(m_mergeParameters.whereColumns()).thenReturn(new String[] {"username", "height"});
		Mockito.when(m_mergeParameters.setColumns()).thenReturn(new String[] {"weight", "age", "userid"});
		Mockito.when(m_insertParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.merge(m_executionMonitor, m_dbTable, m_mergeParameters);

		//then
		int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(4));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Monica'");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'John' and weight = 75");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}

	@Test
	public void canMergeH2Database_whenModeIsSingle() throws Exception {
		//given
		commonMergeDatabaseInit();

		Mockito.when(m_mergeParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_mergeParameters.batchSize()).thenReturn(1);
		Mockito.when(m_mergeParameters.whereColumns()).thenReturn(new String[] {"username", "height"});
		Mockito.when(m_mergeParameters.setColumns()).thenReturn(new String[] {"weight", "age", "userid"});
		Mockito.when(m_insertParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.merge(m_executionMonitor, m_dbTable, m_mergeParameters);

		//then
		int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(4));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Monica'");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'John' and weight = 75");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}

	@Test(expected = SQLException.class)
	public void failMerge_whenSetColumnsAreEmpty() throws Exception {
		//given
		commonMergeDatabaseInit();

		Mockito.when(m_mergeParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_mergeParameters.batchSize()).thenReturn(2);
		Mockito.when(m_mergeParameters.whereColumns()).thenReturn(new String[] {});
		Mockito.when(m_mergeParameters.setColumns()).thenReturn(new String[] {"weight", "age", "userid"});
		Mockito.when(m_mergeParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.merge(m_executionMonitor, m_dbTable, m_mergeParameters);
	}

	@Test(expected = SQLException.class)
	public void failMerge_whenWhereColumnsAreEmpty() throws Exception {
		//given
		commonMergeDatabaseInit();

		Mockito.when(m_mergeParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_mergeParameters.batchSize()).thenReturn(2);
		Mockito.when(m_mergeParameters.whereColumns()).thenReturn(new String[] {"username", "height"});
		Mockito.when(m_mergeParameters.setColumns()).thenReturn(new String[] {});
		Mockito.when(m_mergeParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		//when

		dbWriter.merge(m_executionMonitor, m_dbTable, m_mergeParameters);
	}

	@Test
	public void canSendStatusesAndWarnings_whenInsertBatchModeWithoutFailOnError() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20), CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/insertDuplicateErrors.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		dbWriter.addStatusListener(m_dmlStatusListener);
		dbWriter.addWarningListener(m_dmlWarningListener);

		//when
		final DMLResult dmlResult = dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);

		//then
		final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(8));

		verify(m_dmlStatusListener, times(5)).accept(any(DMLStatus[].class));
		verify(m_dmlWarningListener, times(3)).accept(any(DMLWarning.class));

		Assert.assertThat(dmlResult.hasWarning(), Matchers.is(true));
		Assert.assertThat(dmlResult.getWarning().length, Matchers.is(3));
	}

	@Test(expected=SQLException.class)
	public void canSendStatusesAndWarnings_whenInsertBatchModeWithFailOnError() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20), CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/insertDuplicateErrors.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(true);

		final DBWriter dbWriter = createWriter();

		dbWriter.addStatusListener(m_dmlStatusListener);
		dbWriter.addWarningListener(m_dmlWarningListener);

		//when
		try {
			dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);
		}catch (final SQLException e) {
			final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(0));

			verify(m_dmlStatusListener, times(2)).accept(any(DMLStatus[].class));
			verify(m_dmlWarningListener, times(1)).accept(any(DMLWarning.class));

			throw e;
		}
	}

	@Test
	public void canSendStatusesAndWarnings_whenInsertSingleMode() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20), CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/insertDuplicateErrors.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(1);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		dbWriter.addStatusListener(m_dmlStatusListener);
		dbWriter.addWarningListener(m_dmlWarningListener);

		//when
		final DMLResult dmlResult = dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);

		//then
		final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(8));

		verify(m_dmlStatusListener, times(8)).accept(any(DMLStatus[].class));
		verify(m_dmlWarningListener, times(6)).accept(any(DMLWarning.class));

		Assert.assertThat(dmlResult.hasWarning(), Matchers.is(true));
		Assert.assertThat(dmlResult.getWarning().length, Matchers.is(6));
	}


	@Test
	public void sendValidStatusesAndWarnings_whenInsertBatchMode() throws Exception {
		//given
		final String script = "CREATE TABLE asd (id NUMBER(8), CONSTRAINT asd_pk PRIMARY KEY (id)); "
							+ "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, asd NUMBER(8),  CONSTRAINT users_pk PRIMARY KEY (userid),CONSTRAINT asd_fk FOREIGN KEY (asd) REFERENCES asd(id)); "
							+ "INSERT INTO asd VALUES(1);";


		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/insertExceptions.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(false);

		final DBWriter dbWriter = createWriter();

		final ArgumentCaptor<DMLStatus[]> dmlStatusCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

		dbWriter.addStatusListener(m_dmlStatusListener);
		dbWriter.addWarningListener(m_dmlWarningListener);

		//when
		final DMLResult dmlResult = dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);

		//then
		final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(7));

		verify(m_dmlStatusListener, times(5)).accept(dmlStatusCaptor.capture());
		verify(m_dmlWarningListener, times(5)).accept(any(DMLWarning.class));

		final List<DMLStatus[]> capturedStatuses = dmlStatusCaptor.getAllValues();

		Assert.assertThat(capturedStatuses.get(0)[0].getNoOfRowsAffected(), Matchers.is(1L));
		Assert.assertThat(capturedStatuses.get(0)[1].getNoOfRowsAffected(), Matchers.is(1L));
		Assert.assertThat(capturedStatuses.get(0)[2].getWarning().getMessage(), Matchers.containsString("ASD_FK"));

		Assert.assertThat(capturedStatuses.get(1)[0].getNoOfRowsAffected(), Matchers.is(1L));
		Assert.assertThat(capturedStatuses.get(1)[1].getWarning().getMessage(), Matchers.containsString("Unique index or primary key violation"));
		Assert.assertThat(capturedStatuses.get(1)[2].getNoOfRowsAffected(), Matchers.is(1L));

		Assert.assertThat(capturedStatuses.get(2)[1].getWarning().getMessage(), Matchers.containsString("ASD_FK"));
		Assert.assertThat(capturedStatuses.get(2)[1].getWarning().getMessage(), Matchers.containsString("ASD_FK"));
		Assert.assertThat(capturedStatuses.get(2)[2].getWarning().getMessage(), Matchers.containsString("Unique index or primary key violation"));

		Assert.assertThat(capturedStatuses.get(3)[0].getNoOfRowsAffected(), Matchers.is(1L));
		Assert.assertThat(capturedStatuses.get(3)[1].getWarning().getMessage(), Matchers.containsString("ASD_FK"));
		Assert.assertThat(capturedStatuses.get(3)[2].getNoOfRowsAffected(), Matchers.is(1L));

		Assert.assertThat(capturedStatuses.get(4)[0].getWarning().getMessage(), Matchers.containsString("Unique index or primary key violation"));
		Assert.assertThat(capturedStatuses.get(4)[1].getNoOfRowsAffected(), Matchers.is(1L));

		Assert.assertThat(dmlResult.hasWarning(), Matchers.is(true));
		Assert.assertThat(dmlResult.getWarning().length, Matchers.is(5));
	}

	@Test
	public void isConnectionClosed_whenDeleteAndModeisSingle() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20)); " +
						      "INSERT INTO users(userid, username) VALUES(2, 'Sarah'); "+
							  "INSERT INTO users(userid, username) VALUES(1, 'John'); ";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/delete.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_deleteParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_deleteParameters.batchSize()).thenReturn(1);
		Mockito.when(m_deleteParameters.whereColumns()).thenReturn(new String[] {"userid", "username"});

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.delete(m_executionMonitor, m_dbTable, m_deleteParameters);

		//then
		Assert.assertTrue(m_connection.isClosed());
	}

	@Test(expected=SQLException.class)
	public void isConnectionClosed_whenInsertBatchModeWithFailOnError() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20), CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/insertDuplicateErrors.csv");
		mockCommonParameters(dataTableFromCSV);

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_insertParameters.failOnError()).thenReturn(true);

		final DBWriter dbWriter = createWriter();

		//when
		try {
			dbWriter.insert(m_executionMonitor, m_dbTable, m_insertParameters);
		}catch (final SQLException e) {
			Assert.assertTrue(m_connection.isClosed());
			throw e;
		}
	}


}
