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

package org.knime.database.function;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.hamcrest.Matchers.is;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.DBSession;
import org.knime.database.api.DBType;
import org.knime.database.api.impl.DefaultDBSchemaObject;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.test.AbstractParametrizedDBTest;
import org.knime.database.test.DBSessionTestHelper;
import org.knime.database.test.Database;

@SuppressWarnings("javadoc")
public class TableCreatorFunctionalTest extends AbstractParametrizedDBTest {

	public TableCreatorFunctionalTest(final String testsetName, final Database<?> database) {
		super(testsetName, database);
	}

	@Test
	public void canCreateSimpleTable() throws Exception {
		// given
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			final String userTable = "user_table";

			Assert.assertThat(m_database.getValidator().hasTable(userTable), is(FALSE));

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();

			final DBSchemaObject schemaObject = new DefaultDBSchemaObject(userTable, "");
			final org.knime.database.structure.DBColumn[] dbColumns = new DBColumn[] {
					new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", false) };

			final CreateTableParameters tableParameters = CreateTableParameters
					.builder(schemaObject, dbColumns, new DBKey[0]).build();
			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			// when
			structureManipulator.createTable(executionMonitor, tableParameters);

			// then
			Assert.assertThat(m_validator.hasTable(userTable), is(TRUE));
		}
	}

	@Test
	public void canCreateTableWithPrimaryKey() throws Exception {
		// given
		final String tableWithPK = "table_with_pk";
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			Assert.assertThat(m_database.getValidator().hasTable(tableWithPK), is(FALSE));

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();

			final DBSchemaObject schemaObject = new DefaultDBSchemaObject(tableWithPK, "");
			final org.knime.database.structure.DBColumn[] dbColumns = new DBColumn[] {
					new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true) };

			final CreateTableParameters tableParameters = CreateTableParameters.builder(schemaObject, dbColumns,
					new DBKey[] { new DBKey("pk01", Collections.singleton(dbColumns[0]), true) }).build();
			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			// when
			structureManipulator.createTable(executionMonitor, tableParameters);

			// then
			final Map<DBType, String> expectedTableNames = new HashMap<>();
			{
				expectedTableNames.put(DBType.H2, "TABLE_WITH_PK");
				expectedTableNames.put(DBType.ORACLE, "TABLE_WITH_PK");
				expectedTableNames.put(DBType.IBM_DB2, "TABLE_WITH_PK");
			}
			Assert.assertThat(m_validator.hasTable(expectedTableNames.getOrDefault(m_type, tableWithPK)), is(TRUE));
		}
	}

	@Test
	public void canCreateTemporaryTable() throws Exception {
		// given
		final String tempTable = "temp_table";
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			Assert.assertThat(m_database.getValidator().hasTable(tempTable), is(FALSE));

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();

			final DBSchemaObject schemaObject = new DefaultDBSchemaObject(tempTable, "");
			final org.knime.database.structure.DBColumn[] dbColumns = new DBColumn[] {
					new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true) };

			final CreateTableParameters tableParameters = CreateTableParameters
					.builder(schemaObject, dbColumns, new DBKey[0]).withTemporary(true).build();
			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			// when
			structureManipulator.createTable(executionMonitor, tableParameters);

			// then
			if (DBType.H2.equals(m_type) || DBType.ORACLE.equals(m_type)) {
				Assert.assertThat(m_validator.hasTable(tempTable), is(TRUE));
			} else {
				m_logger.warnWithFormat("Can't test the creation of Temporary Table in case of the %s", m_type);
			}
		}
	}

	@Test
	public void canHandleIfNotExistsCase() throws Exception {
		// given
		final String userTable = "user_table";
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			Assert.assertThat(m_database.getValidator().hasTable(userTable), is(FALSE));

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();

			final DBSchemaObject schemaObject = new DefaultDBSchemaObject(userTable, "");
			final org.knime.database.structure.DBColumn[] dbColumns = new DBColumn[] {
					new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true) };

			final CreateTableParameters.Builder builder = CreateTableParameters.builder(schemaObject, dbColumns,
					new DBKey[0]);
			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			structureManipulator.createTable(executionMonitor, builder.build());

			Assert.assertThat(m_database.getValidator().hasTable(userTable), is(TRUE));

			// when
			structureManipulator.createTable(executionMonitor, builder.withIfNotExists(true).build());

			// then
			final Map<DBType, String> expectedTableNames = new HashMap<>();
			{
				expectedTableNames.put(DBType.H2, "USER_TABLE");
				expectedTableNames.put(DBType.ORACLE, "USER_TABLE");
				expectedTableNames.put(DBType.IBM_DB2, "USER_TABLE");
			}
			Assert.assertThat(m_validator.hasTable(expectedTableNames.getOrDefault(m_type, userTable)), is(TRUE));
		}
	}

}
