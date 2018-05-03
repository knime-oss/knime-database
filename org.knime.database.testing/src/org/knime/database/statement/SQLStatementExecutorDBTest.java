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

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.Arrays;

import org.hamcrest.CoreMatchers;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLCommand;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class SQLStatementExecutorDBTest extends AbstractParametrizedDBTest {

    /**
     * Constructor for class SQLStatementExecutorDBTest.
     *
     * @param testsetName
     * @param database
     */
    public SQLStatementExecutorDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @SuppressWarnings("boxing")
    @Test
    public void canExecuteStatements() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final SQLCommand[] statements =
                createSQLStatemens(new String[]{"CREATE TABLE A(id int)", "INSERT INTO A VALUES(1)"});

            session.getAgent(DBStructureManipulator.class).executeStatements(new ExecutionMonitor(), statements);

            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM A")) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(1));
                rs.next();
                assertThat(rs.getInt(1), CoreMatchers.is(1));
            }
        }
    }

    @SuppressWarnings("boxing")
    @Test
    public void canExecuteStatements_withEmptyLinesInAStatement() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final SQLCommand[] statements =
                createSQLStatemens(new String[]{"\nCREATE TABLE A(id int)\n", "INSERT INTO A VALUES(1)\n"});

            session.getAgent(DBStructureManipulator.class).executeStatements(new ExecutionMonitor(), statements);

            try (Connection connection = session.getConnection();
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM A")) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();

                assertThat(columnCount, CoreMatchers.is(1));
                rs.next();
                assertThat(rs.getInt(1), CoreMatchers.is(1));
            }
        }
    }

    private SQLCommand[] createSQLStatemens(final String[] stmts) {
        return Arrays.stream(stmts).map(SQLCommand::new).toArray(SQLCommand[]::new);
    }

}
