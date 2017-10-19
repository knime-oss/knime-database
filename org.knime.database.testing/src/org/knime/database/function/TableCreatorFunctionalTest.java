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

			Assert.assertThat(m_database.getValidator().hasTable("user_table"), is(FALSE));

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();

			final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("user_table", "");
			final org.knime.database.structure.DBColumn[] dbColumns = new DBColumn[] {
					new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", false) };

			final CreateTableParameters tableParameters = CreateTableParameters
					.builder(dbSchemaObject, dbColumns, new DBKey[0]).build();
			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			// when
			structureManipulator.createTable(executionMonitor, tableParameters);

			// then
			final Map<DBType, String> expectedTableNames = new HashMap<>();
			{
				expectedTableNames.put(DBType.H2, "USER_TABLE");
				expectedTableNames.put(DBType.ORACLE, "USER_TABLE");
				expectedTableNames.put(DBType.IBM_DB2, "USER_TABLE");
			}
			Assert.assertThat(m_database.getValidator().hasTable(expectedTableNames.getOrDefault(m_type, "user_table")),
					is(TRUE));
		}
	}

}
