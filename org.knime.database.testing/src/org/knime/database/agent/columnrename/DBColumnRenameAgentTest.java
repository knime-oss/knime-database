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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            // when
            final SQLQuery renamedQuery = session.getAgent(DBColumnRename.class).createRenamedQuery(query,
                new String[]{"vendorid", "incomeday", "incomeamount"}, Collections.emptyMap());

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(null);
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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            // when
            final SQLQuery renamedQuery = session.getAgent(DBColumnRename.class).createRenamedQuery(query,
                new String[]{"vendorid", "incomeday", "incomeamount"},
                Collections.singletonMap("vendorid", "myNewColumnName"));

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(null);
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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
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
            try (Connection connection = session.getConnectionProvider().getConnection(null);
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
