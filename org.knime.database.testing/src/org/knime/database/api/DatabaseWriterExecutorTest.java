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

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.impl.writer.DefaultDMLStatusAndWarningSender;
import org.knime.database.api.impl.writer.DefaultDatabaseWriterExecutor;
import org.knime.database.api.impl.writer.ExecutionData;
import org.knime.database.api.impl.writer.FillProperties;
import org.knime.database.test.AbstractDBTest;
import org.knime.database.test.db.H2Database;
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
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;
import org.mockito.AdditionalAnswers;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc","boxing"})
public class DatabaseWriterExecutorTest extends AbstractDBTest{


	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Mock
	private ExecutionData m_executionData;

	@Mock
	private RowInput m_rowInput;

	private FillProperties m_fillProperties;

	private KNIMEDBProperties m_knimeDbProps;

	private ExecutionMonitor m_executionMonitor;

	private Connection m_connection;

	private void initCommonParameters(final DataTableFromCSV dataTableFromCSV) throws InterruptedException {
		final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
		final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

		Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
		Mockito.when(m_rowInput.poll()).thenAnswer(AdditionalAnswers.returnsElementsOf(dataRowList));

		m_knimeDbProps = new KNIMEDBProperties(1, "", new SQLQuery("SELECT"));
		m_executionMonitor = new ExecutionMonitor();
	}

	@Test
	public void canExecuteInsertQueryToDatabase_whenFailOnErrorIsFalse() throws IOException, SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();
		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterexecutor/singleInsertWithProblem.csv");
		initCommonParameters(dataTableFromCSV);
		m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, false, new SQLQuery("INSERT INTO users (username, userid) VALUES (? , ? )"));

		final DBTypeConverterRegistry dbTypeConverterRegistry = getDBTypeConverterRegistryWithFactories();
		m_fillProperties = new FillProperties(dbTypeConverterRegistry, m_knimeDbProps, m_rowInput);

		final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

		final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

		//when
		databaseWriterExecutor.execute(m_executionData, m_fillProperties,dmlStatusAndWarningSender);

		//then
		final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(2));

		Assert.assertTrue(m_executionData.getPreparedStatement().isClosed());
	}

	@Test(expected=SQLException.class)
	public void canExecuteInsertQueryToDatabase_whenFailOnErrorIsTrue() throws IOException, SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();
		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterexecutor/singleInsertWithProblem.csv");
		initCommonParameters(dataTableFromCSV);
		m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, true, new SQLQuery("INSERT INTO users (username, userid) VALUES (? , ? )"));

		final DBTypeConverterRegistry dbTypeConverterRegistry = getDBTypeConverterRegistryWithFactories();
		m_fillProperties = new FillProperties(dbTypeConverterRegistry, m_knimeDbProps, m_rowInput);

		final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

		final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

		//when
		try {
			databaseWriterExecutor.execute(m_executionData, m_fillProperties,dmlStatusAndWarningSender);
		}catch (final SQLException e) {
			//then
			final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
			Assert.assertThat(actualRowNumbers, Matchers.is(0));

			throw e;
		}

	}

	@Test(expected=SQLException.class)
	public void isPreparedStatementisClosed_whenFailOnErrorIsTrue() throws IOException, SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();
		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterexecutor/singleInsertWithProblem.csv");
		initCommonParameters(dataTableFromCSV);
		m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, true, new SQLQuery("INSERT INTO users (username, userid) VALUES (? , ? )"));

		final DBTypeConverterRegistry dbTypeConverterRegistry = getDBTypeConverterRegistryWithFactories();
		m_fillProperties = new FillProperties(dbTypeConverterRegistry, m_knimeDbProps, m_rowInput);

		final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

		final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

		//when
		try {
			databaseWriterExecutor.execute(m_executionData, m_fillProperties,dmlStatusAndWarningSender);
		}catch (final SQLException e) {
			//then
			Assert.assertTrue(m_executionData.getPreparedStatement().isClosed());
			throw e;
		}


	}


	@Test
	public void isPreparedStatementResourceClosed_whenInsertInSingleMode() throws IOException, SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();
		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterexecutor/singleInsert.csv");
		initCommonParameters(dataTableFromCSV);
		m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, true, new SQLQuery("INSERT INTO users (username, userid) VALUES (? , ? )"));

		final DBTypeConverterRegistry dbTypeConverterRegistry = getDBTypeConverterRegistryWithFactories();
		m_fillProperties = new FillProperties(dbTypeConverterRegistry, m_knimeDbProps, m_rowInput);

		final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

		final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

		//when
		databaseWriterExecutor.execute(m_executionData, m_fillProperties,dmlStatusAndWarningSender);

		//then
		Assert.assertTrue(m_executionData.getPreparedStatement().isClosed());
	}


	@Test
	public void isPreparedStatementResourcesClosed_whenMergeInBatchMode() throws IOException, SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid)); "+
							  "INSERT INTO users (username, userid) VALUES ('Sarah' , 1)";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();
		final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/databasewriterexecutor/batchMerge.csv");
		initCommonParameters(dataTableFromCSV);
		m_executionData = new ExecutionData(m_connection, m_executionMonitor, 2, true, new SQLQuery("UPDATE users SET username = ? WHERE userid = ?") ,
				new SQLQuery("INSERT INTO users (username, userid) VALUES (? , ? )"));

		final DBTypeConverterRegistry dbTypeConverterRegistry = getDBTypeConverterRegistryWithFactories();
		m_fillProperties = new FillProperties(dbTypeConverterRegistry, m_knimeDbProps, m_rowInput, new String[] {"username", "userid"});

		final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

		final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

		//when
		databaseWriterExecutor.execute(m_executionData, m_fillProperties,dmlStatusAndWarningSender);

		//then
		Assert.assertTrue(m_executionData.getPreparedStatement().isClosed());
		Assert.assertTrue(m_executionData.getInsertForMergePreparedStatement().isClosed());
	}

	private DBTypeConverterRegistry getDBTypeConverterRegistryWithFactories() {

		final DBTypeConverterRegistry dbTypeConverterRegistry = new DefaultDBTypeConverterRegistry();

		//FIXME typeregister add converters somewhere else, and binary converter const param
		dbTypeConverterRegistry.add( new KNIME2DBTypeConverterFactory[] {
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

		 return dbTypeConverterRegistry;
	}


}
