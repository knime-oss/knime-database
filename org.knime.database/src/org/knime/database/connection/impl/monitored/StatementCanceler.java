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
 *   May 15, 2018 (Noemi_Balassa): created
 */
package org.knime.database.connection.impl.monitored;

import static java.util.concurrent.TimeUnit.MILLISECONDS;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;

/**
 * A representation of a JDBC SQL statement cancellation task that ceases to poll monitoring events when closed.
 *
 * @author Noemi Balassa
 */
// Needs to be public for testing reasons.
public class StatementCanceler implements AutoCloseable {
    private static class Canceler implements Runnable {
        // Immutable exception not to waste resources.
        private static final RuntimeException TASK_CANCELER = new RuntimeException("Canceled.", null, false, false) {
            private static final long serialVersionUID = 5421125246363688371L;
        };

        private static final NodeLogger LOGGER = NodeLogger.getLogger(Canceler.class);

        private final ExecutionMonitor m_monitor;

        private final Statement m_statement;

        Canceler(final Statement statement, final ExecutionMonitor monitor) {
            m_statement = Objects.requireNonNull(statement, "statement");
            m_monitor = Objects.requireNonNull(monitor, "monitor");
        }

        @Override
        public void run() {
            try {
                m_monitor.checkCanceled();
            } catch (final CanceledExecutionException exception) {
                try {
                    LOGGER.debug("Canceling the executing statement.");
                    m_statement.cancel();
                    LOGGER.debug("The executing statement has been canceled.");
                } catch (Error | RuntimeException | SQLException error) {
                    LOGGER.error("Statement could not be canceled: " + error, error);
                }
                throw TASK_CANCELER;
            }
        }
    }

    private static class StatementCancelerThreadFactory implements ThreadFactory {
        private static final ThreadGroup THREAD_GROUP = new ThreadGroup("KNIME JDBC Statement Cancellation");

        private final AtomicInteger m_threadNumber = new AtomicInteger(1);

        StatementCancelerThreadFactory() {
            // Visibility.
        }

        @Override
        public Thread newThread(final Runnable r) {
            final Thread thread =
                new Thread(THREAD_GROUP, r, "KNIME-Statement-Canceler-" + m_threadNumber.getAndIncrement(), 0);
            thread.setDaemon(true);
            thread.setPriority(Thread.NORM_PRIORITY);
            return thread;
        }
    }

    private static final int SIZE_SCHEDULED_THREAD_POOL_CORE = 4;

    private static final ScheduledExecutorService STATEMENT_CANCELER_EXECUTOR =
        Executors.newScheduledThreadPool(SIZE_SCHEDULED_THREAD_POOL_CORE, new StatementCancelerThreadFactory());

    private final Canceler m_canceler;

    private final ScheduledFuture<?> m_future;

    /**
     * Constructs a {link StatementCanceler}.
     *
     * @param statement the SQL {@link Statement}.
     * @param monitor the {@link ExecutionMonitor}.
     * @param pollingPeriod the time interval in milliseconds that defines, how frequently to check the cancellation
     *            state.
     */
    StatementCanceler(final Statement statement, final ExecutionMonitor monitor, final int pollingPeriod) {
        m_canceler = new Canceler(statement, monitor);
        m_future = STATEMENT_CANCELER_EXECUTOR.scheduleAtFixedRate(m_canceler, 0L, pollingPeriod, MILLISECONDS);
    }

    @Override
    public void close() {
        synchronized (m_canceler) {
            m_future.cancel(false);
        }
    }
}
