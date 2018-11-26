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

package org.knime.database.connection.impl.monitored;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.testing.framework.AbstractTest;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class MonitoredStatementTest extends AbstractTest {
    private static class StatementExecutorThread extends Thread {
        private final Statement m_statement;

        StatementExecutorThread(final Statement statement) {
            m_statement = Objects.requireNonNull(statement, "statement");
            setDaemon(true);
        }

        @Override
        public void run() {
            try {
                m_statement.execute(null);
                fail("Expected to throw.");
            } catch (final SQLException exception) {
                assertThat(exception.getCause(), is(instanceOf(InterruptedException.class)));
            }
        }
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private MonitoredConnection m_connection;

    @Mock
    private ExecutionMonitor m_monitor;

    @Mock
    private Statement m_statement;

    @Test
    public void canCancelExecution() throws CanceledExecutionException, InterruptedException, SQLException {
        // given
        final AtomicBoolean canceled = new AtomicBoolean();
        doAnswer(invocation -> {
            if (canceled.get()) {
                throw new CanceledExecutionException();
            }
            return null;
        }).when(m_monitor).checkCanceled();
        final CountDownLatch setupReadySignal = new CountDownLatch(1);
        when(m_statement.execute(null)).then(invocation -> {
            setupReadySignal.countDown();
            try {
                // A high value just to stop if not getting woken up.
                Thread.sleep(30_000);
            } catch (final InterruptedException exception) {
                // Expected to happen.
                throw new SQLException(exception);
            }
            return false;
        });
        try (Statement statement = new MonitoredStatement(m_connection, m_statement)) {
            when(m_connection.prepareForCancellation(statement))
                .then(invocation -> new JdbcCanceler((Statement)invocation.getArgument(0), m_monitor, 1_000));
            final Thread executorThread = new StatementExecutorThread(statement);
            doAnswer(invocation -> {
                executorThread.interrupt();
                return null;
            }).when(m_statement).cancel();
            executorThread.start();
            assertTrue(setupReadySignal.await(2, SECONDS));
            // when
            canceled.set(true); // There is no way to directly cancel the monitor.
            // Enough time is given to the monitoring thread to poll.
            // The test should take no longer than 5 seconds under any circumstances.
            executorThread.join(2_000);
        }
        // then
        verify(m_statement, times(1)).cancel();
    }
}
