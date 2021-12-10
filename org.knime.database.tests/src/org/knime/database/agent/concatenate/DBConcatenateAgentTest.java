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

package org.knime.database.agent.concatenate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.agent.concatenate.impl.DBConcatenateQueryParameters;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;

@SuppressWarnings("javadoc")
public class DBConcatenateAgentTest extends AbstractParametrizedDBTest {

    private static List<Object[]> readRows(final ResultSet rs, final int numberOfColumns) throws SQLException {
        final List<Object[]> values = new ArrayList<>();

        while (rs.next()) {
            final Object[] row = new Object[numberOfColumns];
            for (int i = 0; i < numberOfColumns; i++) {
                row[i] = rs.getObject(i + 1);
            }
            values.add(row);
        }
        return values;
    }

    @SuppressWarnings("unchecked")
    private static <T> List<T> getColumn(final List<Object[]> rows, final int columnIndex) {
        final List<T> result = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            result.add((T)rows.get(i)[columnIndex]);
        }

        return result;
    }

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    /**
     * @param testsetName
     * @param database
     */
    public DBConcatenateAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canExecuteHasIntersectOfColumns_withIntersectOfColumns() throws Exception {
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final Set<String> customerColumns = new LinkedHashSet<>();
            customerColumns.add("customer_id");
            customerColumns.add("customer_name");
            customerColumns.add("customer_country");

            final Set<String> orderColumns = new LinkedHashSet<>();
            orderColumns.add("order_id");
            orderColumns.add("customer_id");
            orderColumns.add("order_amount");

            final DBConcatenate agent = session.getAgent(DBConcatenate.class);
            final boolean result = agent.hasIntersectOfColumns(List.of(customerColumns, orderColumns));

            assertThat(result, CoreMatchers.is(true));
        }
    }

    @Test
    public void canExecuteHasIntersectOfColumns_withoutIntersectOfColumns() throws Exception {
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final Set<String> customerColumns = new LinkedHashSet<>();
            customerColumns.add("customer_id");
            customerColumns.add("customer_name");
            customerColumns.add("customer_country");

            final Set<String> orderColumns = new LinkedHashSet<>();
            orderColumns.add("order_id");
            orderColumns.add("order_amount");

            final DBConcatenate agent = session.getAgent(DBConcatenate.class);
            final boolean result = agent.hasIntersectOfColumns(List.of(customerColumns, orderColumns));

            assertThat(result, CoreMatchers.is(false));
        }
    }

    @Test
    public void canGenerateConcatenateStatement_withUnionOfColumns_withUnionAllOfRows() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            prepareData(session, executionMonitor, false);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery customerQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("customer"));
            final SQLQuery orderQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("orders"));

            final Set<String> customerColumns = new LinkedHashSet<>();
            customerColumns.add("customer_id");
            customerColumns.add("customer_name");
            customerColumns.add("customer_country");

            final Set<String> orderColumns = new LinkedHashSet<>();
            orderColumns.add("order_id");
            orderColumns.add("customer_id");
            orderColumns.add("order_amount");

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, false,
                List.of(customerColumns, orderColumns), List.of(customerQuery, orderQuery));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final ResultSetMetaData metaData = rs.getMetaData();

                final int columnCount = metaData.getColumnCount();
                assertThat(columnCount, CoreMatchers.is(5));

                final List<String> resultColumns = List.of(metaData.getColumnName(1), metaData.getColumnName(2),
                    metaData.getColumnName(3), metaData.getColumnName(4), metaData.getColumnName(5));

                assertThat(resultColumns,
                    contains("customer_id", "customer_name", "customer_country", "order_id", "order_amount"));

                final List<Object[]> rows = readRows(rs, columnCount);
                assertThat(rows.size(), CoreMatchers.is(11));

                final List<Integer> customerIds = getColumn(rows, 0);
                assertThat(customerIds, containsInAnyOrder(1, 2, 3, 4, 5, 2, 4, 5, 1, 3, 2));
            }
        }
    }

    @Test
    public void canGenerateConcatenateStatement_withUnionOfColumns_withUnionOfRows() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            prepareData(session, executionMonitor, false);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery customerQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("customer"));
            final SQLQuery orderQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("orders"));

            final Set<String> customerColumns = new LinkedHashSet<>();
            customerColumns.add("customer_id");
            customerColumns.add("customer_name");
            customerColumns.add("customer_country");

            final Set<String> orderColumns = new LinkedHashSet<>();
            orderColumns.add("order_id");
            orderColumns.add("customer_id");
            orderColumns.add("order_amount");

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, true,
                List.of(customerColumns, orderColumns), List.of(customerQuery, orderQuery));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final ResultSetMetaData metaData = rs.getMetaData();

                final int columnCount = metaData.getColumnCount();
                assertThat(columnCount, CoreMatchers.is(5));

                final List<String> resultColumns = List.of(metaData.getColumnName(1), metaData.getColumnName(2),
                    metaData.getColumnName(3), metaData.getColumnName(4), metaData.getColumnName(5));

                assertThat(resultColumns,
                    contains("customer_id", "customer_name", "customer_country", "order_id", "order_amount"));

                final List<Object[]> rows = readRows(rs, columnCount);
                assertThat(rows.size(), CoreMatchers.is(11));

                final List<Integer> customerIds = getColumn(rows, 0);
                assertThat(customerIds, containsInAnyOrder(1, 2, 3, 4, 5, 2, 4, 5, 1, 3, 2));
            }
        }
    }

    @Test
    public void canGenerateConcatenateStatement_withIntersectOfColumns_withUnionAllOfRows() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            prepareData(session, executionMonitor, false);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery customerQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("customer"));
            final SQLQuery orderQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("orders"));

            final Set<String> customerColumns = new LinkedHashSet<>();
            customerColumns.add("customer_id");
            customerColumns.add("customer_name");
            customerColumns.add("customer_country");

            final Set<String> orderColumns = new LinkedHashSet<>();
            orderColumns.add("order_id");
            orderColumns.add("customer_id");
            orderColumns.add("order_amount");

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(true, false,
                List.of(customerColumns, orderColumns), List.of(customerQuery, orderQuery));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final ResultSetMetaData metaData = rs.getMetaData();

                final int columnCount = metaData.getColumnCount();
                assertThat(columnCount, CoreMatchers.is(1));

                final List<String> resultColumns = List.of(metaData.getColumnName(1));

                assertThat(resultColumns, contains("customer_id"));

                final List<Object[]> rows = readRows(rs, columnCount);
                assertThat(rows.size(), CoreMatchers.is(11));

                final List<Integer> customerIds = getColumn(rows, 0);
                assertThat(customerIds, containsInAnyOrder(1, 2, 3, 4, 5, 2, 4, 5, 1, 3, 2));
            }
        }
    }

    @Test
    public void canGenerateConcatenateStatement_withIntersectOfColumns_withUnionOfRows() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            prepareData(session, executionMonitor, false);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery customerQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("customer"));
            final SQLQuery orderQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("orders"));

            final Set<String> customerColumns = new LinkedHashSet<>();
            customerColumns.add("customer_id");
            customerColumns.add("customer_name");
            customerColumns.add("customer_country");

            final Set<String> orderColumns = new LinkedHashSet<>();
            orderColumns.add("order_id");
            orderColumns.add("customer_id");
            orderColumns.add("order_amount");

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(true, true,
                List.of(customerColumns, orderColumns), List.of(customerQuery, orderQuery));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final ResultSetMetaData metaData = rs.getMetaData();

                final int columnCount = metaData.getColumnCount();
                assertThat(columnCount, CoreMatchers.is(1));

                final List<String> resultColumns = List.of(metaData.getColumnName(1));

                assertThat(resultColumns, contains("customer_id"));

                final List<Object[]> rows = readRows(rs, columnCount);
                assertThat(rows.size(), CoreMatchers.is(5));

                final List<Integer> customerIds = getColumn(rows, 0);
                assertThat(customerIds, containsInAnyOrder(1, 2, 3, 4, 5));
            }
        }
    }

    @Test
    public void canGenerateConcatenateStatement_withUnionOfColumns_withUnionAllOfRows_withMultipleTables() throws Exception {
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            prepareData(session, executionMonitor, true);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery customerQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("customer"));
            final SQLQuery orderQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("orders"));
            final SQLQuery dailyIncomeQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final Set<String> customerColumns = new LinkedHashSet<>();
            customerColumns.add("customer_id");
            customerColumns.add("customer_name");
            customerColumns.add("customer_country");

            final Set<String> orderColumns = new LinkedHashSet<>();
            orderColumns.add("order_id");
            orderColumns.add("customer_id");
            orderColumns.add("order_amount");

            final Set<String> dailyIncomeColumns = new LinkedHashSet<>();
            dailyIncomeColumns.add("vendorid");
            dailyIncomeColumns.add("incomeday");
            dailyIncomeColumns.add("incomeamount");

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, false,
                List.of(customerColumns, orderColumns, dailyIncomeColumns), List.of(customerQuery, orderQuery, dailyIncomeQuery));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final ResultSetMetaData metaData = rs.getMetaData();

                final int columnCount = metaData.getColumnCount();
                assertThat(columnCount, CoreMatchers.is(8));
            }
        }
    }

    private void prepareData(final DBSession session, final ExecutionMonitor executionMonitor,
        final boolean readDailyIncomeTable)
        throws InvalidSettingsException, IOException, SQLException, CanceledExecutionException, ExecutionException {

        DefaultDBTable table = new DefaultDBTable("customer");

        final DBColumn[] columns1 =
            {new DBColumn("customer_id", "INTEGER", false), new DBColumn("customer_name", "varchar(20)", false),
                new DBColumn("customer_country", "varchar(20)", false)};
        CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns1, new DBUniqueConstraint[0]).build();
        final DBStructureManipulator manipulator = session.getAgent(DBStructureManipulator.class);
        manipulator.createTable(executionMonitor, tableParams);
        DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "customer.csv");
        final UIParameters uiParameters = new UIParameters(3, false);
        InputData inputData = dataTableFromCSV.getInputDataForWriter();

        InsertParameters insertParameters = new InsertParameters(uiParameters, inputData,
            new String[]{"customer_id", "customer_name", "customer_country"}, createKnimeToExternalMapping());

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);
        int actualRowNumbers = getValidator().queryRowNumbers("customer", "");
        assertThat(actualRowNumbers, Matchers.is(5));

        table = new DefaultDBTable("orders");

        final DBColumn[] columns2 = {new DBColumn("order_id", "INTEGER", false),
            new DBColumn("customer_id", "INTEGER", false), new DBColumn("order_amount", "INTEGER", false)};
        tableParams = CreateTableParameters.builder(table, columns2, new DBUniqueConstraint[0]).build();
        manipulator.createTable(executionMonitor, tableParams);

        dataTableFromCSV = createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "order.csv");
        inputData = dataTableFromCSV.getInputDataForWriter();
        insertParameters = new InsertParameters(uiParameters, inputData,
            new String[]{"order_id", "customer_id", "order_amount"}, createKnimeToExternalMapping());

        dbWriter.insert(executionMonitor, table, insertParameters);
        actualRowNumbers = getValidator().queryRowNumbers("orders", "");
        assertThat(actualRowNumbers, Matchers.is(6));

        if (readDailyIncomeTable) {
            table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns3 = {new DBColumn("vendorid", "varchar(10)", false),
                new DBColumn("incomeday", "varchar(10)", false), new DBColumn("incomeamount", "INTEGER", false)};
            tableParams = CreateTableParameters.builder(table, columns3, new DBUniqueConstraint[0]).build();
            manipulator.createTable(executionMonitor, tableParams);

            dataTableFromCSV = createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");
            inputData = dataTableFromCSV.getInputDataForWriter();
            insertParameters = new InsertParameters(uiParameters, inputData,
                new String[]{"vendorid", "incomeday", "incomeamount"}, createKnimeToExternalMapping());

            dbWriter.insert(executionMonitor, table, insertParameters);
            actualRowNumbers = getValidator().queryRowNumbers("dailyincome", "");
            assertThat(actualRowNumbers, Matchers.is(28));
        }
    }
}
