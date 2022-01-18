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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataType;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBColumn;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;

@SuppressWarnings("javadoc")
public class DBConcatenateAgentTest extends AbstractParametrizedDBTest {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    /**
     * Constructor for class DBConcatenateAgentTest.
     *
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

            final DBColumn[] customerColumns = getCustomerColumns();
            final DBColumn[] orderColumns = getOrderColumns();

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, false,
                List.of(getConcatenateObject("", customerColumns), getConcatenateObject("", orderColumns)));

            final DBConcatenate agent = session.getAgent(DBConcatenate.class);
            final boolean result = agent.hasIntersectOfColumns(parameters);
            assertThat(result, CoreMatchers.is(true));
        }
    }

    @Test
    public void canExecuteHasIntersectOfColumns_withoutIntersectOfColumns() throws Exception {
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DBColumn[] customerColumns = getCustomerColumns();
            final DBColumn[] incomeColumns = getIncomeColumns();

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, false,
                List.of(getConcatenateObject("", customerColumns), getConcatenateObject("", incomeColumns)));

            final DBConcatenate agent = session.getAgent(DBConcatenate.class);
            final boolean result = agent.hasIntersectOfColumns(parameters);

            assertThat(result, CoreMatchers.is(false));
        }
    }

    @Test
    public void canGenerateConcatenateStatement_withUnionOfColumns_withUnionAllOfRows() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DBSQLDialect dialect = session.getDialect();

            final DBColumn[] customerColumns = getCustomerColumns();
            final DBColumn[] orderColumns = getOrderColumns();

            final int loadedCustomers =
                prepareData(session, executionMonitor, customerColumns, "customer", "customer.csv");
            assertThat(loadedCustomers, Matchers.is(5));

            final int loadedOrders = prepareData(session, executionMonitor, orderColumns, "orders", "order.csv");
            assertThat(loadedOrders, Matchers.is(6));

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, false,
                List.of(getConcatenateObject("SELECT * FROM " + dialect.delimit("customer"), customerColumns),
                    getConcatenateObject("SELECT * FROM " + dialect.delimit("orders"), orderColumns)));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final List<String> resultColumns = getColumnNames(rs.getMetaData());
                final int columnCount = resultColumns.size();

                assertThat(columnCount, CoreMatchers.is(5));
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
            final DBSQLDialect dialect = session.getDialect();

            final DBColumn[] customerColumns = getCustomerColumns();
            final DBColumn[] orderColumns = getOrderColumns();

            final int loadedCustomers =
                prepareData(session, executionMonitor, customerColumns, "customer", "customer.csv");
            assertThat(loadedCustomers, Matchers.is(5));

            final int loadedOrders = prepareData(session, executionMonitor, orderColumns, "orders", "order.csv");
            assertThat(loadedOrders, Matchers.is(6));

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, true,
                List.of(getConcatenateObject("SELECT * FROM " + dialect.delimit("customer"), customerColumns),
                    getConcatenateObject("SELECT * FROM " + dialect.delimit("orders"), orderColumns)));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final List<String> resultColumns = getColumnNames(rs.getMetaData());
                final int columnCount = resultColumns.size();

                assertThat(columnCount, CoreMatchers.is(5));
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
            final DBSQLDialect dialect = session.getDialect();

            final DBColumn[] customerColumns = getCustomerColumns();
            final DBColumn[] orderColumns = getOrderColumns();

            final int loadedCustomers =
                prepareData(session, executionMonitor, customerColumns, "customer", "customer.csv");
            assertThat(loadedCustomers, Matchers.is(5));

            final int loadedOrders = prepareData(session, executionMonitor, orderColumns, "orders", "order.csv");
            assertThat(loadedOrders, Matchers.is(6));

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(true, false,
                List.of(getConcatenateObject("SELECT * FROM " + dialect.delimit("customer"), customerColumns),
                    getConcatenateObject("SELECT * FROM " + dialect.delimit("orders"), orderColumns)));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final List<String> resultColumns = getColumnNames(rs.getMetaData());
                final int columnCount = resultColumns.size();

                assertThat(columnCount, CoreMatchers.is(1));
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
            final DBSQLDialect dialect = session.getDialect();

            final DBColumn[] customerColumns = getCustomerColumns();
            final DBColumn[] orderColumns = getOrderColumns();

            final int loadedCustomers =
                prepareData(session, executionMonitor, customerColumns, "customer", "customer.csv");
            assertThat(loadedCustomers, Matchers.is(5));

            final int loadedOrders = prepareData(session, executionMonitor, orderColumns, "orders", "order.csv");
            assertThat(loadedOrders, Matchers.is(6));

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(true, true,
                List.of(getConcatenateObject("SELECT * FROM " + dialect.delimit("customer"), customerColumns),
                    getConcatenateObject("SELECT * FROM " + dialect.delimit("orders"), orderColumns)));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final List<String> resultColumns = getColumnNames(rs.getMetaData());
                final int columnCount = resultColumns.size();

                assertThat(columnCount, CoreMatchers.is(1));
                assertThat(resultColumns, contains("customer_id"));

                final List<Object[]> rows = readRows(rs, columnCount);
                assertThat(rows.size(), CoreMatchers.is(5));

                final List<Integer> customerIds = getColumn(rows, 0);
                assertThat(customerIds, containsInAnyOrder(1, 2, 3, 4, 5));
            }
        }
    }

    @Test
    public void canGenerateConcatenateStatement_withUnionOfColumns_withUnionAllOfRows_withMultipleTables()
        throws Exception {
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DBSQLDialect dialect = session.getDialect();

            final DBColumn[] customerColumns = getCustomerColumns();
            final DBColumn[] orderColumns = getOrderColumns();
            final DBColumn[] incomeColumns = getIncomeColumns();

            final int loadedCustomers =
                prepareData(session, executionMonitor, customerColumns, "customer", "customer.csv");
            assertThat(loadedCustomers, Matchers.is(5));

            final int loadedOrders = prepareData(session, executionMonitor, orderColumns, "orders", "order.csv");
            assertThat(loadedOrders, Matchers.is(6));

            final int loadedIncomes =
                prepareData(session, executionMonitor, incomeColumns, "dailyincome", "daily_income.csv");
            assertThat(loadedIncomes, Matchers.is(28));

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, false,
                List.of(getConcatenateObject("SELECT * FROM " + dialect.delimit("customer"), customerColumns),
                    getConcatenateObject("SELECT * FROM " + dialect.delimit("orders"), orderColumns),
                    getConcatenateObject("SELECT * FROM " + dialect.delimit("dailyincome"), incomeColumns)));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(concatenateQuery.getQuery())) {

                final List<String> resultColumns = getColumnNames(rs.getMetaData());
                final int columnCount = resultColumns.size();

                assertThat(columnCount, CoreMatchers.is(8));
                assertThat(resultColumns, contains("customer_id", "customer_name", "customer_country", "order_id",
                    "order_amount", "vendorid", "incomeday", "incomeamount"));

                final List<Object[]> rows = readRows(rs, columnCount);
                assertThat(rows.size(), CoreMatchers.is(39));
            }
        }
    }

    @Test
    public void canGenerateConcatenateStatementForPostgreSQL_withUnionOfColumns_withUnionAllOfRows() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DBSQLDialect dialect = session.getDialect();

            final DBColumn[] customerColumns = getCustomerColumns();
            final DBColumn[] orderColumns = getOrderColumns();

            final int loadedCustomers =
                prepareData(session, executionMonitor, customerColumns, "customer", "customer.csv");
            assertThat(loadedCustomers, Matchers.is(5));

            final int loadedOrders = prepareData(session, executionMonitor, orderColumns, "orders", "order.csv");
            assertThat(loadedOrders, Matchers.is(6));

            final DBConcatenateQueryParameters parameters = new DBConcatenateQueryParameters(false, false,
                List.of(getConcatenateObject("SELECT * FROM " + dialect.delimit("customer"), customerColumns),
                    getConcatenateObject("SELECT * FROM " + dialect.delimit("orders"), orderColumns)));

            final SQLQuery concatenateQuery = session.getAgent(DBConcatenate.class).createConcatenateQuery(parameters);

            if (Postgres.DB_TYPE.equals(getType())) {
                assertThat(concatenateQuery.toString(), containsString("CAST (NULL AS Integer)"));
                assertThat(concatenateQuery.toString(), containsString("CAST (NULL AS Varchar)"));
            } else {
                assertThat(concatenateQuery.toString(), not(containsString("CAST (NULL AS Integer)")));
                assertThat(concatenateQuery.toString(), not(containsString("CAST (NULL AS Varchar)")));
            }
        }
    }

    /**
     * Retrieves column names from {@link ResultSetMetaData}.
     * For consistency with {@link
     * org.knime.database.agent.metadata.impl.DefaultDBMetadataReader#getDBTableSpec(ExecutionMonitor, DBTable) getDBTableSpec()},
     * {@link ResultSetMetaData#getColumnLabel(int) getColumnLabel()} is used instead of
     * {@link ResultSetMetaData#getColumnName(int) getColumnName()}
     *
     * @see <a href="https://stackoverflow.com/a/4271250/3337952">getColumnLabel vs. getColumnName</a>
     */
    private static List<String> getColumnNames(final ResultSetMetaData metaData) throws SQLException {
        final List<String> result = new ArrayList<>(metaData.getColumnCount());

        for (int i = 1; i <= metaData.getColumnCount(); i++) {
            result.add(metaData.getColumnLabel(i));
        }

        return result;
    }

