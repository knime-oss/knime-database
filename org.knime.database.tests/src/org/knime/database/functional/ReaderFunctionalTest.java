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

package org.knime.database.functional;

import static org.hamcrest.core.Is.is;
import static org.junit.Assert.assertThat;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.FILE_STORE_FACTORY_CREATOR;
import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;

import java.sql.Connection;
import java.sql.Statement;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.RowKey;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBRowOutput;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class ReaderFunctionalTest extends AbstractParametrizedDBTest {

    /**
     * Constructor for class DefaultQuatingTest.
     *
     * @param testsetName
     * @param database
     */
    public ReaderFunctionalTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Test
    public void canReadFromManuallyInsertedTableWithManuallyGivenSelect() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
                    Statement stmt = connection.createStatement()) {
                stmt.execute("CREATE TABLE users (userid " + getIntegerFor(session) + " )");
                stmt.execute("INSERT INTO users VALUES(1)");
            }

            final SQLQuery sqlQuery = new SQLQuery("SELECT * FROM users");

            // when
            final String result = session.getAgent(DBReader.class).read(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                this::readTheFirstValue, sqlQuery, createExternalToKnimeMapping());

            // then
            // FIXME (AP-10101): The result is 1.0 only with the new mapping framework.
            Assert.assertThat(result, CoreMatchers.is(getType() == Oracle.DB_TYPE ? "1.0" : "1"));
        }

    }

    @Test
    public void canReadFromManuallyInsertedTableWithSELECTFromAPI() throws Exception {
        // given
        final Database<?> database = getDatabase();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(database, EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
                    Statement stmt = connection.createStatement()) {

                stmt.execute("CREATE TABLE " + dialect.delimit("users") + " (userid " + getIntegerFor(session) + " )");
                stmt.execute("INSERT INTO " + dialect.delimit("users") + " VALUES(1)");
            }

            final SQLQuery sqlQuery = dialect.dataManipulation().createSelectStatement(null, "users");

            // when
            final String result = session.getAgent(DBReader.class).read(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                this::readTheFirstValue, sqlQuery, createExternalToKnimeMapping());

            // then
            // FIXME (AP-10101): The result is 1.0 only with the new mapping framework.
            Assert.assertThat(result, CoreMatchers.is(database.getType() == Oracle.DB_TYPE ? "1.0" : "1"));
        }
    }

    @Test
    public void canReadFromManuallyInsertedTableWithUpperAndLowerCase() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
                    Statement stmt = connection.createStatement()) {

                stmt.execute("CREATE TABLE " + dialect.delimit("USers") + " (userid " + getIntegerFor(session) + ")");
                stmt.execute("INSERT INTO " + dialect.delimit("USers") + " VALUES(1)");
            }

            final SQLQuery sqlQuery = dialect.dataManipulation().createSelectStatement(null, "USers");

            // when
            final String result = session.getAgent(DBReader.class).read(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                this::readTheFirstValue, sqlQuery, createExternalToKnimeMapping());

            // then
            // FIXME (AP-10101): The result is 1.0 only with the new mapping framework.
            Assert.assertThat(result, CoreMatchers.is(getType() == Oracle.DB_TYPE ? "1.0" : "1"));
        }
    }

    /**
     * Makes sure that the
     * {@link DBReader#read(org.knime.database.agent.reader.ReaderFunction, ExecutionMonitor, SQLQuery,
     * org.knime.datatype.mapping.DataTypeMappingConfiguration)}-method
     * always starts with row id 0 even if the sql-query has an offset.
     *
     * @throws Exception
     */
    @Test
    public void testRowKeysReadWithOffset() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
                    Statement stmt = connection.createStatement()) {
                stmt.execute("CREATE TABLE users (userid " + getIntegerFor(session) + " )");
                stmt.execute("INSERT INTO users VALUES(1)");
                stmt.execute("INSERT INTO users VALUES(5)");
                stmt.execute("INSERT INTO users VALUES(3)");
            }

            final DBType dbType = getType();
            final boolean oracle = dbType == Oracle.DB_TYPE;
            final String query;
            if (oracle) {
                query = "SELECT userid FROM (SELECT * FROM (SELECT users.*,rownum AS rn FROM users WHERE rownum <= 2) WHERE rn > 1)";
            } else if (dbType == MSSQLServer.DB_TYPE) {
                query = "SELECT * FROM users ORDER BY (SELECT NULL) OFFSET 1 ROW FETCH NEXT 1 ROW ONLY";
            } else {
                query = "SELECT * FROM users LIMIT 1 OFFSET 1";
            }

            // when
            final DataRow result =
                session.getAgent(DBReader.class).read(new ExecutionMonitor(), DBTestHelper.FILE_STORE_FACTORY_CREATOR, row -> {
                    assertThat(row.hasNext(), is(true));
                    final DataRow dataRow = row.next();
                    assertThat(row.hasNext(), is(false));
                    return dataRow;
                }, new SQLQuery(query), createExternalToKnimeMapping());

            // then
            assertThat("Unexpected row", result.getCell(0).toString(), is(oracle ? "5.0" : "5"));
            assertThat("Row doesn't start with index 0", result.getKey(), is(RowKey.createRowKey(0L)));
        }
    }

    private String readTheFirstValue(final DBRowOutput rowOutput) {
        String value = null;
        while (rowOutput.hasNext()) {
            final DataRow dataRow = rowOutput.next();
            value = dataRow.getCell(0).toString();
        }

        return value;
    }

}
