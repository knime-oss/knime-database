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

import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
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
import org.knime.database.testing.framework.util.DefaultRowInput;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DistinctStatementGenerationDBTest extends AbstractParametrizedDBTest {

    private static void assertSelectCount(final CloseableDBSession session, final SQLQuery distinctQuery,
        final int expectedCount) throws CanceledExecutionException, SQLException {
        final String countQuery = String.format("SELECT COUNT(*) FROM ( %s ) T", distinctQuery.getQuery());
        try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final SQLQuery query = new SQLQuery("SELECT * FROM users");

            // when
            session.getDialect().dataManipulation().createDistinctSelectFromQuery(query);
        }
    }

    @Test
    public void canGenerateDistinctStatement_withOneColumn() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTableAndInsertValues(session, EXECUTION_MONITOR);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTableAndInsertValues(session, EXECUTION_MONITOR);

            final DBSQLDialect dialect = session.getDialect();
            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("users"));

            // when
            final SQLQuery distinctQuery =
                dialect.dataManipulation().createDistinctSelectFromQuery(query, "name", "age");

            // then
            assertSelectCount(session, distinctQuery, 4);
        }
    }

    private void createTableAndInsertValues(final DBSession session, final ExecutionMonitor executionMonitor)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, ExecutionException, IOException {
        final DefaultDBTable table = new DefaultDBTable("users");
        final DBColumn[] columns = {new DBColumn("name", "varchar(10)", true), new DBColumn("age", "INTEGER", true)};
        final CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns, new DBUniqueConstraint[]{}).build();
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
