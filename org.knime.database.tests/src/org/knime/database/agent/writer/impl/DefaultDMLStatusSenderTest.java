/*
 * ------------------------------------------------------------------------
 *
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
 * ---------------------------------------------------------------------
 */

package org.knime.database.agent.writer.impl;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.database.agent.writer.dml.DMLStatus;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.agent.writer.impl.dml.DefaultDMLStatus;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DefaultDMLStatusSenderTest {

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private DataRow m_dataRow;

    @Mock
    private DMLStatusListener m_firstDMLStatusListener;

    @Mock
    private DMLStatusListener m_secondDMLStatusListener;

    @Test
    public void canSendDMLStatus_whenNoListeners() {
        // given
        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();

        // when
        dmlStatusSender.sendStatusToListeners(m_dataRow, 3);
    }

    @Test
    public void canSendDMLStatus_whenListenersAreAvailable() {
        // given
        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();
        dmlStatusSender.addStatusListener(m_firstDMLStatusListener);
        dmlStatusSender.addStatusListener(m_secondDMLStatusListener);

        // when
        dmlStatusSender.sendStatusToListeners(m_dataRow, 3);
        dmlStatusSender.sendStatusToListeners(m_dataRow, 3, new SQLException("a"));

        // then
        verify(m_firstDMLStatusListener, times(2)).accept(any(DMLStatus[].class));
        verify(m_secondDMLStatusListener, times(2)).accept(any(DMLStatus[].class));
    }

    @Test
    public void canSendDMLStatuses_whenListenersAreAvailable() {
        // given
        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();
        dmlStatusSender.addStatusListener(m_firstDMLStatusListener);
        dmlStatusSender.addStatusListener(m_secondDMLStatusListener);
        final DMLStatus[] dmlStatuses =
            new DMLStatus[]{new DefaultDMLStatus(m_dataRow, 3), new DefaultDMLStatus(m_dataRow, 3)};

        // when
        dmlStatusSender.sendStatusesToListeners(dmlStatuses);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(any(DMLStatus[].class));
        verify(m_secondDMLStatusListener, times(1)).accept(any(DMLStatus[].class));
    }

    @Test
    public void canSendDMLStatusesWithSameWarning_whenWarningListenersAreAvailable_andResultsIsNull() {
        // given
        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();
        dmlStatusSender.addStatusListener(m_firstDMLStatusListener);
        dmlStatusSender.addStatusListener(m_secondDMLStatusListener);
        final List<DataRow> dataRows = Arrays.asList(m_dataRow, m_dataRow);

        final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);
        final ArgumentCaptor<DMLStatus[]> dmlStatusSecondCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

        // when
        dmlStatusSender.sendStatusesToListeners(dataRows, null, null);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());
        verify(m_secondDMLStatusListener, times(1)).accept(dmlStatusSecondCaptor.capture());

        final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();
        final List<DMLStatus[]> secondCapturedStatuses = dmlStatusSecondCaptor.getAllValues();

        assertEquals(firstCapturedStatuses.get(0).length, secondCapturedStatuses.get(0).length);

        for (final DMLStatus status : firstCapturedStatuses.get(0)) {
            assertEquals(Statement.EXECUTE_FAILED, status.getNoOfRowsAffected());
        }
    }

    @Test
    public void
        canSendDMLStatusesWithSameWarning_whenWarningListenerIsAvailable_andResultsLenghtNotEqualsToDataRowsLenght() {
        // given
        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();
        dmlStatusSender.addStatusListener(m_firstDMLStatusListener);
        final List<DataRow> dataRows = Arrays.asList(m_dataRow, m_dataRow);

        final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

        final int[] results = new int[]{1};

        // when
        dmlStatusSender.sendStatusesToListeners(dataRows, results, null);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());

        final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();

        for (final DMLStatus status : firstCapturedStatuses.get(0)) {
            assertEquals(Statement.EXECUTE_FAILED, status.getNoOfRowsAffected());
        }
    }

    @Test
    public void
        canSendDMLStatusesWithSameWarningForFailedRows_whenWarningListenerIsAvailable_andExceptionsArrayIsNull() {
        // given
        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();
        dmlStatusSender.addStatusListener(m_firstDMLStatusListener);
        final List<DataRow> dataRows = Arrays.asList(m_dataRow, m_dataRow);
        final int[] results = new int[]{1, -3};

        final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

        // when
        dmlStatusSender.sendStatusesToListeners(dataRows, results, null);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());
        final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();

        assertEquals(1L, firstCapturedStatuses.get(0)[0].getNoOfRowsAffected());
        assertEquals(Statement.EXECUTE_FAILED, firstCapturedStatuses.get(0)[1].getNoOfRowsAffected());
    }

    @Test
    public void canSendDMLStatusesWithValidWarnings_whenWarningListenerIsAvailable() {
        // given
        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();
        dmlStatusSender.addStatusListener(m_firstDMLStatusListener);
        final List<DataRow> dataRows = Arrays.asList(m_dataRow, m_dataRow, m_dataRow);
        final int[] results = new int[]{1, -3, -3};

        final SQLException firstException = new SQLException("b");
        final SQLException secondException = new SQLException("b");
        final SQLException thirdException = new SQLException("a");
        firstException.setNextException(secondException);
        secondException.setNextException(thirdException);

        final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

        // when
        dmlStatusSender.sendStatusesToListeners(dataRows, results, firstException);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());
        final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();

        assertEquals(1L, firstCapturedStatuses.get(0)[0].getNoOfRowsAffected());
        assertEquals("a", firstCapturedStatuses.get(0)[1].getWarning().getMessage());
        assertEquals("b", firstCapturedStatuses.get(0)[2].getWarning().getMessage());
    }

}
