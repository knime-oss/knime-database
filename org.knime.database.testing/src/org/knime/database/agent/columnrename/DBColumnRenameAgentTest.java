/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.columnrename;

import static org.junit.Assert.assertThat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.hamcrest.CoreMatchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

@SuppressWarnings("javadoc")
public class DBColumnRenameAgentTest extends AbstractParametrizedDBTest {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    public DBColumnRenameAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canReturnTheOriginalQuery_whenNoRenamedColumnsFound() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            // when
            final SQLQuery renamedQuery = session.getAgent(DBColumnRename.class).createRenamedQuery(query,
                new String[]{"vendorid", "incomeday", "incomeamount"}, Collections.emptyMap());

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(renamedQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertThat(metadata.getColumnLabel(1), CoreMatchers.containsString("vendorid"));
                assertThat(metadata.getColumnLabel(2), CoreMatchers.containsString("incomeday"));
                assertThat(metadata.getColumnLabel(3), CoreMatchers.containsString("incomeamount"));
            }
        }
    }

    @Test
    public void canReturnTheOriginalQuery_withOneRenamedColumn() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            // when
            final SQLQuery renamedQuery = session.getAgent(DBColumnRename.class).createRenamedQuery(query,
                new String[]{"vendorid", "incomeday", "incomeamount"},
                Collections.singletonMap("vendorid", "myNewColumnName"));

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(renamedQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertThat(metadata.getColumnLabel(1), CoreMatchers.containsString("myNewColumnName"));
                assertThat(metadata.getColumnLabel(2), CoreMatchers.containsString("incomeday"));
                assertThat(metadata.getColumnLabel(3), CoreMatchers.containsString("incomeamount"));
            }
        }
    }

    @Test
    public void canReturnTheOriginalQuery_withAllRenamedColumns() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final Map<String, String> renamedColumns = new HashMap<>();
            renamedColumns.put("vendorid", "myNewColumnName");
            renamedColumns.put("incomeday", "column1");
            renamedColumns.put("incomeamount", "newcolumn");

            // when
            final SQLQuery renamedQuery = session.getAgent(DBColumnRename.class).createRenamedQuery(query,
                new String[]{"vendorid", "incomeday", "incomeamount"}, renamedColumns);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(renamedQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertThat(metadata.getColumnLabel(1), CoreMatchers.containsString("myNewColumnName"));
                assertThat(metadata.getColumnLabel(2), CoreMatchers.containsString("column1"));
                assertThat(metadata.getColumnLabel(3), CoreMatchers.containsString("newcolumn"));
            }
        }
    }

}
