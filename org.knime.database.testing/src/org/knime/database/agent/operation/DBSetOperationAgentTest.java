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
@SuppressWarnings({"javadoc", "deprecation"})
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
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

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
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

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

    private SQLQuery getSamplingQuery(final CloseableDBSession session, final SQLQuery query,
        final ExecutionMonitor executionMonitor, final int absoluteValue)
        throws CanceledExecutionException, SQLException, IOException, InvalidSettingsException {
        final DBSampling samplingAgent = session.getAgent(DBSampling.class);

        final DBSamplingParameters parameters =
            new DBSamplingParameters(query, true, absoluteValue, 5, false, null, false, 0, false);

        final DBSamplingResult samplingResult =
            samplingAgent.createSamplingQuery(executionMonitor, parameters, createExternalToKnimeMapping());

        return samplingResult.getQuery();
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
