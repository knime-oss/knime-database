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

import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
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
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.AvgDistinctDBAggregationFunction;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.knime.database.testing.framework.util.DataTableBuilder;
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class PivotStatementGeneratorDBTest extends AbstractParametrizedDBTest {

    private static String createAggregationMethodColumnName(final String columnName,
        final DBAggregationFunction function, final List<Object> pivotValues) {
        return pivotValues.stream().map(value -> value == null ? "?" : value).map(Object::toString)
            .collect(Collectors.joining("_")) + "+" + function.getColumnName() + "(" + columnName + ")";
    }

    private static void createTable(final CloseableDBSession session, final DefaultDBTable table)
        throws CanceledExecutionException, SQLException {
        final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
            new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
        DBTestHelper.createTable(session, table, columns);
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
    public void canGenerateTheRightPivotStatement_withoutGroups() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");
            createTable(session, table);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Collections.emptyList();

            final SQLQuery metadataQuery =
                new SQLQuery("SELECT " + dialect.delimit("incomeday") + " FROM " + dialect.delimit("dailyincome"));
            final DBDataObject dbDataObject =
                session.getAgent(DBMetadataReader.class).getDBDataObject(EXECUTION_MONITOR, metadataQuery,
                    DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                    .newDefaultExternalToKnimeMappingConfiguration());

            final DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec,
                new HashSet<>(Arrays.asList("THU", "TUE", "WED", "SAT", "FRI", "SUN", "MON")));

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues
                .add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final PivotParameters pivotParameters = new PivotParameters(query, groupByColumns, pivotElements,
                aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(null);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(pivotQuery.getQuery());) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(7));
                assertThat(metadata.getColumnLabel(3), Matchers.equalToIgnoringCase("WED+AVG(incomeamount)"));
            }
        }
    }

    @Test
    public void canGenerateTheRightPivotStatement_withoutGroupsAndValues() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");
            createTable(session, table);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Collections.emptyList();

            final SQLQuery metadataQuery =
                new SQLQuery("SELECT " + dialect.delimit("incomeday") + " FROM " + dialect.delimit("dailyincome"));
            final DBDataObject dbDataObject =
                session.getAgent(DBMetadataReader.class).getDBDataObject(EXECUTION_MONITOR, metadataQuery,
                    DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                    .newDefaultExternalToKnimeMappingConfiguration());

            final DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec, Collections.emptySet());

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues
                .add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final PivotParameters pivotParameters = new PivotParameters(query, groupByColumns, pivotElements,
                aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(null);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(pivotQuery.getQuery());) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(1));
                assertThat(metadata.getColumnLabel(1), CoreMatchers.is("NULL"));
            }
        }
    }

    @Test
    public void canGenerateTheRightPivotStatement_withoutValues() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");

            createTable(session, table);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final SQLQuery metadataQuery =
                new SQLQuery("SELECT " + dialect.delimit("incomeday") + " FROM " + dialect.delimit("dailyincome"));
            final DBDataObject dbDataObject =
                session.getAgent(DBMetadataReader.class).getDBDataObject(EXECUTION_MONITOR, metadataQuery,
                    DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                    .newDefaultExternalToKnimeMappingConfiguration());

            final DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec, Collections.emptySet());

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues
                .add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final PivotParameters pivotParameters = new PivotParameters(query, groupByColumns, pivotElements,
                aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(null);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(pivotQuery.getQuery());) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(1));
                assertThat(metadata.getColumnLabel(1), CoreMatchers.containsString("vendorid"));
            }
        }
    }

    @Test
    public void canGenerateTheRightPivotStatement() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");
            createTable(session, table);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");
            final DefaultRowInput rowInput =
                new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            DBTestHelper.insertData(session, table, rowInput, new String[]{"vendorid", "incomeday", "incomeamount"});

            final int actualRowNumbers = getValidator().queryRowNumbers("dailyincome", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(28));

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final SQLQuery metadataQuery =
                new SQLQuery("SELECT " + dialect.delimit("incomeday") + " FROM " + dialect.delimit("dailyincome"));
            final DBDataObject dbDataObject =
                session.getAgent(DBMetadataReader.class).getDBDataObject(EXECUTION_MONITOR, metadataQuery,
                    DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                    .newDefaultExternalToKnimeMappingConfiguration());

            final DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec,
                new HashSet<>(Arrays.asList("THU", "TUE", "WED", "SAT", "FRI", "SUN", "MON")));

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues
                .add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final PivotParameters pivotParameters = new PivotParameters(query, groupByColumns, pivotElements,
                aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters);

            // then
            final Object[][] values =
                getValidator().executeQuery(pivotQuery.getQuery(), Comparator.comparing(row -> row[0].toString()),
                    "vendorid", "THU+AVG(incomeamount)", "TUE+AVG(incomeamount)", "WED+AVG(incomeamount)",
                    "SAT+AVG(incomeamount)", "FRI+AVG(incomeamount)", "SUN+AVG(incomeamount)", "MON+AVG(incomeamount)");

            assertThat(values[2][0], CoreMatchers.is("SPIKE"));
            assertThat(values[2][3], CoreMatchers.is(500));
            assertThat(values[0][5], CoreMatchers.is(900));
            assertThat(values[1][7], CoreMatchers.is(300));
        }
    }

    @Test
    public void canGenerateTheRightPivotStatement_withNullValues() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DefaultDBTable table = new DefaultDBTable("dailyincome");
            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", false),
                new DBColumn("incomeday", "varchar(10)", false), new DBColumn("incomeamount", "INTEGER", false)};
            DBTestHelper.createTable(session, table, columns);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "daily_income_null.csv");
            final DefaultRowInput rowInput =
                new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            DBTestHelper.insertData(session, table, rowInput, new String[]{"vendorid", "incomeday", "incomeamount"});

            final int actualRowNumbers = getValidator().queryRowNumbers("dailyincome", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(28));

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final SQLQuery metadataQuery =
                new SQLQuery("SELECT " + dialect.delimit("incomeday") + " FROM " + dialect.delimit("dailyincome"));
            final DBDataObject dbDataObject =
                session.getAgent(DBMetadataReader.class).getDBDataObject(EXECUTION_MONITOR, metadataQuery,
                    DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                    .newDefaultExternalToKnimeMappingConfiguration());

            final DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec,
                new HashSet<>(Arrays.asList("THU", "TUE", "WED", "SAT", "FRI", "SUN", "MON", null)));

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues
                .add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final PivotParameters pivotParameters = new PivotParameters(query, groupByColumns, pivotElements,
                aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            final Comparator<Object[]> comparator = (o1, o2) -> {
                if (o1[0] == null) {
                    o1[0] = "";
                }
                if (o2[0] == null) {
                    o2[0] = "";
                }

                return o1[0].toString().compareTo(o2[0].toString());
            };

            // when
            final SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters);

            // then
            final Object[][] values = getValidator().executeQuery(pivotQuery.getQuery(), comparator, "vendorid",
                "?+AVG(incomeamount)", "THU+AVG(incomeamount)", "TUE+AVG(incomeamount)", "WED+AVG(incomeamount)",
                "SAT+AVG(incomeamount)", "FRI+AVG(incomeamount)", "SUN+AVG(incomeamount)", "MON+AVG(incomeamount)");

            assertThat(values[2][0], CoreMatchers.is("JOHNS"));
            assertThat(values[0][2], CoreMatchers.is(nullValue()));
            assertThat(values[1][4], CoreMatchers.is(500));
            assertThat(values[3][8], CoreMatchers.is(300));
        }
    }

    @Test
    public void canHandleMissingPivotValue() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            // create table
            final DefaultDBTable table = new DefaultDBTable("dailyincome");
            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", false), new DBColumn("incomeamount", "INTEGER", true)};
            DBTestHelper.createTable(session, table, columns);

            // insert data
            final DataTableBuilder tableBuilder = new DataTableBuilder();
            tableBuilder.withColumn("vendorid", StringCell.TYPE).withColumn("incomeamount", IntCell.TYPE)
                .withColumn("incomeday", StringCell.TYPE);
            tableBuilder.addRow("Steve", 1, "MON");
            tableBuilder.addRow("John", 2, "TUE");
            tableBuilder.addRow("Mark", 3, null);
            DBTestHelper.insertData(session, table, tableBuilder.getRowInput(),
                new String[]{"vendorid", "incomeday", "incomeamount"});

            // prepare pivot query
            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final List<String> groupByColumns = Arrays.asList("vendorid");

            final SQLQuery metadataQuery =
                new SQLQuery("SELECT " + dialect.delimit("incomeday") + " FROM " + dialect.delimit("dailyincome"));
            final DBDataObject dbDataObject =
                session.getAgent(DBMetadataReader.class).getDBDataObject(EXECUTION_MONITOR, metadataQuery,
                    DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                    .newDefaultExternalToKnimeMappingConfiguration());

            final DataTableSpec dataTableSpec = dbDataObject.getKNIMETableSpec();
            final DataColumnSpec columnSpec = dataTableSpec.getColumnSpec("incomeday");

            final Map<DataColumnSpec, Set<Object>> pivotElements = new LinkedHashMap<>();
            pivotElements.put(columnSpec, new HashSet<>(Arrays.asList("MON", "TUE", null)));

            final List<Pair<String, DBAggregationFunction>> aggregationValues = new LinkedList<>();
            aggregationValues
                .add(new Pair<String, DBAggregationFunction>("incomeamount", new AvgDistinctDBAggregationFunction()));

            final PivotParameters pivotParameters = new PivotParameters(query, groupByColumns, pivotElements,
                aggregationValues, PivotStatementGeneratorDBTest::createAggregationMethodColumnName);

            // when
            final SQLQuery pivotQuery = dialect.dataManipulation().createPivotStatement(pivotParameters);

            // then
            final Object[][] result =
                getValidator().executeQuery(pivotQuery.getQuery(), Comparator.comparing(row -> row[0].toString()),
                    "vendorid", "?+AVG(incomeamount)", "TUE+AVG(incomeamount)", "MON+AVG(incomeamount)");

            assertThat(result[0], Matchers.arrayContaining("John", null, 2, null));
            assertThat(result[1], Matchers.arrayContaining("Mark", 3, null, null));
            assertThat(result[2], Matchers.arrayContaining("Steve", null, null, 1));
        }
    }

}
