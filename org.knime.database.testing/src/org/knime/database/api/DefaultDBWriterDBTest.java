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

import java.sql.Connection;
import java.sql.SQLException;

import org.hamcrest.Matchers;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.impl.DefaultDBStatementManipulator;
import org.knime.database.api.impl.DefaultDBWriter;
import org.knime.database.api.impl.DefaultDBWriter.DMLMethodCreator;
import org.knime.database.api.impl.DefaultDMLMethodCreator;
import org.knime.database.connection.DBConnectionManager;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.test.H2Database;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.converter.DefaultKNIME2DBTypeConverter;
import org.knime.database.types.converter.numeric.DBTypeConverterInteger;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

public class DefaultDBWriterDBTest {

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Mock
	private ExecutionMonitor m_executionMonitor;

	@Mock
	private DBSchemaObject m_dbSchemaObject;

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
	KNIMEDBProperties knimeDBProperties;

	private Connection m_connection;

	private H2Database m_database;

	@Mock
	private DBConnectionManager m_dbConnectionManager;

	@Before
	public void setUp() throws SQLException {

	}

	@After
	public void tearDown() throws SQLException {
		if (m_database != null) {
			m_database.dispose();
		}
	}

	private DBWriter createWriter() throws SQLException {
		final DefaultDBTypeConverterRegistry converterRegistry = new DefaultDBTypeConverterRegistry();
		final KNIME2DBTypeConverterFactory[] knime2DBConverterFactories = {new DBTypeConverterInteger(), new DefaultKNIME2DBTypeConverter()};
		converterRegistry.add(knime2DBConverterFactories);
        final KNIMEDBProperties dbprops = new KNIMEDBProperties(1, "", new SQLQuery("SELECT"));

        final DBStatementManipulator dbStatementManipulator = new DefaultDBStatementManipulator();
        final DMLMethodCreator dmlMethodCreator = new DefaultDMLMethodCreator(dbStatementManipulator);
        Mockito.when(m_dbConnectionManager.getConnection()).thenReturn(m_connection);

		return new DefaultDBWriter(m_dbConnectionManager, dbprops, converterRegistry, dmlMethodCreator);
	}


	@Test
	public void canInsertRowsToH2Database() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataColumnSpec[] dataColumnSpec = DataTableSpec.createColumnSpecs(new String[]{"username", "userid"}, new DataType[]{ DataType.getType(StringCell.class), DataType.getType(IntCell.class) } );
		final DataTableSpec dataTableSpec = new DataTableSpec(dataColumnSpec);

		Mockito.when(m_insertParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_insertParameters.batchSize()).thenReturn(3);
		Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
		final DataCell[] dataCellArrayJohn = {new StringCell("John"), new IntCell(1)};
		final DataCell[] dataCellArraySarah = {new StringCell("Sarah"), new IntCell(2)};
		Mockito.when(m_rowInput.poll()).thenReturn(new DefaultRow("0", dataCellArrayJohn), new DefaultRow("1", dataCellArraySarah), null);

		Mockito.when(m_dbSchemaObject.getName()).thenReturn("users");
		Mockito.when(m_dbSchemaObject.getSchemaName()).thenReturn("schemaName");


		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.insert(m_executionMonitor, m_dbSchemaObject, m_insertParameters);

		//then
		final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");

