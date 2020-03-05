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

package org.knime.database.agent.columnfilter;

import static org.hamcrest.CoreMatchers.equalTo;
import static org.junit.Assert.assertThat;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;

/**
 * @author Gal_Rubinstein
 *
 */
@SuppressWarnings({"javadoc", "boxing"})
public class DBColumnFilterTest extends AbstractParametrizedDBTest {

    public DBColumnFilterTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void whenFilteringTwoColumns_thenTheColumnCountIsTwo() throws Exception {
        countTest(Arrays.asList(new String[]{"vendorid", "incomeday"}), 2);
    }

    @Test(expected = InvalidSettingsException.class)
    public void whenFilteringColumnListIsEmpty_thenThrowAnException() throws Exception {
        countTest(new ArrayList<>(), 3);
    }

    @Test
    public void whenFilteringColumns_thenTheColumnNamesAreCorrect() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable dbTable = getTable(session);
            final DBSQLDialect dialect = session.getDialect();
            final List<String> columnList = Arrays.asList(new String[]{"vendorid", "incomeday"});
            final String fullSelect =
                String.format("%sFROM %s", dialect.dataManipulation().selectAll(), dialect.createFullName(dbTable));
            final DBColumnFilterParameters columnFilterParameters =
                new DBColumnFilterParameters(columnList, new SQLQuery(fullSelect));
            // when
            final SQLQuery filtereQuery =
                session.getAgent(DBColumnFilter.class).createColumnFilteringQuery(columnFilterParameters);
            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(filtereQuery.getQuery());) {

                final ResultSetMetaData metadata = rs.getMetaData();
                final int columnCount = metadata.getColumnCount();
                for (int i = 1; i <= columnCount; i++) {
                    final String columnName = metadata.getColumnLabel(i);
                    assertThat(columnList.stream().filter(cn -> columnName.toLowerCase().contains(cn)).count(),
                        equalTo(1L));
                }

            }
        }
    }

    private void countTest(final List<String> filteredColumns, final int expect) throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable dbTable = getTable(session);
            final DBSQLDialect dialect = session.getDialect();
            final String fullSelect =
                String.format("%sFROM %s", dialect.dataManipulation().selectAll(), dialect.createFullName(dbTable));
            final DBColumnFilterParameters columnFilterParameters =
                new DBColumnFilterParameters(filteredColumns, new SQLQuery(fullSelect));
            // when
            final SQLQuery filtereQuery =
                session.getAgent(DBColumnFilter.class).createColumnFilteringQuery(columnFilterParameters);
            // then
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement();
                    ResultSet rs = stmt.executeQuery(filtereQuery.getQuery());) {

                final ResultSetMetaData metadata = rs.getMetaData();

                final int columnCount = metadata.getColumnCount();
                assertThat(columnCount, equalTo(expect));

            }
        }
    }

    private static DefaultDBTable getTable(final DBSession session)
        throws CanceledExecutionException, SQLException, ExecutionException, IOException {
        final DefaultDBTable table = new DefaultDBTable("dailyincome");
        createTable(session, table);
        return table;
    }

    private static void createTable(final DBSession session, final DefaultDBTable table)
        throws CanceledExecutionException, SQLException {
        final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
            new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
        DBTestHelper.createTable(session, table, columns);
    }

}
