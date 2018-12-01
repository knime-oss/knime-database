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
 *
 * History
 *   Nov 26, 2018 (viktor): created
 */
package org.knime.database.util;

import static java.util.concurrent.TimeUnit.MILLISECONDS;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.DefaultNodeProgressMonitor;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;

/**
 * An execution monitor with auto-cancellation triggered by timeout event.
 *
 * @author Viktor Buria
 */
public class TimeoutExecutionMonitor extends ExecutionMonitor {

    private static final int SIZE_SCHEDULED_THREAD_POOL_CORE = 1;

    private static final ScheduledExecutorService CANCELER_EXECUTOR =
        Executors.newScheduledThreadPool(SIZE_SCHEDULED_THREAD_POOL_CORE, new CancelerThreadFactory());

    private static class CancelerThreadFactory implements ThreadFactory {
        private static final ThreadGroup THREAD_GROUP = new ThreadGroup("KNIME DB Timeout");

        private final AtomicInteger m_threadNumber = new AtomicInteger(1);

        CancelerThreadFactory() {
            // Visibility.
        }

        @Override
        public Thread newThread(final Runnable r) {
            final Thread thread =
                new Thread(THREAD_GROUP, r, "KNIME-DB-Timeout-Canceler-" + m_threadNumber.getAndIncrement(), 0);
            thread.setDaemon(true);
            thread.setPriority(Thread.NORM_PRIORITY);
            return thread;
        }
    }

    private static final class TimeoutNodeProgressMonitor extends DefaultNodeProgressMonitor {

        private static final NodeLogger LOGGER = NodeLogger.getLogger(TimeoutNodeProgressMonitor.class);

        private final ScheduledFuture<?> m_future;

        private final String m_timeoutMessage;

        /**
         * Constructs a {@link TimeoutNodeProgressMonitor} object.
         *
         * @param timeoutDelay a time interval in milliseconds before an execution monitor cancellation
         *
         * @param timeoutMessage an error message to be display when timeout happens
         */
        TimeoutNodeProgressMonitor(final long timeoutDelay, final String timeoutMessage) {
            m_future = CANCELER_EXECUTOR.schedule(this::setExecuteCanceledDueToTimeout, timeoutDelay, MILLISECONDS);
            m_timeoutMessage = timeoutMessage;
        }

        @Override
        public void checkCanceled() throws CanceledExecutionException {
            if (isCanceled()) {
                // To prevent the appearance of the "AWT blocker activation interrupted: java.lang.InterruptedException"
                //   issue an interrupted status of the current thread is cleared by this method.
                Thread.interrupted();

                throw new CanceledExecutionException(m_timeoutMessage);
            }
        }

        @Override
        public boolean isCanceled() {
            return super.isCanceled();
        }

        /**
         * Finalizes an execution monitoring and stops tracking of a timeout condition.
         */
        public void taskDone() {
            if (!m_future.isDone() && !m_future.isCancelled()) {
                m_future.cancel(false);
            }
        }

        private void setExecuteCanceledDueToTimeout() {
            if (!isCanceled()) {
                LOGGER.debug(m_timeoutMessage);
                setExecuteCanceled();
            }
        }

    }

    private final TimeoutNodeProgressMonitor m_progressMonitor;

    /**
     * Constructs a {@link TimeoutExecutionMonitor} object with a default timeout error message.
     *
     * @param timeoutInterval a time interval in seconds before an execution monitor cancellation
     */
    public TimeoutExecutionMonitor(final int timeoutInterval) {
        this(timeoutInterval, "Timeout");
    }

    /**
     * Constructs a {@link TimeoutExecutionMonitor} object.
     *
     * @param timeoutDelay a time interval in milliseconds before an execution monitor cancellation
     * @param timeoutMessage an error message to be display when timeout happens
     */
    public TimeoutExecutionMonitor(final int timeoutDelay, final String timeoutMessage) {
        super(new TimeoutNodeProgressMonitor(timeoutDelay, timeoutMessage));
        m_progressMonitor = ((TimeoutNodeProgressMonitor)getProgressMonitor());
    }

    /**
     * Checks canceled state.
     *
     * @return {@code true} if the execution has been canceled.
     */
    public boolean isCanceled() {
        return m_progressMonitor.isCanceled();
    }

    /**
     * Finalizes an execution monitoring and stops tracking of a timeout condition.
     */
    public void taskDone() {
        m_progressMonitor.taskDone();
    }

}
