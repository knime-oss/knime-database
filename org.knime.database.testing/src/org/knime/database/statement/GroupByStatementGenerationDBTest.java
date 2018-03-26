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

package org.knime.database.statement;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThat;
import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.dialect.groupby.GroupByParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunctionFactory;
import org.knime.database.function.aggregation.impl.functions.AvgDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MaxDBAggregationFunction;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
@SuppressWarnings({"javadoc", "boxing"})
public class GroupByStatementGenerationDBTest extends AbstractParametrizedDBTest {

    private static String createAggregationMethodColumnName(final String columnName, final DBAggregationFunction function) {
        return function.getColumnName() + "(" + columnName + ")";
    }

    /**
     * Constructor for class PivotStatementGeneratorTest.
     *
     * @param testsetName
     * @param database
     */
    public GroupByStatementGenerationDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canGenerateGroupByStatement_withoutValuesInDBithCountStar() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns =
                {new DBColumn("vendorid", "varchar(10)", true), new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DBAgent agent = session.getAgent();
            agent.getDBStructureManipulator().createTable(executionMonitor, tableParams);

            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome", dialectParameters));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters = new GroupByParameters(query, table, groupByColumns, true, "countStarColumnName", aggregationValues,
                GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertThat(metadata.getColumnName(2), CoreMatchers.containsString("countStarColumnName"));
            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withoutValuesInDB_withoutCountStar() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns =
                {new DBColumn("vendorid", "varchar(10)", true), new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DBAgent agent = session.getAgent();
            agent.getDBStructureManipulator().createTable(executionMonitor, tableParams);

            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome", dialectParameters));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters = new GroupByParameters(query, table, groupByColumns, false, "notImportantValue", aggregationValues,
                GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(2));
                assertFalse(metadata.getColumnName(2).contains("countStarColumnName"));
            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withValuesInDB_withCountStar() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns =
                {new DBColumn("vendorid", "varchar(10)", true), new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DBAgent agent = session.getAgent();
            agent.getDBStructureManipulator().createTable(executionMonitor, tableParams);

            insertData(session, table, executionMonitor, DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");

            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome", dialectParameters));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final DBAggregationFunctionFactory maxFunction = new MaxDBAggregationFunction.Factory();

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<>("incomeamount", maxFunction.createInstance()));
            aggregationValues.add(new Pair<>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters = new GroupByParameters(query, table, groupByColumns, true, "countStarColumnName", aggregationValues,
                GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(4));
                assertThat(metadata.getColumnName(2), CoreMatchers.containsString("countStarColumnName"));
                assertThat(metadata.getColumnName(4), CoreMatchers.containsString("incomeamount"));

                final Object[][] values = readDataWithNameReordering(rs, columnCount, Arrays.asList("JOHNS", "SPIKE", "FREDS"));

                assertThat(values[1][0], CoreMatchers.is("SPIKE"));
                assertThat(values[0][1], CoreMatchers.is(7));
                assertThat(values[2][2], CoreMatchers.is(900));
                assertThat(values[1][3], CoreMatchers.is(315));

            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withValuesInDB_withoutGroupByColumn() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns =
                {new DBColumn("vendorid", "varchar(10)", true), new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DBAgent agent = session.getAgent();
            agent.getDBStructureManipulator().createTable(executionMonitor, tableParams);

            insertData(session, table, executionMonitor, DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");

            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome", dialectParameters));

            final List<String> groupByColumns = Collections.emptyList();

            final DBAggregationFunctionFactory maxFunction = new MaxDBAggregationFunction.Factory();

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<>("incomeamount", maxFunction.createInstance()));
            aggregationValues.add(new Pair<>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters = new GroupByParameters(query, table, groupByColumns, false, "countStarColumnName", aggregationValues,
                GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(2));
                assertThat(metadata.getColumnName(2), CoreMatchers.containsString("incomeamount"));

                rs.next();
                assertThat(rs.getInt(1), CoreMatchers.is(900));

            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withValuesInDB_withoutCountStar() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns =
                {new DBColumn("vendorid", "varchar(10)", true), new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DBAgent agent = session.getAgent();
            agent.getDBStructureManipulator().createTable(executionMonitor, tableParams);

            insertData(session, table, executionMonitor, DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");

            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome", dialectParameters));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final DBAggregationFunctionFactory maxFunction = new MaxDBAggregationFunction.Factory();

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<>("incomeamount", maxFunction.createInstance()));
            aggregationValues.add(new Pair<>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters = new GroupByParameters(query, table, groupByColumns, false, "countStarColumnName", aggregationValues,
                GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertFalse(metadata.getColumnName(2).contains("countStarColumnName"));
                assertThat(metadata.getColumnName(3), CoreMatchers.containsString("incomeamount"));

                final Object[][] values = readDataWithNameReordering(rs, columnCount, Arrays.asList("JOHNS", "SPIKE", "FREDS"));

                assertThat(values[1][0], CoreMatchers.is("SPIKE"));
                assertThat(values[2][1], CoreMatchers.is(900));
                assertThat(values[1][2], CoreMatchers.is(315));

            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withValuesInDB_withoutCountStar_withNullValues() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", false), new DBColumn("incomeday", "varchar(10)", false),
                new DBColumn("incomeamount", "INTEGER", false)};
            final CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DBAgent agent = session.getAgent();
            agent.getDBStructureManipulator().createTable(executionMonitor, tableParams);

            insertData(session, table, executionMonitor, DB_STATEMENT_GENERATION_CSV_PATH + "daily_income_null.csv");

            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome", dialectParameters));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final DBAggregationFunctionFactory maxFunction = new MaxDBAggregationFunction.Factory();

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<>("incomeamount", maxFunction.createInstance()));
            aggregationValues.add(new Pair<>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters = new GroupByParameters(query, table, groupByColumns, false, "countStarColumnName", aggregationValues,
                GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertFalse(metadata.getColumnName(2).contains("countStarColumnName"));
                assertThat(metadata.getColumnName(3), CoreMatchers.containsString("incomeamount"));

                final Object[][] values = readDataWithNameReordering(rs, columnCount, Arrays.asList(null, "JOHNS", "SPIKE", "FREDS"));

                assertThat(values[2][0], CoreMatchers.is("SPIKE"));
                assertThat(values[1][2], CoreMatchers.is(640));
                assertThat(values[3][1], CoreMatchers.is(900));

            }
        }
    }

    private void insertData(final CloseableDBSession session, final DefaultDBTable table, final ExecutionMonitor executionMonitor, final String path)
        throws IOException, SQLException, CanceledExecutionException, ExecutionException {
        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(path);
        final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
        final InsertParameters insertParameters = new InsertParameters(3, false, rowInput, new String[]{"vendorid", "incomeday", "incomeamount"});

        final DBWriter dbWriter = session.getAgent().getDBWriter();
        dbWriter.insert(executionMonitor, table, insertParameters);
        final int actualRowNumbers = getValidator().queryRowNumbers("dailyincome", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(28));
    }

    private Object[][] readDataWithNameReordering(final ResultSet rs, final int columnCount, final List<String> nameOrders) throws SQLException {

        final Object[][] values = new Object[nameOrders.size()][columnCount];

        while (rs.next()) {

            final String name = rs.getString(1);
            final int index = nameOrders.indexOf(name);
            values[index][0] = rs.getString(1);

            for (int j = 1; j < columnCount; j++) {
                values[index][j] = rs.getInt(j + 1);
            }

        }

        return values;
    }

}