    private static DBColumn[] getCustomerColumns() {
        return new DBColumn[]{new DefaultDBColumn("customer_id", JDBCType.INTEGER, "Integer"),
            new DefaultDBColumn("customer_name", JDBCType.VARCHAR, "Varchar"),
            new DefaultDBColumn("customer_country", JDBCType.VARCHAR, "Varchar")};
    }

    private static DBColumn[] getOrderColumns() {
        return new DBColumn[]{new DefaultDBColumn("order_id", JDBCType.INTEGER, "Integer"),
            new DefaultDBColumn("customer_id", JDBCType.INTEGER, "Integer"),
            new DefaultDBColumn("order_amount", JDBCType.INTEGER, "Integer")};
    }

    private static DBColumn[] getIncomeColumns() {
        return new DBColumn[]{new DefaultDBColumn("vendorid", JDBCType.VARCHAR, "Varchar"),
            new DefaultDBColumn("incomeday", JDBCType.VARCHAR, "Varchar"),
            new DefaultDBColumn("incomeamount", JDBCType.INTEGER, "Integer")};
    }

    private static DBConcatenateObject getConcatenateObject(final String query, final DBColumn[] columns) {

        final String[] columnNames = Arrays.stream(columns)
                .map(DBColumn::getName).toArray(String[]::new);
        final String[] columnTypes = Arrays.stream(columns)
                .map(DBColumn::getColumnTypeName).toArray(String[]::new);

        return new DBConcatenateObject(new SQLQuery(query), columnNames, columnTypes);
    }

