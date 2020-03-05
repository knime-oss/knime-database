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

package org.knime.database.agent.joiner;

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
import org.knime.core.node.InvalidSettingsException;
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
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBJoinerAgentTest extends AbstractParametrizedDBTest {

    private static Object[][] readDataWithReordering(final ResultSet rs) throws SQLException {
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

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    /**
     * Constructor for class JoinedStatementGenerationDBTest.
     *
     * @param testsetName
     * @param database
     */
    public DBJoinerAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canGenerateJoinedStatement_withDifferentColumns() throws Exception {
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

            final Map<String, String> leftColumnMapping = new HashMap<>();
            leftColumnMapping.put("vendorid", "vendorid");

            final Map<String, String> rightColumnMapping = new HashMap<>();
            rightColumnMapping.put("incomeday", "incomeday");

            final String[] joinOnColumns = new String[]{"vendorid"};

            final DBJoinerQueryParameters joinParameters = new DBJoinerQueryParameters(query, query, true,
                JoinType.INNER_JOIN, leftColumnMapping, rightColumnMapping, joinOnColumns, joinOnColumns);

            // when
            final SQLQuery joinQuery = session.getAgent(DBJoiner.class).createJoinQuery(joinParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(joinQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(2));
                assertThat(metadata.getColumnLabel(2), CoreMatchers.containsString("incomeday"));
            }
        }
    }

    @Test
    public void canGenerateJoinedStatement_withTheSameColumns() throws Exception {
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

            final Map<String, String> leftColumnMapping = new HashMap<>();
            leftColumnMapping.put("vendorid", "vendorid");

            final Map<String, String> rightColumnMapping = new HashMap<>();
            rightColumnMapping.put("vendorid", "vendorid(1)");

            final String[] joinOnColumns = new String[]{"vendorid", "incomeday"};

            final DBJoinerQueryParameters joinParameters = new DBJoinerQueryParameters(query, query, false,
                JoinType.LEFT_OUTER_JOIN, leftColumnMapping, rightColumnMapping, joinOnColumns, joinOnColumns);

            // when
            final SQLQuery joinQuery = session.getAgent(DBJoiner.class).createJoinQuery(joinParameters);

            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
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
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            prepareData(session, executionMonitor);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery leftQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("customer"));
            final SQLQuery rightQuery = new SQLQuery("SELECT * FROM " + dialect.delimit("orders"));

            final Map<String, String> leftColumnMapping = new LinkedHashMap<>();
            leftColumnMapping.put("customer_id", "customer_id");
            leftColumnMapping.put("customer_name", "customer_name");
            leftColumnMapping.put("customer_country", "customer_country");

            final Map<String, String> rightColumnMapping = new LinkedHashMap<>();
            rightColumnMapping.put("order_id", "order_id");
            rightColumnMapping.put("order_amount", "order_amount");

            final DBJoinerQueryParameters joinParameters =
                new DBJoinerQueryParameters(leftQuery, rightQuery, false, JoinType.FULL_OUTER_JOIN, leftColumnMapping,
                    rightColumnMapping, new String[]{"customer_id"}, new String[]{"customer_id"});

            // when
            final SQLQuery joinedQuery = session.getAgent(DBJoiner.class).createJoinQuery(joinParameters);

            // then

            if (session.getDBType() == SQLite.DB_TYPE) {
                m_thrown.expect(SQLException.class);
                m_thrown.expectMessage(
                    "[SQLITE_ERROR] SQL error or missing database (RIGHT and FULL OUTER JOINs are not currently supported)");
            }

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(joinedQuery.getQuery())) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(5));
                assertThat(metadata.getColumnLabel(4), CoreMatchers.containsString("order_id"));

                final Object[][] values = readDataWithReordering(rs);

                assertThat(values[0][0], CoreMatchers.is(1));
                assertThat(values[2][2], CoreMatchers.is("Mexico"));
                assertThat(values[4][3], CoreMatchers.is(3));
            }
        }
    }

    private void prepareData(final DBSession session, final ExecutionMonitor executionMonitor)
        throws InvalidSettingsException, IOException, SQLException, CanceledExecutionException, ExecutionException {

        DefaultDBTable table = new DefaultDBTable("customer");

        final DBColumn[] columns =
            {new DBColumn("customer_id", "INTEGER", false), new DBColumn("customer_name", "varchar(20)", false),
                new DBColumn("customer_country", "varchar(20)", false)};
        CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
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
        Assert.assertThat(actualRowNumbers, Matchers.is(5));

        table = new DefaultDBTable("orders");

        final DBColumn[] columns1 = {new DBColumn("order_id", "INTEGER", false),
            new DBColumn("customer_id", "INTEGER", false), new DBColumn("order_amount", "INTEGER", false)};
        tableParams = CreateTableParameters.builder(table, columns1, new DBUniqueConstraint[0]).build();
        manipulator.createTable(executionMonitor, tableParams);

        dataTableFromCSV = createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "order.csv");
        inputData = dataTableFromCSV.getInputDataForWriter();
        insertParameters = new InsertParameters(uiParameters, inputData,
            new String[]{"order_id", "customer_id", "order_amount"}, createKnimeToExternalMapping());

        dbWriter.insert(executionMonitor, table, insertParameters);
        actualRowNumbers = getValidator().queryRowNumbers("orders", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(6));
    }

}
