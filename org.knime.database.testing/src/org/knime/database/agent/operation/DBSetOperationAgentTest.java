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

package org.knime.database.agent.operation;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.knime.database.TestResources.GENERAL_PATH;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Comparator;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.DBSamplingParameters;
import org.knime.database.agent.sampling.DBSamplingResult;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DBWriterTestHelper;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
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
public class DBSetOperationAgentTest extends AbstractParametrizedDBTest {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    public DBSetOperationAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void checkMinusOperationSupport() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            //when
            final boolean supportMinusOperation =
                session.getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_MINUS_OPERATION);

            //then
            if (MySQL.DB_TYPE == getType()) {
                assertFalse(supportMinusOperation);
            } else {
                assertTrue(supportMinusOperation);
            }

        }
    }

    @Test
    public void canPartition_withAbsoluteCount_andTakeFromTop() throws Exception {

        Assume.assumeFalse(MySQL.DB_TYPE == getType());

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users2", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final SQLQuery query = new SQLQuery("SELECT * FROM " + session.getDialect().delimit("users2"));

            final SQLQuery samplingQuery = getSamplingQuery(session, query, executionMonitor, 3);

            final DBSetOperation operationAgent = session.getAgent(DBSetOperation.class);

            // when
            final SQLQuery partitionQuery = operationAgent.createMinusQuery(query, samplingQuery);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(partitionQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(7));

            final Object[][] results =
                getValidator().executeQuery(partitionQuery.toString(), getComparator(), "username", "userid");

            Assert.assertThat(results[0][0], Matchers.is("Bob"));
            Assert.assertThat(results[2][1], Matchers.is(6));
            Assert.assertThat(results[6][0], Matchers.is("Wendy"));
        }
    }

    @Test
    public void canPartition_withSampleBaseQuery_withAbsoluteCount_andTakeFromTop() throws Exception {

        Assume.assumeFalse(MySQL.DB_TYPE == getType());

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users2", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert.csv", 1, true);

            final SQLQuery query = getSamplingQuery(session,
                new SQLQuery("SELECT * FROM " + session.getDialect().delimit("users2")), executionMonitor, 9);

            final SQLQuery samplingQuery = getSamplingQuery(session, query, executionMonitor, 3);

            final DBSetOperation operationAgent = session.getAgent(DBSetOperation.class);

            // when
            final SQLQuery partitionQuery = operationAgent.createMinusQuery(query, samplingQuery);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(partitionQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(6));

            final Object[][] results =
                getValidator().executeQuery(partitionQuery.toString(), getComparator(), "username", "userid");

            Assert.assertThat(results[0][0], Matchers.is("Bob"));
            Assert.assertThat(results[2][1], Matchers.is(6));
            Assert.assertThat(results[5][0], Matchers.is("Tiffany"));
        }
    }

    private static SQLQuery getSamplingQuery(final CloseableDBSession session, final SQLQuery query,
        final ExecutionMonitor executionMonitor, final int absoluteValue)
        throws CanceledExecutionException, SQLException, IOException, InvalidSettingsException {
        final DBSampling samplingAgent = session.getAgent(DBSampling.class);

        final DBSamplingParameters parameters =
            new DBSamplingParameters(query, true, absoluteValue, 5, false, null, false, 0, false);

        final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(executionMonitor, parameters,
            DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
            .newDefaultExternalToKnimeMappingConfiguration());

        final SQLQuery samplingQuery = samplingResult.getQuery();
        return samplingQuery;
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
