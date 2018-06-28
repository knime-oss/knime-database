/**
 * 
 */
package org.knime.database.agent.columnfilter;

import static org.hamcrest.CoreMatchers.equalTo;
import static org.junit.Assert.assertThat;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;

/**
 * @author Gal_Rubinstein
 *
 */
@SuppressWarnings({"javadoc", "boxing"})
public class DBColumnFilterTest extends AbstractParametrizedDBTest {

    public DBColumnFilterTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void whenFilteringTwoColumns_thenTheColumnCountIsTwo() throws Exception {
        countTest(Arrays.asList(new String[]{"vendorid", "incomeday"}), 2);
    }

    @Test(expected = InvalidSettingsException.class)
    public void whenFilteringColumnListIsEmpty_thenThrowAnException() throws Exception {
        countTest(new ArrayList<>(), 3);
    }

    @Test
    public void whenFilteringColumns_thenTheColumnNamesAreCorrect() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {
            DefaultDBTable dbTable = getTable(session);
            DBSQLDialect dialect = session.getDialect();
            List<String> columnList = Arrays.asList(new String[]{"vendorid", "incomeday"});
            String fullSelect =
                String.format("%sFROM %s", dialect.dataManipulation().selectAll(), dialect.delimitTable(dbTable));
            DBColumnFilterParameters columnFilterParameters =
                new DBColumnFilterParameters(columnList, new SQLQuery(fullSelect));
            // when
            SQLQuery filtereQuery =
                session.getAgent(DBColumnFilter.class).createColumnFilteringQuery(columnFilterParameters);
            // then
            try (Connection connection = session.getConnectionProvider().getConnection(new ExecutionMonitor());
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(filtereQuery.getQuery());) {

                final ResultSetMetaData metadata = rs.getMetaData();
                final int columnCount = metadata.getColumnCount();
                for (int i = 1; i <= columnCount; i++) {
                    final String columnName = metadata.getColumnLabel(i);
                    assertThat(columnList.stream().filter(cn -> columnName.toLowerCase().contains(cn)).count(),
                        equalTo(1L));
                }

            }
        }
    }

    private void countTest(final List<String> filteredColumns, final int expect) throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {
            DefaultDBTable dbTable = getTable(session);
            DBSQLDialect dialect = session.getDialect();
            String fullSelect =
                String.format("%sFROM %s", dialect.dataManipulation().selectAll(), dialect.delimitTable(dbTable));
            DBColumnFilterParameters columnFilterParameters =
                new DBColumnFilterParameters(filteredColumns, new SQLQuery(fullSelect));
            // when
            SQLQuery filtereQuery =
                session.getAgent(DBColumnFilter.class).createColumnFilteringQuery(columnFilterParameters);
            // then
            try (Connection connection = session.getConnectionProvider().getConnection(new ExecutionMonitor());
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(filtereQuery.getQuery());) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();
                assertThat(columnCount, equalTo(expect));

            }
        }
    }

    private static DefaultDBTable getTable(final DBSession session)
        throws CanceledExecutionException, SQLException, ExecutionException, IOException {
        final DefaultDBTable table = new DefaultDBTable("dailyincome");
        createTable(session, table);
        return table;
    }

    private static void createTable(final DBSession session, final DefaultDBTable table)
        throws CanceledExecutionException, SQLException {
        final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
            new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
        DBTestHelper.createTable(session, table, columns);
    }

}
