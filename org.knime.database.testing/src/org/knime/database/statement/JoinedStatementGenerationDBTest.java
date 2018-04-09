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

package org.knime.database.statement;

import static org.junit.Assert.assertThat;
import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.node.manipulation.joiner.DBJoinerQueryParameters;
import org.knime.database.agent.node.manipulation.joiner.impl.DefaultDBJoinerAgent;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings({"javadoc", "boxing"})
public class JoinedStatementGenerationDBTest extends AbstractParametrizedDBTest {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    /**
     * Constructor for class JoinedStatementGenerationDBTest.
     *
     * @param testsetName
     * @param database
     */
    public JoinedStatementGenerationDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canGenerateJoinedStatement_withDifferentColumns() throws Exception {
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

            final Map<String, String> leftColumnMapping = new HashMap<>();
            leftColumnMapping.put("vendorid", "vendorid");

            final Map<String, String> rightColumnMapping = new HashMap<>();
            rightColumnMapping.put("incomeday", "incomeday");

            final String[] joinOnColumns = new String[]{"vendorid"};

            final DBJoinerQueryParameters joinParameters =
                new DBJoinerQueryParameters(query, query, true, "JOIN", leftColumnMapping, rightColumnMapping, joinOnColumns, joinOnColumns);

            // when
            final SQLQuery joinQuery = new DefaultDBJoinerAgent(session.getAgent()).createJoinQuery(joinParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(joinQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(2));
                assertThat(metadata.getColumnName(2), CoreMatchers.containsString("incomeday"));
            }
        }
    }

    @Test
    public void canGenerateJoinedStatement_withTheSameColumns() throws Exception {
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

            final Map<String, String> leftColumnMapping = new HashMap<>();
            leftColumnMapping.put("vendorid", "vendorid");

            final Map<String, String> rightColumnMapping = new HashMap<>();
            rightColumnMapping.put("vendorid", "vendorid(1)");

            final String[] joinOnColumns = new String[]{"vendorid", "incomeday"};

            final DBJoinerQueryParameters joinParameters =
                new DBJoinerQueryParameters(query, query, false, "LEFT JOIN", leftColumnMapping, rightColumnMapping, joinOnColumns, joinOnColumns);

            // when
            final SQLQuery joinQuery = new DefaultDBJoinerAgent(session.getAgent()).createJoinQuery(joinParameters);

            // then
            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(joinQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(2));
                assertThat(metadata.getColumnLabel(2), CoreMatchers.containsString("vendorid(1)"));
            }
        }
    }

    @Test
    public void canGenerateJoinedStatement_withFullJoin() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBAgent agent = session.getAgent();

            prepareData(agent);

            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();
            final SQLQuery leftQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("customer", dialectParameters));
            final SQLQuery rightQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("orders", dialectParameters));

            final Map<String, String> leftColumnMapping = new LinkedHashMap<>();
            leftColumnMapping.put("customer_id", "customer_id");
            leftColumnMapping.put("customer_name", "customer_name");
            leftColumnMapping.put("customer_country", "customer_country");

            final Map<String, String> rightColumnMapping = new LinkedHashMap<>();
            rightColumnMapping.put("order_id", "order_id");
            rightColumnMapping.put("order_amount", "order_amount");

            final DBJoinerQueryParameters joinParameters = new DBJoinerQueryParameters(leftQuery, rightQuery, false, "FULL OUTER JOIN", leftColumnMapping,
                rightColumnMapping, new String[]{"customer_id"}, new String[]{"customer_id"});

            // when
            final SQLQuery joinedQuery = new DefaultDBJoinerAgent(session.getAgent()).createJoinQuery(joinParameters);

            // then

            if (session.getDBType() == DBType.SQL_LITE) {
                m_thrown.expect(SQLException.class);
                m_thrown.expectMessage("[SQLITE_ERROR] SQL error or missing database (RIGHT and FULL OUTER JOINs are not currently supported)");
            }

            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(joinedQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(5));
                assertThat(metadata.getColumnName(4), CoreMatchers.containsString("order_id"));

                final Object[][] values = readDataWithReordering(rs);

                assertThat(values[0][0], CoreMatchers.is(1));
                assertThat(values[2][2], CoreMatchers.is("Mexico"));
                assertThat(values[4][3], CoreMatchers.is(3));
            }
        }
    }

    private void prepareData(final DBAgent agent) throws IOException, SQLException, CanceledExecutionException, ExecutionException {

        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        DefaultDBTable table = new DefaultDBTable("customer");

        final DBColumn[] columns = {new DBColumn("customer_id", "INTEGER", false), new DBColumn("customer_name", "varchar(20)", false),
            new DBColumn("customer_country", "varchar(20)", false)};
        CreateTableParameters tableParams = CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
        final DBStructureManipulator manipulator = agent.getDBStructureManipulator();
        manipulator.createTable(executionMonitor, tableParams);
        DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "customer.csv");
        DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
        InsertParameters insertParameters = new InsertParameters(3, false, rowInput, new String[]{"customer_id", "customer_name", "customer_country"});

        final DBWriter dbWriter = agent.getDBWriter();
        dbWriter.insert(executionMonitor, table, insertParameters);
        int actualRowNumbers = getValidator().queryRowNumbers("customer", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(5));

        table = new DefaultDBTable("orders");

        final DBColumn[] columns1 =
            {new DBColumn("order_id", "INTEGER", false), new DBColumn("customer_id", "INTEGER", false), new DBColumn("order_amount", "INTEGER", false)};
        tableParams = CreateTableParameters.builder(table, columns1, new DBUniqueConstraint[0]).build();
        manipulator.createTable(executionMonitor, tableParams);

        dataTableFromCSV = createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "order.csv");
        rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
        insertParameters = new InsertParameters(3, false, rowInput, new String[]{"order_id", "customer_id", "order_amount"});

        dbWriter.insert(executionMonitor, table, insertParameters);
        actualRowNumbers = getValidator().queryRowNumbers("orders", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(6));
    }

    private Object[][] readDataWithReordering(final ResultSet rs) throws SQLException {

        final Object[][] values = new Object[5][5];

        while (rs.next()) {
            final int index = rs.getInt(1) - 1;
            values[index][0] = index + 1;
            values[index][1] = rs.getString(2);
            values[index][2] = rs.getString(3);
            values[index][3] = rs.getInt(4);
            values[index][4] = rs.getInt(5);
        }

        return values;
    }

}
