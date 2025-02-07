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