		Assert.assertThat(actualRowNumbers, Matchers.is(2));
	}

	@Test
	public void canDeleteFromH2Database() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20)); INSERT INTO users(userid, username) VALUES(1, 'John'); INSERT INTO users(userid, username) VALUES(2, 'Sarah');";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataColumnSpec[] dataColumnSpec = DataTableSpec.createColumnSpecs(new String[]{"username", "other" , "userid"}, new DataType[]{ DataType.getType(StringCell.class), DataType.getType(IntCell.class) , DataType.getType(IntCell.class)} );
		final DataTableSpec dataTableSpec = new DataTableSpec(dataColumnSpec);

		Mockito.when(m_deleteParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_deleteParameters.batchSize()).thenReturn(10);
		Mockito.when(m_deleteParameters.whereColumns()).thenReturn(new String[] {"userid", "username"});
		Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
		final DataCell[] dataCellArrayJohn = {new StringCell("John"), new IntCell(2) , new IntCell(1)};
		Mockito.when(m_rowInput.poll()).thenReturn(new DefaultRow("0", dataCellArrayJohn), null);

		Mockito.when(m_dbSchemaObject.getName()).thenReturn("users");
		Mockito.when(m_dbSchemaObject.getSchemaName()).thenReturn("schemaName");

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.delete(m_executionMonitor, m_dbSchemaObject, m_deleteParameters);

		//then
		final int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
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

		final DataColumnSpec[] dataColumnSpec = DataTableSpec.createColumnSpecs(new String[]{"username", "height", "other" , "age", "weight"},
																				new DataType[]{ DataType.getType(StringCell.class),
																								DataType.getType(IntCell.class),
																								DataType.getType(StringCell.class),
																								DataType.getType(IntCell.class),
																								DataType.getType(IntCell.class)} );
		final DataTableSpec dataTableSpec = new DataTableSpec(dataColumnSpec);

		Mockito.when(m_updateParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_updateParameters.batchSize()).thenReturn(10);
		Mockito.when(m_updateParameters.whereColumns()).thenReturn(new String[] {"height"});
		Mockito.when(m_updateParameters.setColumns()).thenReturn(new String[] {"weight", "age"});
		Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
		final DataCell[] dataCellArrayJohn = {new StringCell("John"), new IntCell(170), new StringCell("other"), new IntCell(26), new IntCell(75)};
		final DataCell[] dataCellArraySarah = {new StringCell("Sarah"), new IntCell(165), new StringCell("other"), new IntCell(26), new IntCell(75)};
		Mockito.when(m_rowInput.poll()).thenReturn(new DefaultRow("0", dataCellArrayJohn), new DefaultRow("1", dataCellArraySarah),  null);

		Mockito.when(m_dbSchemaObject.getName()).thenReturn("users");
		Mockito.when(m_dbSchemaObject.getSchemaName()).thenReturn("schemaName");

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.update(m_executionMonitor, m_dbSchemaObject, m_updateParameters);

		//then
		int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE age = 26 and weight=75");
		Assert.assertThat(actualRowNumbers, Matchers.is(2));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Sarah' and height=160");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}



	@Test
	public void canMergeH2Database() throws Exception {
		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20), age NUMBER(2), weight NUMBER(3), height NUMBER(3)); " +
							  "INSERT INTO users(userid, username, age, weight, height) VALUES(1, 'John', 22, 70, 170); " +
							  "INSERT INTO users(userid, username, age, weight, height) VALUES(2, 'Steve', 25, 80, 175); " +
							  "INSERT INTO users(userid, username, age, weight, height) VALUES(3, 'Sarah', 30, 60, 160);";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_connection = m_database.connect();

		final DataColumnSpec[] dataColumnSpec = DataTableSpec.createColumnSpecs(new String[]{"username", "height", "other" , "age", "weight"},
																				new DataType[]{ DataType.getType(StringCell.class),
																								DataType.getType(IntCell.class),
																								DataType.getType(StringCell.class),
																								DataType.getType(IntCell.class),
																								DataType.getType(IntCell.class)} );
		final DataTableSpec dataTableSpec = new DataTableSpec(dataColumnSpec);

		Mockito.when(m_mergeParameters.getRowInput()).thenReturn(m_rowInput);
		Mockito.when(m_mergeParameters.batchSize()).thenReturn(2);
		Mockito.when(m_mergeParameters.whereColumns()).thenReturn(new String[] {"username", "height"});
		Mockito.when(m_mergeParameters.setColumns()).thenReturn(new String[] {"weight", "age"});
		Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
		final DataCell[] dataCellArrayJohn = {new StringCell("John"), new IntCell(170), new StringCell("other"), new IntCell(26), new IntCell(75)};
		final DataCell[] dataCellArraySarah = {new StringCell("Monica"), new IntCell(165), new StringCell("other"), new IntCell(26), new IntCell(75)};
		Mockito.when(m_rowInput.poll()).thenReturn(new DefaultRow("0", dataCellArrayJohn), new DefaultRow("1", dataCellArraySarah), new DefaultRow("1", dataCellArraySarah),  null);

		Mockito.when(m_dbSchemaObject.getName()).thenReturn("users");
		Mockito.when(m_dbSchemaObject.getSchemaName()).thenReturn("schemaName");

		final DBWriter dbWriter = createWriter();

		//when
		dbWriter.merge(m_executionMonitor, m_dbSchemaObject, m_mergeParameters);

		//then
		int actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users");
		Assert.assertThat(actualRowNumbers, Matchers.is(4));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'Monica'");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));

		actualRowNumbers = m_database.getValidator().queryRowNumbers("SELECT * FROM users WHERE username = 'John' and weight = 75");
		Assert.assertThat(actualRowNumbers, Matchers.is(1));
	}

}
