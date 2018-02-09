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

import static org.junit.Assert.assertThat;
import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.AvgDistinctDBAggregationFunction;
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
public class PivotStatementGeneratorDBTest extends AbstractParametrizedDBTest {

    private static String createAggregationMethodColumnName(final String columnName, final DBAggregationFunction function, final List<Object> pivotValues) {
        return pivotValues.stream().map(value -> value == null ? "?" : value).map(Object::toString).collect(Collectors.joining("_")) + "+"
            + function.getColumnName() + "(" + columnName + ")";
    }

    /**
     * Constructor for class PivotStatementGeneratorTest.
     * 
     * @param testsetName
     * @param database
     */
    public PivotStatementGeneratorDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canGenerateTheRightPivotStatement_WithoutGroups() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            DefaultDBTable table = new DefaultDBTable("dailyincome");
            ExecutionMonitor executionMonitor = new ExecutionMonitor();
            createTable(session, executionMonitor, table);

            final DBSQLDialect dialect = session.getDialect();
            final DBSQLDialectParameters dialectParameters = session.getDialectParameters();
            SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimitIdentifier("dailyincome", dialectParameters));

            final List<String> groupByColumns = Collections.emptyList();

            SQLQuery metadataQuery = new SQLQuery(
                "SELECT " + dialect.delimitIdentifier("incomeday", dialectParameters) + " FROM " + dialect.delimitIdentifier("dailyincome", dialectParameters));
            DBDataObject dbDataObject = session.getDBMetaDataReader().getDBDataObject(executionMonitor, metadataQuery);

            DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec, new HashSet<>(Arrays.asList("THU", "TUE", "WED", "SAT", "FRI", "SUN", "MON")));

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            PivotParameters pivotParameters =
                new PivotParameters(query, groupByColumns, pivotElements, aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(pivotQuery.getQuery());) {

                ResultSetMetaData metadata = rs.getMetaData();

                int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(7));
                assertThat(metadata.getColumnName(3), CoreMatchers.is("WED+AVG(incomeamount)"));
            }
        }
    }

    @Test
    public void canGenerateTheRightPivotStatement_WithoutGroupsAndValues() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            DefaultDBTable table = new DefaultDBTable("dailyincome");
            ExecutionMonitor executionMonitor = new ExecutionMonitor();
            createTable(session, executionMonitor, table);

            final DBSQLDialect dialect = session.getDialect();
            final DBSQLDialectParameters dialectParameters = session.getDialectParameters();
            SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimitIdentifier("dailyincome", dialectParameters));

            final List<String> groupByColumns = Collections.emptyList();

            SQLQuery metadataQuery = new SQLQuery(
                "SELECT " + dialect.delimitIdentifier("incomeday", dialectParameters) + " FROM " + dialect.delimitIdentifier("dailyincome", dialectParameters));
            DBDataObject dbDataObject = session.getDBMetaDataReader().getDBDataObject(executionMonitor, metadataQuery);

            DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec, Collections.emptySet());

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            PivotParameters pivotParameters =
                new PivotParameters(query, groupByColumns, pivotElements, aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(pivotQuery.getQuery());) {

                ResultSetMetaData metadata = rs.getMetaData();

                int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(1));
                assertThat(metadata.getColumnName(1), CoreMatchers.is("NULL"));
            }
        }
    }

    @Test
    public void canGenerateTheRightPivotStatement_WithoutValues() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            DefaultDBTable table = new DefaultDBTable("dailyincome");
            ExecutionMonitor executionMonitor = new ExecutionMonitor();
            createTable(session, executionMonitor, table);

            final DBSQLDialect dialect = session.getDialect();
            final DBSQLDialectParameters dialectParameters = session.getDialectParameters();
            SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimitIdentifier("dailyincome", dialectParameters));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            SQLQuery metadataQuery = new SQLQuery(
                "SELECT " + dialect.delimitIdentifier("incomeday", dialectParameters) + " FROM " + dialect.delimitIdentifier("dailyincome", dialectParameters));
            DBDataObject dbDataObject = session.getDBMetaDataReader().getDBDataObject(executionMonitor, metadataQuery);

            DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec, Collections.emptySet());

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            PivotParameters pivotParameters =
                new PivotParameters(query, groupByColumns, pivotElements, aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(pivotQuery.getQuery());) {

                ResultSetMetaData metadata = rs.getMetaData();

                int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(1));
                assertThat(metadata.getColumnName(1), CoreMatchers.containsString("vendorid"));
            }
        }
    }

    @Test
    public void canGenerateTheRightPivotStatement() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            DefaultDBTable table = new DefaultDBTable("dailyincome");
            ExecutionMonitor executionMonitor = new ExecutionMonitor();
            createTable(session, executionMonitor, table);

            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");
            final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(3, false, rowInput);

            final DBWriter dbWriter = session.getDBWriter();
            dbWriter.insert(executionMonitor, table, insertParameters);
            int actualRowNumbers = m_database.getValidator().queryRowNumbers("dailyincome", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(28));

            final DBSQLDialect dialect = session.getDialect();
            final DBSQLDialectParameters dialectParameters = session.getDialectParameters();
            SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimitIdentifier("dailyincome", dialectParameters));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            SQLQuery metadataQuery = new SQLQuery(
                "SELECT " + dialect.delimitIdentifier("incomeday", dialectParameters) + " FROM " + dialect.delimitIdentifier("dailyincome", dialectParameters));
            DBDataObject dbDataObject = session.getDBMetaDataReader().getDBDataObject(executionMonitor, metadataQuery);

            DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec, new HashSet<>(Arrays.asList("THU", "TUE", "WED", "SAT", "FRI", "SUN", "MON")));

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues.add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            PivotParameters pivotParameters =
                new PivotParameters(query, groupByColumns, pivotElements, aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters, dialectParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(pivotQuery.getQuery());) {

                ResultSetMetaData metadata = rs.getMetaData();

                int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(8));
                assertThat(metadata.getColumnName(4), CoreMatchers.is("WED+AVG(incomeamount)"));

                Object[][] values = readDataWithReordering(rs, columnCount);

                assertThat(values[1][0], CoreMatchers.is("SPIKE"));
                assertThat(values[1][3], CoreMatchers.is(500));
                assertThat(values[2][5], CoreMatchers.is(900));
                assertThat(values[0][7], CoreMatchers.is(300));

            }
        }
    }

    private void createTable(final CloseableDBSession session, final ExecutionMonitor executionMonitor, final DefaultDBTable table)
        throws CanceledExecutionException, SQLException {
        DBColumn[] columns =
            {new DBColumn("vendorid", "varchar(10)", true), new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
        CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBUniqueConstraint[]{}).build();
        session.getDBStructureManipulator().createTable(executionMonitor, tableParams);
    }

    private Object[][] readDataWithReordering(final ResultSet rs, final int columnCount) throws SQLException {

        Object[][] values = new Object[3][8];

        String[] columnsNames = new String[]{"THU+AVG(incomeamount)", "TUE+AVG(incomeamount)", "WED+AVG(incomeamount)", "SAT+AVG(incomeamount)",
            "FRI+AVG(incomeamount)", "SUN+AVG(incomeamount)", "MON+AVG(incomeamount)"};

        List<String> nameOrders = Arrays.asList("JOHNS", "SPIKE", "FREDS");

        while (rs.next()) {

            String name = rs.getString(1);
            int index = nameOrders.indexOf(name);
            values[index][0] = name;

            for (int j = 1; j < columnCount; j++) {
                values[index][j] = rs.getInt(columnsNames[j - 1]);
            }
        }

        return values;
    }

}
