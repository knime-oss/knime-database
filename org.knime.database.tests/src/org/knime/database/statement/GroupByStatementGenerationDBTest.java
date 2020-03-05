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
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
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
import org.knime.database.testing.framework.util.DefaultRowInput;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class GroupByStatementGenerationDBTest extends AbstractParametrizedDBTest {

    private static String createAggregationMethodColumnName(final String columnName,
        final DBAggregationFunction function) {
        return function.getColumnName() + "(" + columnName + ")";
    }

    private static Object[][] readDataWithNameReordering(final ResultSet rs, final int columnCount,
        final List<String> nameOrders) throws SQLException {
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

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues
                .add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters =
                new GroupByParameters(query, table, groupByColumns, true, "countStarColumnName", aggregationValues,
                    GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertThat(metadata.getColumnLabel(2), CoreMatchers.containsString("countStarColumnName"));
            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withoutValuesInDB_withoutCountStar() throws Exception {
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

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues
                .add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters =
                new GroupByParameters(query, table, groupByColumns, false, "notImportantValue", aggregationValues,
                    GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(2));
                assertFalse(metadata.getColumnLabel(2).contains("countStarColumnName"));
            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withValuesInDB_withCountStar() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            insertData(session, table, executionMonitor, DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final DBAggregationFunctionFactory maxFunction = new MaxDBAggregationFunction.Factory();

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<>("incomeamount", maxFunction.createInstance()));
            aggregationValues.add(new Pair<>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters =
                new GroupByParameters(query, table, groupByColumns, true, "countStarColumnName", aggregationValues,
                    GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(4));
                assertThat(metadata.getColumnLabel(2), CoreMatchers.containsString("countStarColumnName"));
                assertThat(metadata.getColumnLabel(4), CoreMatchers.containsString("incomeamount"));

                final Object[][] values =
                    readDataWithNameReordering(rs, columnCount, Arrays.asList("JOHNS", "SPIKE", "FREDS"));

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
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            insertData(session, table, executionMonitor, DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Collections.emptyList();

            final DBAggregationFunctionFactory maxFunction = new MaxDBAggregationFunction.Factory();

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<>("incomeamount", maxFunction.createInstance()));
            aggregationValues.add(new Pair<>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters =
                new GroupByParameters(query, table, groupByColumns, false, "countStarColumnName", aggregationValues,
                    GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(2));
                assertThat(metadata.getColumnLabel(2), CoreMatchers.containsString("incomeamount"));

                rs.next();
                assertThat(rs.getInt(1), CoreMatchers.is(900));

            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withValuesInDB_withoutCountStar() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            insertData(session, table, executionMonitor, DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final DBAggregationFunctionFactory maxFunction = new MaxDBAggregationFunction.Factory();

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<>("incomeamount", maxFunction.createInstance()));
            aggregationValues.add(new Pair<>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters =
                new GroupByParameters(query, table, groupByColumns, false, "countStarColumnName", aggregationValues,
                    GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertFalse(metadata.getColumnLabel(2).contains("countStarColumnName"));
                assertThat(metadata.getColumnLabel(3), CoreMatchers.containsString("incomeamount"));

                final Object[][] values =
                    readDataWithNameReordering(rs, columnCount, Arrays.asList("JOHNS", "SPIKE", "FREDS"));

                assertThat(values[1][0], CoreMatchers.is("SPIKE"));
                assertThat(values[2][1], CoreMatchers.is(900));
                assertThat(values[1][2], CoreMatchers.is(315));

            }
        }
    }

    @Test
    public void canGenerateGroupByStatement_withValuesInDB_withoutCountStar_withNullValues() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", false),
                new DBColumn("incomeday", "varchar(10)", false), new DBColumn("incomeamount", "INTEGER", false)};
            final CreateTableParameters tableParams =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
            session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

            insertData(session, table, executionMonitor, DB_STATEMENT_GENERATION_CSV_PATH + "daily_income_null.csv");

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final DBAggregationFunctionFactory maxFunction = new MaxDBAggregationFunction.Factory();

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<>("incomeamount", maxFunction.createInstance()));
            aggregationValues.add(new Pair<>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final GroupByParameters groupByParameters =
                new GroupByParameters(query, table, groupByColumns, false, "countStarColumnName", aggregationValues,
                    GroupByStatementGenerationDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery groupByQuery = dialect.dataManipulation().createGroupByStatement(groupByParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(groupByQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(3));
                assertFalse(metadata.getColumnLabel(2).contains("countStarColumnName"));
                assertThat(metadata.getColumnLabel(3), CoreMatchers.containsString("incomeamount"));

                final Object[][] values =
                    readDataWithNameReordering(rs, columnCount, Arrays.asList(null, "JOHNS", "SPIKE", "FREDS"));

                assertThat(values[2][0], CoreMatchers.is("SPIKE"));
                assertThat(values[1][2], CoreMatchers.is(640));
                assertThat(values[3][1], CoreMatchers.is(900));

            }
        }
    }

    private void insertData(final CloseableDBSession session, final DefaultDBTable table,
        final ExecutionMonitor executionMonitor, final String path)
        throws InvalidSettingsException, IOException, SQLException, CanceledExecutionException, ExecutionException {
        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(path);
        final DefaultRowInput rowInput =
            new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());

        final UIParameters uiParameters = new UIParameters(3, false);

        final InsertParameters insertParameters = new InsertParameters(uiParameters, new InputData(rowInput, -1L),
            new String[]{"vendorid", "incomeday", "incomeamount"}, createKnimeToExternalMapping());

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);
        final int actualRowNumbers = getValidator().queryRowNumbers("dailyincome", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(28));
    }

}
