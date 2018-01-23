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

package org.knime.database.agent.writer;

import static org.junit.Assert.assertEquals;
import static org.mockito.Matchers.any;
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
import org.knime.database.agent.writer.dml.DMLWarning;
import org.knime.database.agent.writer.dml.DMLWarningListener;
import org.knime.database.agent.writer.impl.DefaultDMLStatusAndWarningSender;
import org.knime.database.agent.writer.impl.dml.DefaultDMLStatus;
import org.knime.database.agent.writer.impl.dml.DefaultDMLWarning;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DefaultDMLStatusAndWarningSenderTest {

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
    public void givenZeroListener_canSendDMLStatus() {
        // given
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

        // when
        dmlStatusAndWarningSender.sendStatusToListeners(m_dataRow, 3);
    }

    @Test
    public void givenTwoListeners_canSendDMLStatus() {
        // given
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
        dmlStatusAndWarningSender.addStatusListener(m_firstDMLStatusListener);
        dmlStatusAndWarningSender.addStatusListener(m_secondDMLStatusListener);

        // when
        dmlStatusAndWarningSender.sendStatusToListeners(m_dataRow, 3);
        dmlStatusAndWarningSender.sendStatusToListeners(m_dataRow, 3, new SQLException("a"));

        // then
        verify(m_firstDMLStatusListener, times(2)).accept(any(DMLStatus[].class));
        verify(m_secondDMLStatusListener, times(2)).accept(any(DMLStatus[].class));
    }

    @Test
    public void givenTwoListeners_canSendDMLStatuses() {
        // given
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
        dmlStatusAndWarningSender.addStatusListener(m_firstDMLStatusListener);
        dmlStatusAndWarningSender.addStatusListener(m_secondDMLStatusListener);
        final DMLStatus[] dmlStatuses = new DMLStatus[]{new DefaultDMLStatus(m_dataRow, 3), new DefaultDMLStatus(m_dataRow, 3)};

        // when
        dmlStatusAndWarningSender.sendStatusesToListeners(dmlStatuses);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(any(DMLStatus[].class));
        verify(m_secondDMLStatusListener, times(1)).accept(any(DMLStatus[].class));
    }

    @Test
    public void givenTwoWarningListeners_canSendDMLWarnings() {
        // given
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
        dmlStatusAndWarningSender.addWarningListener(m_firstDMLWarningListener);
        dmlStatusAndWarningSender.addWarningListener(m_secondDMLWarningListener);

        final SQLException cause = new SQLException();
        final String warning = "warning";
        final DMLWarning dmlWarning = new DefaultDMLWarning(warning, cause);

        // when
        dmlStatusAndWarningSender.sendWarningToListeners(warning, cause);
        dmlStatusAndWarningSender.sendWarningToListeners(dmlWarning);

        // then
        verify(m_firstDMLWarningListener, times(2)).accept(any(DMLWarning.class));
        verify(m_secondDMLWarningListener, times(2)).accept(any(DMLWarning.class));
    }

    @Test
    public void givenTwoWarningListeners_canSendDMLStatusesWithSameWarning_whenResultsIsNull() {
        // given
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
        dmlStatusAndWarningSender.addStatusListener(m_firstDMLStatusListener);
        dmlStatusAndWarningSender.addStatusListener(m_secondDMLStatusListener);
        final List<DataRow> dataRows = Arrays.asList(new DataRow[]{m_dataRow, m_dataRow});

        final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);
        final ArgumentCaptor<DMLStatus[]> dmlStatusSecondCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

        // when
        dmlStatusAndWarningSender.sendStatusesToListeners(dataRows, null, null);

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
    public void givenOneWarningListeners_canSendDMLStatusesWithSameWarning_whenResultsLenghtNotEqualsToDataRowsLenght() {
        // given
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
        dmlStatusAndWarningSender.addStatusListener(m_firstDMLStatusListener);
        final List<DataRow> dataRows = Arrays.asList(new DataRow[]{m_dataRow, m_dataRow});

        final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

        final int[] results = new int[]{1};

        // when
        dmlStatusAndWarningSender.sendStatusesToListeners(dataRows, results, null);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());

        final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();

        for (final DMLStatus status : firstCapturedStatuses.get(0)) {
            assertEquals(Statement.EXECUTE_FAILED, status.getNoOfRowsAffected());
        }
    }

    @Test
    public void givenOneWarningListeners_canSendDMLStatusesWithSameWarningForFailedRows_whenExceptionsArrayIsNull() {
        // given
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
        dmlStatusAndWarningSender.addStatusListener(m_firstDMLStatusListener);
        final List<DataRow> dataRows = Arrays.asList(new DataRow[]{m_dataRow, m_dataRow});
        final int[] results = new int[]{1, -3};

        final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

        // when
        dmlStatusAndWarningSender.sendStatusesToListeners(dataRows, results, null);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());
        final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();

        assertEquals(1L, firstCapturedStatuses.get(0)[0].getNoOfRowsAffected());
        assertEquals(Statement.EXECUTE_FAILED, firstCapturedStatuses.get(0)[1].getNoOfRowsAffected());
    }

    @Test
    public void givenOneWarningListeners_canSendDMLStatusesWithValidWarnings() {
        // given
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
        dmlStatusAndWarningSender.addStatusListener(m_firstDMLStatusListener);
        final List<DataRow> dataRows = Arrays.asList(new DataRow[]{m_dataRow, m_dataRow, m_dataRow});
        final int[] results = new int[]{1, -3, -3};

        final SQLException firstException = new SQLException("b");
        final SQLException secondException = new SQLException("b");
        final SQLException thirdException = new SQLException("a");
        firstException.setNextException(secondException);
        secondException.setNextException(thirdException);

        final ArgumentCaptor<DMLStatus[]> dmlStatusFirstCaptor = ArgumentCaptor.forClass(DMLStatus[].class);

        // when
        dmlStatusAndWarningSender.sendStatusesToListeners(dataRows, results, firstException);

        // then
        verify(m_firstDMLStatusListener, times(1)).accept(dmlStatusFirstCaptor.capture());
        final List<DMLStatus[]> firstCapturedStatuses = dmlStatusFirstCaptor.getAllValues();

        assertEquals(1L, firstCapturedStatuses.get(0)[0].getNoOfRowsAffected());
        assertEquals("a", firstCapturedStatuses.get(0)[1].getWarning().getMessage());
        assertEquals("b", firstCapturedStatuses.get(0)[2].getWarning().getMessage());
    }

}
