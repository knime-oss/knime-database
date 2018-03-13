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

package org.knime.database.functional;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.hamcrest.Matchers.is;

import java.sql.SQLException;

import org.junit.Assert;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.agent.structuremanipulator.DropTableParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.mockito.Matchers;
import org.mockito.Mockito;

@SuppressWarnings("javadoc")
public class DropTableFunctionalTest extends AbstractParametrizedDBTest {

    public DropTableFunctionalTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canDropTable() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final CreateTableParameters tableParameters = createTableParameters(table);

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DBStructureManipulator structureManipulator = session.getAgent().getDBStructureManipulator();

            structureManipulator.createTable(executionMonitor, tableParameters);

            Assert.assertThat(getValidator().hasTable(userTable), is(TRUE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, false, false);
            structureManipulator.dropTable(executionMonitor, parameters);

            // then
            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));
        }
    }

    private CreateTableParameters createTableParameters(final DefaultDBTable table) {
        final DBColumn[] dbColumns = new DBColumn[]{new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", false)};

        return CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).build();
    }

    @Test
    public void canDropTableWithCascade() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final CreateTableParameters tableParameters = createTableParameters(table);

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DBStructureManipulator structureManipulator = session.getAgent().getDBStructureManipulator();

            structureManipulator.createTable(executionMonitor, tableParameters);

            Assert.assertThat(getValidator().hasTable(userTable), is(TRUE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, true, false);
            structureManipulator.dropTable(executionMonitor, parameters);

            // then
            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));
        }
    }

    @Test
    public void canDropTableWithFailIfNotExists() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final CreateTableParameters tableParameters = createTableParameters(table);

            final ExecutionMonitor executionMonitor = Mockito.spy(new ExecutionMonitor());
            final DBStructureManipulator structureManipulator = session.getAgent().getDBStructureManipulator();

            structureManipulator.createTable(executionMonitor, tableParameters);

            Assert.assertThat(getValidator().hasTable(userTable), is(TRUE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, false, true);
            structureManipulator.dropTable(executionMonitor, parameters);

            // then
            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));
            Mockito.verify(executionMonitor).setMessage(Matchers.contains("successfully dropped"));
        }
    }

    @Test
    public void canDropTable_whenTableNotExists() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");

            final ExecutionMonitor executionMonitor = Mockito.spy(new ExecutionMonitor());
            final DBStructureManipulator structureManipulator = session.getAgent().getDBStructureManipulator();

            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, false, false);
            structureManipulator.dropTable(executionMonitor, parameters);

            // then
            Mockito.verify(executionMonitor).setMessage(Matchers.contains("does not exist in database"));
        }
    }

    @Test(expected = SQLException.class)
    public void shouldThrowException_whenDropTableWithFailIfNotExists_andTableNotExists() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");

            final DBStructureManipulator structureManipulator = session.getAgent().getDBStructureManipulator();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, false, true);
            structureManipulator.dropTable(executionMonitor, parameters);
        }
    }

}
