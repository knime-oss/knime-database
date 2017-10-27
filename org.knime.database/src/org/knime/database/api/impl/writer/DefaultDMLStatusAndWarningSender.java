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

package org.knime.database.api.impl.writer;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import org.knime.core.data.DataRow;
import org.knime.database.api.DMLStatus;
import org.knime.database.api.DMLStatusListener;
import org.knime.database.api.DMLWarning;
import org.knime.database.api.DMLWarningListener;
import org.knime.database.api.impl.DefaultDMLStatus;
import org.knime.database.api.impl.DefaultDMLWarning;

/**
 * This is the default Status and Warning Sender implementation for DBWriter.
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDMLStatusAndWarningSender {

    final List<DMLStatusListener> m_dmlStatusListenerList = new ArrayList<>();

    final List<DMLWarningListener> m_dmlWarningListenerList = new ArrayList<>();

    /**
     * @param statusListener
     */
    public void addStatusListener(final DMLStatusListener statusListener) {
        m_dmlStatusListenerList.add(statusListener);

    }

    /**
     * @param warningListener
     */
    public void addWarningListener(final DMLWarningListener warningListener) {
        m_dmlWarningListenerList.add(warningListener);
    }

    /**
     * @param dataRow
     * @param result
     */
    public void sendStatusToListeners(final DataRow dataRow, final int result) {
        DMLStatus[] dmlStatus = new DefaultDMLStatus[]{new DefaultDMLStatus(dataRow, result)};
        sendStatusesToListeners(dmlStatus);
    }

    /**
     * @param dataRow
     * @param result
     * @param warning
     */
    public void sendStatusToListeners(final DataRow dataRow, final int result, final SQLException warning) {
        DMLStatus[] dmlStatus = new DefaultDMLStatus[]{new DefaultDMLStatus(dataRow, result, warning)};
        sendStatusesToListeners(dmlStatus);
    }

    /**
     * @param dataRows
     * @param results
     * @param sqlException
     */
    public void sendStatusesToListeners(final List<DataRow> dataRows, final int[] results,
        final SQLException sqlException) {

        int count = dataRows.size();
        if (results != null && results.length == count) {
            Stack<SQLException> sqlExceptions = checkExceptionNumberAndMakeStackOrClear(results, sqlException);
            DMLStatus[] dmlStatuses = makeStatusForEveryRow(dataRows, results, sqlExceptions);
            sendStatusesToListeners(dmlStatuses);
        } else {
            DMLStatus[] dmlStatusArray =  makeDMLStatusesWithTheSameWarning(dataRows,sqlException);
            sendStatusesToListeners(dmlStatusArray);
        }
    }

    private Stack<SQLException> checkExceptionNumberAndMakeStackOrClear(final int[] results,
        final SQLException sqlException) {

        if (sqlException != null) {
            Stack<SQLException> sqlExceptions= new Stack<>();
            sqlException.forEach( ex -> { sqlExceptions.add((SQLException)ex); } );

            if (sqlExceptions.size() == getFailedRowNumber(results) || sqlExceptions.size()-1 == getFailedRowNumber(results)) {
                return sqlExceptions;
            }
            return null;

        }else {
            return null;
        }
    }

    private Integer getFailedRowNumber(final int[] results) {
        int count = 0;
        for (int i=0;i<results.length;i++) {
            if (results[i] == Statement.EXECUTE_FAILED) {
                count++;
            }
        }
        return count;
    }

    private DMLStatus[] makeStatusForEveryRow(final List<DataRow> dataRows, final int[] results,
        final Stack<SQLException> sqlExcpetions) {

        DMLStatus[] dmlStatuses = new DefaultDMLStatus[dataRows.size()];
        int i = 0;
        for (DataRow row : dataRows) {
            if (results[i] == Statement.EXECUTE_FAILED) {
                dmlStatuses[i] = makeStatusWithRealOrFakeWarning(row, sqlExcpetions);
            }else {
                dmlStatuses[i] = new DefaultDMLStatus(row, results[i]);
            }
            i++;
        }
        return dmlStatuses;
    }

    private DMLStatus makeStatusWithRealOrFakeWarning(final DataRow row, final Stack<SQLException> sqlExcpetions) {
        DMLStatus dmlStatus;
        if (sqlExcpetions == null) {
            dmlStatus = new DefaultDMLStatus(row, Statement.EXECUTE_FAILED,
                 new SQLException("Something happened with this row while batch execution."));
        }else {
            dmlStatus = new DefaultDMLStatus(row, Statement.EXECUTE_FAILED, sqlExcpetions.pop());
        }
        return dmlStatus;
    }

    private DMLStatus[] makeDMLStatusesWithTheSameWarning(final List<DataRow> dataRows, final SQLException sqlException) {
        DMLStatus[] dmlStatuses = new DefaultDMLStatus[dataRows.size()];
        int i = 0;
        for (DataRow row : dataRows) {
            dmlStatuses[i] = ( new DefaultDMLStatus(row, Statement.EXECUTE_FAILED,
                new SQLException("Something happened while batch execution. Some of the rows could be executed. ")) );
            i++;
        }
        return dmlStatuses;
    }

    /**
     * @param dmlStatuses
     */
    public void sendStatusesToListeners(final DMLStatus[] dmlStatuses) {
        for (DMLStatusListener listener : m_dmlStatusListenerList) {
            listener.accept(dmlStatuses);
        }
    }

    /**
     * @param warning
     * @param cause
     */
    public void sendWarningToListeners(final String warning, final SQLException cause) {
        DMLWarning dmlWarning = new DefaultDMLWarning(warning, cause);
        sendWarningToListeners(dmlWarning);
    }

    /**
     * @param dmlWarning
     */
    public void sendWarningToListeners(final DMLWarning dmlWarning) {
        for (DMLWarningListener listener : m_dmlWarningListenerList) {
            listener.accept(dmlWarning);
        }
    }

}
