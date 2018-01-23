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

package org.knime.database.depricated;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;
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
import org.knime.database.DBType;
import org.knime.database.agent.writer.dml.DMLStatus;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.agent.writer.dml.DMLWarningListener;
import org.knime.database.agent.writer.impl.DefaultDMLStatusAndWarningSender;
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
 * @author Mor Kalla, KNIME.com
 */
@Deprecated
@SuppressWarnings("javadoc")
public class DefaultDMLStatusAndWarningSenderFunctionalTest extends AbstractParametrizedDBTest {

    public DefaultDMLStatusAndWarningSenderFunctionalTest(final String testsetName, final Database<?> database) {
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

    @Mock
    private DMLWarningListener m_firstDMLWarningListener;

    @Mock
    private DMLWarningListener m_secondDMLWarningListener;

    @Test
    public void test() {
        assertTrue(true);
    }

    @Test
    @Ignore
    public void givenOneWarningListeners_canSendDMLStatusesWithValidWarnings() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database);
                final Connection connection = session.getConnection();
                final PreparedStatement ps1 = connection.prepareStatement("INSERT INTO user1 (userid, username) VALUES (?,?)");
                final PreparedStatement ps2 = connection.prepareStatement("INSERT INTO user1 (userid, username) VALUES (?,?)");) {

            final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
            dmlStatusAndWarningSender.addStatusListener(m_firstDMLStatusListener);

            createTableFromSQL(connection,
                "CREATE TABLE user1" + "( " + "userid integer, " + "username VARCHAR(255), " + "CONSTRAINT PK_USERID PRIMARY KEY (userid), "
                    + "CONSTRAINT CHK_USERID CHECK (userid < 5), " + "CONSTRAINT CHK_USERNAME CHECK (username <> 'user3') " + ")");

            // first batch
            ps1.setInt(1, 1);
            ps1.setString(2, "user1");
            ps1.addBatch();

            int secondId = 6;
            if (DBType.MY_SQL.equals(m_type)) {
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

                dmlStatusAndWarningSender.sendStatusesToListeners(dataRowsFirstBatch, results, e);
            }

            verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());
            final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();

            dmlStatusAndWarningSender.addStatusListener(m_secondDMLStatusListener);

            try {
                results = ps2.executeBatch();
            } catch (final SQLException e) {
                if (e instanceof BatchUpdateException) {
                    results = ((BatchUpdateException)e).getUpdateCounts();
                }

                dmlStatusAndWarningSender.sendStatusesToListeners(dataRowsSecondBatch, results, e);
            }

            // then

            if (DBType.H2.equals(m_type) || DBType.MS_SQL_SERVER.equals(m_type)) {
                assertEquals(1L, firstCapturedStatuses.get(0)[0].getNoOfRowsAffected());
                assertThat(firstCapturedStatuses.get(0)[1].getWarning().getMessage(), Matchers.containsString("CHK_USERID"));
            } else {
                assertEquals(-3L, firstCapturedStatuses.get(0)[0].getNoOfRowsAffected());
                assertThat(firstCapturedStatuses.get(0)[1].getWarning().getMessage(), Matchers.containsString("Some of the rows could"));
            }

            verify(m_secondDMLStatusListener, times(1)).accept(dmlStatusSecondCaptor.capture());
            final List<DMLStatus[]> secondCapturedStatuses = dmlStatusSecondCaptor.getAllValues();

            if (DBType.H2.equals(m_type) || DBType.MS_SQL_SERVER.equals(m_type)) {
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

    private void createTableFromSQL(final Connection connection, final String sql) throws SQLException {
        final Statement stmt = connection.createStatement();
        stmt.executeUpdate(sql);
        stmt.close();
    }

}
