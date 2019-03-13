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

package org.knime.database.deprecated;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.sql.BatchUpdateException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.database.agent.writer.dml.DMLStatus;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.agent.writer.impl.DefaultDMLStatusSender;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DefaultDMLStatusSenderFunctionalTest extends AbstractParametrizedDBTest {

    public DefaultDMLStatusSenderFunctionalTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private DataRow m_dataRow;

    @Mock
    private DMLStatusListener m_firstDMLStatusListener;

    @Mock
    private DMLStatusListener m_secondDMLStatusListener;

    @Test
    public void test() {
        assertTrue(true);
    }

    @Test
    @Ignore
    public void canSendDMLStatusesWithValidWarnings_whenWarningListenerIsAvailable() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR);
                Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
                PreparedStatement ps1 = connection.prepareStatement("INSERT INTO user1 (userid, username) VALUES (?,?)");
                PreparedStatement ps2 = connection.prepareStatement("INSERT INTO user1 (userid, username) VALUES (?,?)");) {

            final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();
            dmlStatusSender.addStatusListener(m_firstDMLStatusListener);

            createTableFromSQL(connection,
                "CREATE TABLE user1" + "( " + "userid integer, " + "username VARCHAR(255), " + "CONSTRAINT PK_USERID PRIMARY KEY (userid), "
                    + "CONSTRAINT CHK_USERID CHECK (userid < 5), " + "CONSTRAINT CHK_USERNAME CHECK (username <> 'user3') " + ")");

            // first batch
            ps1.setInt(1, 1);
            ps1.setString(2, "user1");
            ps1.addBatch();

            int secondId = 6;
            if (MySQL.DB_TYPE.equals(getType())) {
                secondId = 1;
            }

            ps1.setInt(1, secondId);
            ps1.setString(2, "user2");
            ps1.addBatch();

            // second batch
            ps2.setInt(1, 7);
            ps2.setString(2, "user1");
            ps2.addBatch();
            ps2.setInt(1, 2);
            ps2.setString(2, "user3");
            ps2.addBatch();

            final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);
            final ArgumentCaptor<DMLStatus[]> dmlStatusSecondCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

            final List<DataRow> dataRowsFirstBatch = new ArrayList<>();
            dataRowsFirstBatch.add(new DefaultRow("1", new StringCell("user1"), new IntCell(1)));
            dataRowsFirstBatch.add(new DefaultRow("6", new StringCell("user2"), new IntCell(6)));

            final List<DataRow> dataRowsSecondBatch = new ArrayList<>();
            dataRowsSecondBatch.add(new DefaultRow("7", new StringCell("user1"), new IntCell(1)));
            dataRowsSecondBatch.add(new DefaultRow("2", new StringCell("user3"), new IntCell(6)));

            // when

            int[] results = null;
            try {
                results = ps1.executeBatch();
            } catch (final SQLException e) {
                if (e instanceof BatchUpdateException) {
                    results = ((BatchUpdateException)e).getUpdateCounts();
                }

                dmlStatusSender.sendStatusesToListeners(dataRowsFirstBatch, results, e);
            }

            verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());
            final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();

            dmlStatusSender.addStatusListener(m_secondDMLStatusListener);

            try {
                results = ps2.executeBatch();
            } catch (final SQLException e) {
                if (e instanceof BatchUpdateException) {
                    results = ((BatchUpdateException)e).getUpdateCounts();
                }

                dmlStatusSender.sendStatusesToListeners(dataRowsSecondBatch, results, e);
            }

            // then

            if (H2.DB_TYPE.equals(getType()) || MSSQLServer.DB_TYPE.equals(getType())) {
                assertEquals(1L, firstCapturedStatuses.get(0)[0].getNoOfRowsAffected());
                assertThat(firstCapturedStatuses.get(0)[1].getWarning().getMessage(), Matchers.containsString("CHK_USERID"));
            } else {
                assertEquals(-3L, firstCapturedStatuses.get(0)[0].getNoOfRowsAffected());
                assertThat(firstCapturedStatuses.get(0)[1].getWarning().getMessage(), Matchers.containsString("Some of the rows could"));
            }

            verify(m_secondDMLStatusListener, times(1)).accept(dmlStatusSecondCaptor.capture());
            final List<DMLStatus[]> secondCapturedStatuses = dmlStatusSecondCaptor.getAllValues();

            if (H2.DB_TYPE.equals(getType()) || MSSQLServer.DB_TYPE.equals(getType())) {
                assertThat(secondCapturedStatuses.get(0)[0].getWarning().getMessage(), Matchers.containsString("CHK_USERID"));
                assertThat(secondCapturedStatuses.get(0)[1].getWarning().getMessage(), Matchers.containsString("CHK_USERNAME"));
            } else {
                assertThat(secondCapturedStatuses.get(0)[0].getWarning().getMessage(), Matchers.containsString("Some of the rows could"));
                assertThat(secondCapturedStatuses.get(0)[1].getWarning().getMessage(), Matchers.containsString("Some of the rows could"));
            }

            ps1.close();
            ps2.close();

        }
    }

    private static void createTableFromSQL(final Connection connection, final String sql) throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

}
