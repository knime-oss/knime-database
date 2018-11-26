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

import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.impl.DefaultRowInput;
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

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DistinctStatementGenerationDBTest extends AbstractParametrizedDBTest {

    private static void assertSelectCount(final CloseableDBSession session, final SQLQuery distinctQuery,
        final int expectedCount) throws CanceledExecutionException, SQLException {
        final String countQuery = String.format("SELECT COUNT(*) FROM ( %s ) T", distinctQuery.getQuery());
        try (Connection connection = session.getConnectionProvider().getConnection(null);
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(countQuery);) {
            rs.next();
            final int count = rs.getInt(1);
            Assert.assertThat(count, Matchers.is(expectedCount));
        }
    }

    /**
     * Constructor for class PivotStatementGeneratorTest.
     *
     * @param testsetName
     * @param database
     */
    public DistinctStatementGenerationDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test(expected = IllegalArgumentException.class)
    public void failToGenerateDistinctStatement_withoutColumn() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final SQLQuery query = new SQLQuery("SELECT * FROM users");

            // when
            session.getDialect().dataManipulation().createDistinctSelectFromQuery(query);
        }
    }

    @Test
    public void canGenerateDistinctStatement_withOneColumn() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            createTableAndInsertValues(session);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("users"));

            // when
            final SQLQuery distinctQuery = dialect.dataManipulation().createDistinctSelectFromQuery(query, "name");

            // then
            assertSelectCount(session, distinctQuery, 2);
        }
    }

    @Test
    public void canGenerateDistinctStatement_withMoreThanOneColumns() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            createTableAndInsertValues(session);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("users"));

            // when
            final SQLQuery distinctQuery =
                dialect.dataManipulation().createDistinctSelectFromQuery(query, "name", "age");

            // then
            assertSelectCount(session, distinctQuery, 4);
        }
    }

    private void createTableAndInsertValues(final DBSession session)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, ExecutionException, IOException {
        final DefaultDBTable table = new DefaultDBTable("users");
        final DBColumn[] columns = {new DBColumn("name", "varchar(10)", true), new DBColumn("age", "INTEGER", true)};
        final CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns, new DBUniqueConstraint[]{}).build();
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "distinct.csv");
        final DefaultRowInput rowInput =
            new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
        final UIParameters uiParameters = new UIParameters(3, false);

        final InsertParameters insertParameters = new InsertParameters(uiParameters, new InputData(rowInput, -1L),
            new String[]{"name", "age"}, createKnimeToExternalMapping());

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);
        final int actualRowNumbers = getValidator().queryRowNumbers("users", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(5));
    }

}
