/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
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
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

@SuppressWarnings("javadoc")
public class DropTableFunctionalTest extends AbstractParametrizedDBTest {

    public DropTableFunctionalTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canDropTable() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final CreateTableParameters tableParameters = createTableParameters(table);

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            structureManipulator.createTable(executionMonitor, tableParameters);

            Assert.assertThat(getValidator().hasTable(userTable), is(TRUE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, false, false);
            structureManipulator.dropTable(executionMonitor, parameters);

            // then
            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));
        }
    }

    private static CreateTableParameters createTableParameters(final DefaultDBTable table) {
        final DBColumn[] dbColumns =
            new DBColumn[]{new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", false)};

        return CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).build();
    }

    @Test
    public void canDropTableWithCascade() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final CreateTableParameters tableParameters = createTableParameters(table);

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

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
        final ExecutionMonitor executionMonitor = Mockito.spy(new ExecutionMonitor());
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final CreateTableParameters tableParameters = createTableParameters(table);

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            structureManipulator.createTable(executionMonitor, tableParameters);

            Assert.assertThat(getValidator().hasTable(userTable), is(TRUE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, false, true);
            structureManipulator.dropTable(executionMonitor, parameters);

            // then
            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));
            Mockito.verify(executionMonitor).setMessage(ArgumentMatchers.contains("successfully dropped"));
        }
    }

    @Test
    public void canDropTable_whenTableNotExists() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = Mockito.spy(new ExecutionMonitor());
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, false, false);
            structureManipulator.dropTable(executionMonitor, parameters);

            // then
            Mockito.verify(executionMonitor).setMessage(ArgumentMatchers.contains("does not exist in database"));
        }
    }

    @Test(expected = SQLException.class)
    public void shouldThrowException_whenDropTableWithFailIfNotExists_andTableNotExists() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final String userTable = "user_table";
            final DefaultDBTable table = new DefaultDBTable(userTable, "");

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));

            // when
            final DropTableParameters parameters = new DropTableParameters(table, false, true);
            structureManipulator.dropTable(executionMonitor, parameters);
        }
    }

}
