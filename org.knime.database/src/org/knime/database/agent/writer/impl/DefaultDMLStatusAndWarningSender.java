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

package org.knime.database.agent.writer.impl;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import org.knime.core.data.DataRow;
import org.knime.database.agent.writer.dml.DMLStatus;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.agent.writer.dml.DMLWarning;
import org.knime.database.agent.writer.dml.DMLWarningListener;
import org.knime.database.agent.writer.impl.dml.DefaultDMLStatus;
import org.knime.database.agent.writer.impl.dml.DefaultDMLWarning;

/**
 * This is the default Status and Warning Sender implementation for DBWriter.
 * 
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDMLStatusAndWarningSender {

    final List<DMLStatusListener> m_dmlStatusListenerList = new ArrayList<>();

    final List<DMLWarningListener> m_dmlWarningListenerList = new ArrayList<>();

    /**
     * add a @{DMLStatusListener} to listeners
     * 
     * @param statusListener
     */
    public void addStatusListener(final DMLStatusListener statusListener) {
        m_dmlStatusListenerList.add(statusListener);

    }

    /**
     * add a @{DMLWarningListener} to listeners
     * 
     * @param warningListener
     */
    public void addWarningListener(final DMLWarningListener warningListener) {
        m_dmlWarningListenerList.add(warningListener);
    }

    /**
     * send a single status to listeners
     * 
     * @param dataRow - current data row
     * @param result - result for data row
     */
    public void sendStatusToListeners(final DataRow dataRow, final int result) {
        DMLStatus[] dmlStatus = new DefaultDMLStatus[]{new DefaultDMLStatus(dataRow, result)};
        sendStatusesToListeners(dmlStatus);
    }

    /**
     * send a single status to listeners
     * 
     * @param dataRow - current data row
     * @param result - result for data row
     * @param warning - @{SQLException} exception from database
     */
    public void sendStatusToListeners(final DataRow dataRow, final int result, final SQLException warning) {
        DMLStatus[] dmlStatus = new DefaultDMLStatus[]{new DefaultDMLStatus(dataRow, result, warning)};
        sendStatusesToListeners(dmlStatus);
    }

    /**
     * send statuses to listeners based on results and exception
     * 
     * @param dataRows - data rows that was executed by batch
     * @param results - result array from database
     * @param sqlException - original exception from database
     */
    public void sendStatusesToListeners(final List<DataRow> dataRows, final int[] results,
        final SQLException sqlException) {

        int count = dataRows.size();
        if (results != null && results.length == count) {
            Stack<SQLException> sqlExceptions = makeExceptionStack(sqlException);
            DMLStatus[] dmlStatusArray = makeStatusForEveryRow(dataRows, results, sqlExceptions);
            sendStatusesToListeners(dmlStatusArray);
        } else {
            DMLStatus[] dmlStatusArray = makeDMLStatusesWithTheSameWarning(dataRows);
            sendStatusesToListeners(dmlStatusArray);
        }
    }

    /**
     * iterate through sql exceptions and make a stack
     * 
     * @param sqlException - original exception from database
     * @return stack of @{SQLException}
     */
    protected Stack<SQLException> makeExceptionStack(final SQLException sqlException) {

        if (sqlException != null) {
            Stack<SQLException> sqlExceptions = new Stack<>();
            sqlException.forEach(ex -> {
                sqlExceptions.add((SQLException)ex);
            });
            return sqlExceptions;

        } else {
            return null;
        }
    }

    /**
     * @param dataRows - data rows that was executed by batch
     * @param results - result array from database
     * @param sqlExceptions - sql exception stack from the original sql exception
     * @return @{DMLStatus} array to send
     */
    protected DMLStatus[] makeStatusForEveryRow(final List<DataRow> dataRows, final int[] results,
        final Stack<SQLException> sqlExceptions) {

        DMLStatus[] dmlStatuses = new DefaultDMLStatus[dataRows.size()];
        int i = 0;
        for (DataRow row : dataRows) {
            if (results[i] == Statement.EXECUTE_FAILED) {
                dmlStatuses[i] = makeStatusWithRealOrFakeWarning(row, sqlExceptions);
            } else {
                dmlStatuses[i] = new DefaultDMLStatus(row, results[i]);
            }
            i++;
        }
        return dmlStatuses;
    }

    /**
     * create @{DMLStatus} for the current row, based on sql exceptions
     * 
     * @param row - current data row
     * @param sqlExceptions - sql exception stack from the original sql exception
     * @return @{DMLStatus} for current row
     */
    protected DMLStatus makeStatusWithRealOrFakeWarning(final DataRow row, final Stack<SQLException> sqlExceptions) {
        DMLStatus dmlStatus;
        if (sqlExceptions == null || sqlExceptions.isEmpty()) {
            dmlStatus = new DefaultDMLStatus(row, Statement.EXECUTE_FAILED,
                new SQLException("Something happened with this row while batch execution."));
        } else {
            dmlStatus = new DefaultDMLStatus(row, Statement.EXECUTE_FAILED, sqlExceptions.pop());
        }
        return dmlStatus;
    }

    /**
     * @param dataRows - data rows that was executed by batch
     * @return @{DMLStatus} array to send
     */
    protected DMLStatus[] makeDMLStatusesWithTheSameWarning(final List<DataRow> dataRows) {
        DMLStatus[] dmlStatuses = new DefaultDMLStatus[dataRows.size()];
        int i = 0;
        for (DataRow row : dataRows) {
            dmlStatuses[i] = (new DefaultDMLStatus(row, Statement.EXECUTE_FAILED,
                new SQLException("Something happened while batch execution. Some of the rows could be executed.")));
            i++;
        }
        return dmlStatuses;
    }

    /**
     * @param dmlStatuses - @{DMLStatus} array to send
     */
    public void sendStatusesToListeners(final DMLStatus[] dmlStatuses) {
        for (DMLStatusListener listener : m_dmlStatusListenerList) {
            listener.accept(dmlStatuses);
        }
    }

    /**
     * @param warning
     * @param cause - @{SQLException} from database
     */
    public void sendWarningToListeners(final String warning, final SQLException cause) {
        DMLWarning dmlWarning = new DefaultDMLWarning(warning, cause);
        sendWarningToListeners(dmlWarning);
    }

    /**
     * @param dmlWarning - @{DMLWarning} warning
     */
    public void sendWarningToListeners(final DMLWarning dmlWarning) {
        for (DMLWarningListener listener : m_dmlWarningListenerList) {
            listener.accept(dmlWarning);
        }
    }

}