    private static DataType mapDataType(final SQLType sqlType) {
        return sqlType == JDBCType.INTEGER ? IntCell.TYPE : StringCell.TYPE;
    }

    private int prepareData(final DBSession session, final ExecutionMonitor executionMonitor,
        final DBColumn[] modelColumns, final String tableName, final String filename)
        throws InvalidSettingsException, IOException, SQLException, CanceledExecutionException, ExecutionException {

        final DBStructureManipulator manipulator = session.getAgent(DBStructureManipulator.class);

        final DefaultDBTable table = new DefaultDBTable(tableName);
        manipulator.dropTable(executionMonitor, new DropTableParameters(table, true));

        final String[] columnNames = new String[modelColumns.length];
        final org.knime.database.dialect.DBColumn[] columns =
            new org.knime.database.dialect.DBColumn[modelColumns.length];

        final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        for (int i = 0; i < modelColumns.length; i++) {
            columnNames[i] = modelColumns[i].getName();

            // MySQL requires length parameter for VARCHAR column
            final String columnTypeName = session.getDBType().equals(MySQL.DB_TYPE)
                    ? mappingService.getColumnType(modelColumns[i].getColumnType())
                        : modelColumns[i].getColumnTypeName();

            columns[i] = new org.knime.database.dialect.DBColumn(modelColumns[i].getName(),
                columnTypeName, false);
        }

        final CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
        manipulator.createTable(executionMonitor, tableParams);
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + filename);
        final UIParameters uiParameters = new UIParameters(3, false);
        final InputData inputData = dataTableFromCSV.getInputDataForWriter();

        final InsertParameters insertParameters =
            new InsertParameters(uiParameters, inputData, columnNames, createKnimeToExternalMapping());

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);
        final int actualRowNumbers = getValidator().queryRowNumbers(tableName, "");

        return actualRowNumbers;
    }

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
}
