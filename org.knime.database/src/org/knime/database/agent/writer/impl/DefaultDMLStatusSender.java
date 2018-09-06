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
import org.knime.database.agent.writer.impl.dml.DefaultDMLStatus;

/**
 * This is the default Status and Warning Sender implementation for DBWriter.
 *
 * @author Mor Kalla
 */
public class DefaultDMLStatusSender {

    private final List<DMLStatusListener> m_dmlStatusListenerList = new ArrayList<>();

    /**
     * Adds a {@link DMLStatusListener} to listeners.
     *
     * @param statusListener the {@link DMLStatusListener} object to add
     */
    public void addStatusListener(final DMLStatusListener statusListener) {
        m_dmlStatusListenerList.add(statusListener);

    }

    /**
     * Sends a single status to listeners.
     *
     * @param dataRow the current data row
     * @param result the result for data row
     */
    public void sendStatusToListeners(final DataRow dataRow, final int result) {
        final DMLStatus[] dmlStatus = new DefaultDMLStatus[]{new DefaultDMLStatus(dataRow, result)};
        sendStatusesToListeners(dmlStatus);
    }

    /**
     * Sends a single status to listeners.
     *
     * @param dataRow the current data row
     * @param result the result for data row
     * @param warning the {@link SQLException} object from database
     */
    public void sendStatusToListeners(final DataRow dataRow, final int result, final SQLException warning) {
        final DMLStatus[] dmlStatus = new DefaultDMLStatus[]{new DefaultDMLStatus(dataRow, result, warning)};
        sendStatusesToListeners(dmlStatus);
    }

    /**
     * Sends statuses to listeners based on results and exception.
     *
     * @param dataRows - data rows that was executed by batch
     * @param results - result array from database
     * @param sqlException - original exception from database
     */
    public void sendStatusesToListeners(final List<DataRow> dataRows, final int[] results,
        final SQLException sqlException) {

        final int count = dataRows.size();
        if (results != null && results.length == count) {
            final Stack<SQLException> sqlExceptions = makeExceptionStack(sqlException);
            final DMLStatus[] dmlStatusArray = makeStatusForEveryRow(dataRows, results, sqlExceptions);
            sendStatusesToListeners(dmlStatusArray);
        } else {
            final DMLStatus[] dmlStatusArray = makeDMLStatusesWithTheSameWarning(dataRows);
            sendStatusesToListeners(dmlStatusArray);
        }
    }

    /**
     * Iterates through the SQL exceptions and creates a stack.
     *
     * @param sqlException the {@link SQLException} from database
     * @return stack of {@link SQLException}s
     */
    protected Stack<SQLException> makeExceptionStack(final SQLException sqlException) {

        if (sqlException != null) {
            final Stack<SQLException> sqlExceptions = new Stack<>();
            sqlException.forEach(ex -> {
                sqlExceptions
                    .add(ex instanceof SQLException ? (SQLException)ex : new SQLException(ex.getMessage(), ex));
            });
            return sqlExceptions;

        } else {
            return null;
        }
    }

    /**
     * Creates a status for every row for the input list.
     *
     * @param dataRows the data rows that was executed by batch
     * @param results the result array from database
     * @param sqlExceptions the SQL exception stack from the original SQL exception
     * @return {@link DMLStatus} array to send
     */
    protected DMLStatus[] makeStatusForEveryRow(final List<DataRow> dataRows, final int[] results,
        final Stack<SQLException> sqlExceptions) {

        final DMLStatus[] dmlStatuses = new DefaultDMLStatus[dataRows.size()];
        for (int i = 0; i < dataRows.size(); i++) {
            final DataRow row = dataRows.get(i);
            dmlStatuses[i] = (results[i] == Statement.EXECUTE_FAILED)
                ? makeStatusWithRealOrFakeWarning(row, sqlExceptions) : new DefaultDMLStatus(row, results[i]);
        }
        return dmlStatuses;
    }

    /**
     * Creates {@link DMLStatus} for the current row, based on SQL exceptions.
     *
     * @param row the current data row
     * @param sqlExceptions the SQL exception stack from the original SQL exception
     * @return {@link DMLStatus} for current row
     */
    protected DMLStatus makeStatusWithRealOrFakeWarning(final DataRow row, final Stack<SQLException> sqlExceptions) {
        final SQLException exception = isEmpty(sqlExceptions)
            ? new SQLException("Something happened with this row while batch execution.") : sqlExceptions.pop();

        return new DefaultDMLStatus(row, Statement.EXECUTE_FAILED, exception);
    }

    private static boolean isEmpty(final Stack<SQLException> sqlExceptions) {
        return sqlExceptions == null || sqlExceptions.isEmpty();
    }

    /**
     * Creates the DML statuses with the same warning message.
     *
     * @param dataRows the data rows that was executed by batch
     * @return {@link DMLStatus} array to send
     */
    protected DMLStatus[] makeDMLStatusesWithTheSameWarning(final List<DataRow> dataRows) {
        final DMLStatus[] dmlStatuses = new DefaultDMLStatus[dataRows.size()];
        int i = 0;
        for (DataRow row : dataRows) {
            dmlStatuses[i] = (new DefaultDMLStatus(row, Statement.EXECUTE_FAILED,
                new SQLException("Something happened while batch execution. Some of the rows could be executed.")));
            i++;
        }
        return dmlStatuses;
    }

    /**
     * Sends the statuses to listeners.
     *
     * @param dmlStatuses the {@link DMLStatus} array to send
     */
    protected void sendStatusesToListeners(final DMLStatus[] dmlStatuses) {
        for (DMLStatusListener listener : m_dmlStatusListenerList) {
            listener.accept(dmlStatuses);
        }
    }

}
