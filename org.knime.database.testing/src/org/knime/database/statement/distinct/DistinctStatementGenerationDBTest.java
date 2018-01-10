/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.statement.distinct;

import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.sql.ResultSet;
import java.sql.Statement;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.agent.session.CloseableDBSession;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.api.writer.DBWriter;
import org.knime.database.api.writer.InsertParameters;
import org.knime.database.metadata.model.DBTableName;
import org.knime.database.statement.DefaultDBStatementGenerator;
import org.knime.database.statement.pivot.DefaultPivotStatementGenerator;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.knime.database.writer.DefaultRowInput;

/**
 * 
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
@SuppressWarnings({ "javadoc", "boxing" })
public class DistinctStatementGenerationDBTest extends AbstractParametrizedDBTest {

	/**
	 * Constructor for class PivotStatementGeneratorTest.
	 * 
	 * @param testsetName
	 * @param database
	 */
	public DistinctStatementGenerationDBTest(String testsetName, Database<?> database) {
		super(testsetName, database);
	}

	@Test (expected=IllegalArgumentException.class)	
	public void failToGenerateDistinctStatement_WithoutColumn() throws Exception {
		// given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			SQLQuery query = new SQLQuery("SELECT * FROM users");

			final PivotStatementGenerator pivotStatementGenerator = new DefaultPivotStatementGenerator();
			DefaultDBStatementGenerator generator = new DefaultDBStatementGenerator(session.getDBStatementManipulator(), pivotStatementGenerator);

			// when
			generator.createDistinctSelectFromQuery(query);				
		}
	}
	
	@Test
	public void canGenerateDistinctStatement_WithOneColumn() throws Exception {
		// given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			DBTableName table = new DBTableName("users");

			DBColumn[] columns = { new DBColumn("name", "varchar(10)", true), new DBColumn("age", "INTEGER", true) };
			CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBKey[] {}).build();
			ExecutionMonitor executionMonitor = new ExecutionMonitor();
			session.getDBStructureManipulator().createTable(executionMonitor, tableParams);

			DBStatementManipulator statementManipulator = session.getDBStatementManipulator();
			SQLQuery query = new SQLQuery("SELECT * FROM " + statementManipulator.quoteIdentifier("users"));

			final PivotStatementGenerator pivotStatementGenerator = new DefaultPivotStatementGenerator();
			DefaultDBStatementGenerator generator = new DefaultDBStatementGenerator(session.getDBStatementManipulator(), pivotStatementGenerator);

			final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/distinct/insert.csv");
			final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			final InsertParameters insertParameters = new InsertParameters(3, false, rowInput);

			final DBWriter dbWriter = session.getDBWriter();
			dbWriter.insert(executionMonitor, table, insertParameters);
			int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
			Assert.assertThat(actualRowNumbers, Matchers.is(5));

			// when
			SQLQuery distinctQuery = generator.createDistinctSelectFromQuery(query, "name");

			// then			
			String countQuery = String.format("SELECT COUNT(*) FROM ( %s ) T", distinctQuery.getQuery());
			
			try (Statement stmt = session.getConnection().createStatement(); ResultSet rs = stmt.executeQuery(countQuery);) {
				rs.next();
				int count = rs.getInt(1);
				Assert.assertThat(count, Matchers.is(2));				
			}
		}
	}
	
	@Test
	public void canGenerateDistinctStatement_WithMoreThanOneColumns() throws Exception {
		// given
		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			DBTableName table = new DBTableName("users");

			DBColumn[] columns = { new DBColumn("name", "varchar(10)", true), new DBColumn("age", "INTEGER", true) };
			CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBKey[] {}).build();
			ExecutionMonitor executionMonitor = new ExecutionMonitor();
			session.getDBStructureManipulator().createTable(executionMonitor, tableParams);

			DBStatementManipulator statementManipulator = session.getDBStatementManipulator();
			SQLQuery query = new SQLQuery("SELECT * FROM " + statementManipulator.quoteIdentifier("users"));

			final PivotStatementGenerator pivotStatementGenerator = new DefaultPivotStatementGenerator();
			DefaultDBStatementGenerator generator = new DefaultDBStatementGenerator(session.getDBStatementManipulator(), pivotStatementGenerator);

			final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src/csv/distinct/insert.csv");
			final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
			final InsertParameters insertParameters = new InsertParameters(3, false, rowInput);

			final DBWriter dbWriter = session.getDBWriter();
			dbWriter.insert(executionMonitor, table, insertParameters);
			int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
			Assert.assertThat(actualRowNumbers, Matchers.is(5));

			// when
			SQLQuery distinctQuery = generator.createDistinctSelectFromQuery(query, "name", "age");

			// then			
			String countQuery = String.format("SELECT COUNT(*) FROM ( %s ) T", distinctQuery.getQuery());
			
			try (Statement stmt = session.getConnection().createStatement(); ResultSet rs = stmt.executeQuery(countQuery);) {
				rs.next();
				int count = rs.getInt(1);
				Assert.assertThat(count, Matchers.is(4));				
			}
		}
	}
	
}
