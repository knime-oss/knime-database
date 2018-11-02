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
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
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
@SuppressWarnings("javadoc")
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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 3, 5, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 30, 5, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 3, 22, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 5, 5, false, null, false, 0, true);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 5, 22, false, null, true, 123456, true);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 5, 22, false, null, true, 123456, true);

            // expect
            m_thrown.expect(UnsupportedOperationException.class);
            m_thrown.expectMessage("Random seeding is not supported by this database");

            // when
            samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());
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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));
            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 5, 35, true, "username", false, 0);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 100, 5, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 100, 0, false, null, false, 0, false);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 100, 0, true, "username", false, 0, false);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, true, 0, 0, true, "username", false, 0, false);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert_null.csv", 1, true);

            final DBSampling samplingAgent = session.getAgent(DBSampling.class);

            final SQLQuery query = new SQLQuery(getBaseQuery(session.getDialect()));

            final DBSamplingParameters parameters =
                new DBSamplingParameters(query, false, 0, 50, true, "username", false, 0, false);

            // when
            final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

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
