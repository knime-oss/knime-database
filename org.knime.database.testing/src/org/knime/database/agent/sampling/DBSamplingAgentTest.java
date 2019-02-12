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

package org.knime.database.agent.sampling;

import static org.knime.database.TestResources.GENERAL_PATH;

import java.util.Comparator;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLQuery;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DBWriterTestHelper;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings({"javadoc", "deprecation"})
public class DBSamplingAgentTest extends AbstractParametrizedDBTest {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    public DBSamplingAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canSampling_withAbsoluteCount_andTakeFromTop() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 3, 5, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final Object[][] results =
                getValidator().executeQuery(samplingQuery.toString(), null, "username", "userid");

            Assert.assertThat(results[0][0], Matchers.is("Sarah"));
            Assert.assertThat(results[2][1], Matchers.is(3));
        }
    }

    @Test
    public void canSampling_withAbsoluteCount_andRandom_whenAbsoluteIsLargerThanRowNumber() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 30, 5, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.getQuery().toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(10));

            final Object[][] results =
                getValidator().executeQuery(samplingQuery.getQuery().toString(), null, "username", "userid");

            Assert.assertThat(results[9][0], Matchers.is("Wendy"));
            Assert.assertThat(results[9][1], Matchers.is(10));
        }
    }

    @Test
    public void canSampling_withRelativeFraction_andTakeFromTop() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 3, 22, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.getQuery().toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(2));

            final Object[][] results =
                getValidator().executeQuery(samplingQuery.getQuery().toString(), null, "username", "userid");

            Assert.assertThat(results[0][0], Matchers.is("Sarah"));
            Assert.assertThat(results[1][1], Matchers.is(2));
        }
    }

    @Test
    public void canSampling_withAbsoluteCount_andRandom() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 5, 5, false, null, false, 0, true);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.getQuery());
            Assert.assertThat(actualRowNumbers, Matchers.is(5));
        }
    }

    @Test
    public void canSampling_withAbsoluteCount_andRandomSeed() throws Exception {
        Assume.assumeTrue(supportRandomSeeed());

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 5, 22, false, null, true, 123456, true);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final Object[][] result1 = getValidator().executeQuery(samplingQuery.getQuery(), null, "username");
            Assert.assertThat(result1, Matchers.arrayWithSize(2));

            final Object[][] result2 = getValidator().executeQuery(samplingQuery.getQuery(), null, "username");
            Assert.assertThat(result2, Matchers.equalTo(result1));
        }
    }

    @Test
    public void failSampling_withAbsoluteCount_andRandomSeed() throws Exception {
        Assume.assumeFalse(supportRandomSeeed());

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 5, 22, false, null, true, 123456, true);

            // expect
            m_thrown.expect(UnsupportedOperationException.class);
            m_thrown.expectMessage("Random seeding is not supported by this database");

            // when
            samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());
        }
    }

    @Test
    public void canSampling_withRelativeFraction_andStratifiedColumns() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 5, 35, true, "username", false, 0);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.getQuery().toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final Object[][] results =
                getValidator().executeQuery(samplingQuery.getQuery().toString(), null, "username", "userid");

            Assert.assertThat(results[0][0], Matchers.is("Bob"));
            Assert.assertThat(results[2][1], Matchers.is(6));
        }
    }

    private static String getBaseQuery(final DBSQLDialect dialect) {
        return "SELECT * FROM " + dialect.delimit("users");
    }

    @Test
    public void canSampling_withAbsoluteCount_andTooMuchAbsoluteCountValue() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 100, 5, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(10));
        }
    }

    @Test
    public void canSampling_withFractaionValue_andZeroPercent() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 100, 0, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(10));

            Assert.assertThat(samplingResult.getWarningMessage().get(),
                Matchers.is("Sampling size is zero. Node returns input query."));
        }
    }

    @Test
    public void canSampling_withAbsoluteStratified_andTooMuchRows() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 100, 0, true, "username", false, 0, false);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(10));

            Assert.assertThat(samplingResult.getWarningMessage().get(),
                Matchers.is("Input query does not contain more rows than requested. Node returns input query."));
        }
    }

    @Test
    public void canSampling_withAbsoluteStratified_andZeroRows() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 0, 0, true, "username", false, 0, false);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final SQLQuery samplingQuery = samplingResult.getQuery();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(10));

            Assert.assertThat(samplingResult.getWarningMessage().get(),
                Matchers.is("Sampling size is zero. Node returns input query."));
        }
    }

    @Test
    public void canSampling_withRelativeStratified_andNullValues() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert_null.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 0, 50, true, "username", false, 0, false);

            // when
            final DBSamplingResult samplingResult =
                samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

            // then
            final String samplingQueryString = samplingResult.getQuery().toString();

            final int actualRowNumbers = getValidator().queryRowNumbers(samplingQueryString);
            Assert.assertThat(actualRowNumbers, Matchers.is(7));

            final Object[][] results =
                getValidator().executeQuery(samplingQueryString, getComparator(), "username", "userid");

            Assert.assertNull(results[0][0]);
            Assert.assertThat(results[3][1], Matchers.is(6));

        }
    }

    private boolean supportRandomSeeed() {
        return getType() == MSAccess.DB_TYPE || getType() == MySQL.DB_TYPE || getType() == Db2.DB_TYPE;
    }

    private static Comparator<Object[]> getComparator() {
        return (o1, o2) -> {
            if (o1[0] == null && o2[0] == null) {
                return 0;
            } else if (o1[0] == null) {
                return -1;
            } else if (o2[0] == null) {
                return 1;
            } else {
                return o1[0].toString().compareTo(o2[0].toString());
            }
        };
    }

}
