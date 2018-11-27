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

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.DefaultNodeProgressMonitor;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;

/**
 * An execution monitor with auto-cancellation triggered by timeout event.
 *
 * @author Viktor Buria
 */
public class TimeoutExecutionMonitor extends ExecutionMonitor {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(TimeoutExecutionMonitor.class);

    private static final int MILLISECONDS_IN_SECOND = 1000;

    private static final long TIMEOUT_WATCHER_SLEEP_INTERVAL_MS = 200;

    private static final String TIMEOUT_WATCHER_THREAD_NAME = TimeoutExecutionMonitor.class.getSimpleName();

    private static final Map<TimeoutNodeProgressMonitor, Pair<Long, Integer>> MONITORS = new LinkedHashMap<>();

    // The timeout tracker thread
    private static final Thread TIMEOUT_WATCHER_THREAD = new Thread(() -> {
        while (true) {
            try {
                Thread.sleep(TIMEOUT_WATCHER_SLEEP_INTERVAL_MS);
            } catch (InterruptedException e) {
                LOGGER.warn(TIMEOUT_WATCHER_THREAD_NAME + " thread was interrupted.");
                // ignore
            }
            final Iterator<Entry<TimeoutNodeProgressMonitor, Pair<Long, Integer>>> iterator =
                MONITORS.entrySet().iterator();

            while (iterator.hasNext()) {
                final Entry<TimeoutNodeProgressMonitor, Pair<Long, Integer>> entry = iterator.next();
                final long startTime = entry.getValue().getFirst();
                final long timeoutInterval = entry.getValue().getSecond() * MILLISECONDS_IN_SECOND;

                if (System.currentTimeMillis() > startTime + timeoutInterval) {

                    final TimeoutNodeProgressMonitor monitor = entry.getKey();
                    monitor.m_timeout = true;
                    iterator.remove();
                }
            }
        }
    }, TIMEOUT_WATCHER_THREAD_NAME);
    static {
        TIMEOUT_WATCHER_THREAD.setDaemon(true);
        TIMEOUT_WATCHER_THREAD.start();
    }

    private static final class TimeoutNodeProgressMonitor extends DefaultNodeProgressMonitor {

        private final String m_timeoutMessage;

        private volatile boolean m_timeout;

        /**
         * Constructs a {@link TimeoutNodeProgressMonitor} object.
         *
         * @param timeoutInterval a time interval in seconds before an execution monitor cancellation
         * @param timeoutMessage an error message to be display when timeout happens
         */
        TimeoutNodeProgressMonitor(final int timeoutInterval, final String timeoutMessage) {
            MONITORS.put(this, new Pair<Long, Integer>(System.currentTimeMillis(), timeoutInterval));
            m_timeoutMessage = timeoutMessage;
        }

        @Override
        public void checkCanceled() throws CanceledExecutionException {
            if (m_timeout) {
                throw new CanceledExecutionException(m_timeoutMessage);
            }
            super.checkCanceled();
        }

    }

    /**
     * Constructs a {@link TimeoutExecutionMonitor} object with a default timeout error message.
     *
     * @param timeoutInterval a time interval in seconds before an execution monitor cancellation
     */
    public TimeoutExecutionMonitor(final int timeoutInterval) {
        super(new TimeoutNodeProgressMonitor(timeoutInterval, "Timeout"));
    }

    /**
     * Constructs a {@link TimeoutExecutionMonitor} object.
     *
     * @param timeoutInterval a time interval in seconds before an execution monitor cancellation
     * @param timeoutMessage an error message to be display when timeout happens
     */
    public TimeoutExecutionMonitor(final int timeoutInterval, final String timeoutMessage) {
        super(new TimeoutNodeProgressMonitor(timeoutInterval, timeoutMessage));
    }

}
