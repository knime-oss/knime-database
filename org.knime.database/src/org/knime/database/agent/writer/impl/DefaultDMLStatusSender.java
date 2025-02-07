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

import static java.util.Collections.emptyList;
import static java.util.Objects.requireNonNull;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;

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

    private static final DefaultDMLStatusSender NOOP_STATUS_SENDER = new DefaultDMLStatusSender(emptyList()) {
        @Override
        public void sendStatusesToListeners(final List<DataRow> dataRows, final int[] results,
            final SQLException sqlException) {
            // Nothing is sent.
        }

        @Override
        public void sendStatusToListeners(final DataRow dataRow, final int result) {
            // Nothing is sent.
        }

        @Override
        public void sendStatusToListeners(final DataRow dataRow, final int result, final SQLException warning) {
            // Nothing is sent.
        }

        @Override
        protected void sendStatusesToListeners(final DMLStatus[] dmlStatuses) {
            throw new UnsupportedOperationException();
        }
    };

    /**
     * Gets a {@link DefaultDMLStatusSender} object that can never have any listeners and does not process the status
     * information it receives.
     *
     * @return an immutable {@link DefaultDMLStatusSender} object.
     */
    public static DefaultDMLStatusSender getNoopStatusSender() {
        return NOOP_STATUS_SENDER;
    }

    private final List<DMLStatusListener> m_dmlStatusListenerList;

    /**
     * Constructs a {@link DefaultDMLStatusSender} object.
     */
    public DefaultDMLStatusSender() {
        this(new ArrayList<>());
    }

    private DefaultDMLStatusSender(final List<DMLStatusListener> dmlStatusListeners) {
        m_dmlStatusListenerList = requireNonNull(dmlStatusListeners, "dmlStatusListeners");
    }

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
            final Deque<SQLException> sqlExceptions = makeExceptionStack(sqlException);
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
    protected Deque<SQLException> makeExceptionStack(final SQLException sqlException) {
        if (sqlException != null) {
            final Deque<SQLException> sqlExceptions = new LinkedList<>();
            sqlException.forEach(ex -> {
                sqlExceptions
                    .push(ex instanceof SQLException ? (SQLException)ex : new SQLException(ex.getMessage(), ex));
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
        final Deque<SQLException> sqlExceptions) {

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
    protected DMLStatus makeStatusWithRealOrFakeWarning(final DataRow row, final Deque<SQLException> sqlExceptions) {
        final SQLException exception = isEmpty(sqlExceptions)
            ? new SQLException("Something happened with this row while batch execution.") : sqlExceptions.pop();

        return new DefaultDMLStatus(row, Statement.EXECUTE_FAILED, exception);
    }

    private static boolean isEmpty(final Deque<SQLException> sqlExceptions) {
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
