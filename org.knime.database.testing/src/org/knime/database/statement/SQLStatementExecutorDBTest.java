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

import static org.junit.Assert.assertThat;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.Arrays;

import org.hamcrest.CoreMatchers;
import org.junit.Test;
import org.knime.database.SQLCommand;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class SQLStatementExecutorDBTest extends AbstractParametrizedDBTest {

    private static SQLCommand[] createSQLStatemens(final String[] stmts) {
        return Arrays.stream(stmts).map(SQLCommand::new).toArray(SQLCommand[]::new);
    }

    /**
     * Constructor for class SQLStatementExecutorDBTest.
     *
     * @param testsetName
     * @param database
     */
    public SQLStatementExecutorDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canExecuteStatements() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final SQLCommand[] statements =
                createSQLStatemens(new String[]{"CREATE TABLE A(id int)", "INSERT INTO A VALUES(1)"});

            session.getAgent(DBStructureManipulator.class).executeStatements(EXECUTION_MONITOR, statements);

            try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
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

    @Test
    public void canExecuteStatements_withEmptyLinesInAStatement() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final SQLCommand[] statements =
                createSQLStatemens(new String[]{"\nCREATE TABLE A(id int)\n", "INSERT INTO A VALUES(1)\n"});

            session.getAgent(DBStructureManipulator.class).executeStatements(EXECUTION_MONITOR, statements);

            try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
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

}
