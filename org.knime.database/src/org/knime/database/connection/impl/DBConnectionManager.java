/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.connection.impl;

import static java.util.Objects.requireNonNull;
import static java.util.concurrent.Executors.newCachedThreadPool;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_IDLE_CONNECTION_TIMEOUT;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_ENABLED;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT_TIMEOUT;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD;
import static org.knime.database.util.Futures.throwCanceledExecutionException;
import static org.knime.database.util.Futures.throwDatabaseExecutionException;

import java.lang.reflect.InvocationTargetException;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.util.ThreadPool;
import org.knime.core.util.ThreadUtils;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.AbstractConnectionProvider;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.connection.impl.enhanced.EnhancedConnection;
import org.knime.database.connection.impl.logged.LoggedConnection;
import org.knime.database.connection.impl.managed.ManagedConnection;
import org.knime.database.connection.impl.managing.transaction.BroadTransactionManagingConnectionWrapper;
import org.knime.database.connection.impl.managing.transaction.TransactionManagingConnectionWrapper;
import org.knime.database.connection.impl.monitored.JdbcCanceler;
import org.knime.database.connection.impl.monitored.MonitoredConnection;
import org.knime.database.connection.logger.JDBCLogger;
import org.knime.database.connection.logger.JDBCLoggerConfig;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.connection.transaction.impl.BroadTransaction;
import org.knime.database.connection.transaction.impl.BroadTransactionManagingConnection;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.util.TimeoutExecutionMonitor;

/**
 * Database connections coordinator to originate and provide database connections.
 *
 * @author Noemi Balassa
 */
public class DBConnectionManager extends AbstractConnectionProvider implements AutoCloseable {

    /**Used to convert from seconds to milliseconds.*/
    private static final int TO_MS = 1000;

    private static class ConnectionThreadFactory implements ThreadFactory {
        private final ThreadGroup m_threadGroup;

        private final String m_threadNamePrefix;

        private final AtomicInteger m_threadNumber = new AtomicInteger();

        ConnectionThreadFactory(final ThreadGroup threadGroup, final String threadNamePrefix) {
            m_threadGroup = requireNonNull(threadGroup, "threadGroup");
            m_threadNamePrefix = requireNonNull(threadNamePrefix, "threadNamePrefix");
        }

        @Override
        public Thread newThread(final Runnable r) {
            final Thread thread =
                new Thread(m_threadGroup, r, m_threadNamePrefix + m_threadNumber.incrementAndGet(), 0);
            thread.setDaemon(true);
            thread.setPriority(Thread.NORM_PRIORITY);
            return thread;
        }
    }

    private static final int CONNECTION_ACQUISITION_POLLING_PERIOD = 125;

    private static final int SIZE_SCHEDULED_THREAD_POOL_CORE = 1;

    private static final ScheduledThreadPoolExecutor IDLE_CONNECTION_CLOSER_EXECUTOR =
            (ScheduledThreadPoolExecutor) Executors.newScheduledThreadPool(SIZE_SCHEDULED_THREAD_POOL_CORE,
            new ConnectionThreadFactory(new ThreadGroup("KNIME Database Idle Connection Closure"),
                "KNIME-Database-Idle-Connection-Closer-"));
    {
        // To avoid wasting resources, remove cancelled tasks
        IDLE_CONNECTION_CLOSER_EXECUTOR.setRemoveOnCancelPolicy(true);
    }

    private static final ExecutorService CONNECTION_CLOSER_EXECUTOR =
        newCachedThreadPool(new ConnectionThreadFactory(new ThreadGroup("KNIME Database Connection Closure"),
            "KNIME-Database-Connection-Closer-"));

    private static final ExecutorService CONNECTION_CREATION_CANCELER_EXECUTOR = newCachedThreadPool(
        new ConnectionThreadFactory(new ThreadGroup("KNIME Database Connection Creation Cancellation"),
            "KNIME-Database-Connection-Creation-Canceler-"));

    private static final ExecutorService CONNECTION_CREATOR_EXECUTOR =
        newCachedThreadPool(new ConnectionThreadFactory(new ThreadGroup("KNIME Database Connection Creation"),
            "KNIME-Database-Connection-Creator-"));

    private static final String DRIVER_CREATION_FAILED = "Could not instantiate the JDBC driver.";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBConnectionManager.class);

    private static TransactionManagingConnection addTransactionManagement(final Connection connection)
        throws SQLException {
        return new TransactionManagingConnectionWrapper(connection);
    }

    private static void cancelConnectionCreation(final Future<? extends Connection> connectionCreatorFuture) {
        requireNonNull(connectionCreatorFuture, "connectionCreatorFuture");
        LOGGER.debug("Canceling the connection creation.");
        CONNECTION_CREATION_CANCELER_EXECUTOR.execute(() -> {
            boolean retry;
            do {
                retry = false;
                boolean error = false;
                try {
                    try (Connection connectionToClose = connectionCreatorFuture.get()) {
                        LOGGER.debug("The connection whose creation has been canceled will be closed.");
                    } catch (final ExecutionException executionException) {
                        final Throwable cause = executionException.getCause();
                        throw cause == null ? executionException : cause;
                    }
                } catch (final CanceledExecutionException canceledException) {
                    error = true;
                    // The connection creator stopped on its own.
                    LOGGER.debug("The connection creation has been canceled.", canceledException);
                } catch (final CancellationException cancellationException) {
                    error = true;
                    LOGGER.error("The connection creation cancellation task has been unexpectedly canceled.",
                        cancellationException);
                } catch (final InterruptedException interruptedException) {
                    retry = true; // Keep trying.
                } catch (final Throwable throwable) {
                    error = true;
                    LOGGER.warn("An error occurred during the cancellation of connection creation.", throwable);
                }
                if (!error && !retry) {
                    LOGGER.debug("The connection whose creation had been canceled has been closed.");
                }
            } while (retry);
        });
    }

    private static void closeAsynchronously(final Connection connection, final String description) throws SQLException {
        try {
            CONNECTION_CLOSER_EXECUTOR.execute(() -> {
                LOGGER.debugWithFormat("Closing the database connection: %s", description);
                try {
                    connection.close();
                    LOGGER.debugWithFormat("The database connection has been closed successfully: %s", description);
                } catch (final Throwable throwable) {
                    LOGGER.warn("An error occurred while closing the database connection [" + description + "]: "
                        + throwable.getMessage(), throwable);
                }
            });
        } catch (final RejectedExecutionException rejectedException) {
            LOGGER.warnWithFormat("The parallel execution of the database connection closure has been rejected."
                + " Attempting on the main thread: %s", description);
            connection.close();
            LOGGER.debugWithFormat("The database connection has been closed successfully: %s", description);
        }
    }

    private final AttributeValueRepository m_attributeValues;

    private Connection m_connection;

    private final Condition m_connectionAvailable;

    private final Lock m_connectionLock;

    {
        final Lock lock = new ReentrantLock(true);
        m_connectionLock = lock;
        m_connectionAvailable = lock.newCondition();
    }

    private final DBConnectionController m_controller;

    private final DBDriverWrapper m_driverWrapper;

    private final JDBCLogger m_jdbcLogger;

    private AbstractRelinquishableConnection m_lastBorrowedConnection;

    private final DBConnectionManager m_parent;

    private final BroadTransaction m_transaction;

    private final VariableContext m_variableContext;

    private final String m_validationQuery;

    private final boolean m_reconnect;

    private final int m_reconnectTimeout;

    private final int m_idleConnectionTimeout;

    private Optional<ScheduledFuture<?>> m_scheduledCloseFuture = Optional.empty();

    /**
     * Constructs a {@link DBConnectionManager} object.
     *
     * @param controller the data container and controller of a subset of connection management operations.
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param driverWrapper the wrapper class that associates driver information with the driver class.
     * @param variableContext the provider of the currently available variables.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the database connection.
     */
    public DBConnectionManager(final DBConnectionController controller, final AttributeValueRepository attributeValues,
        final DBDriverWrapper driverWrapper, final VariableContext variableContext, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        m_controller = requireNonNull(controller, "controller");
        m_attributeValues = requireNonNull(attributeValues, "attributeValues");
        m_driverWrapper = requireNonNull(driverWrapper, "driverWrapper");
        m_variableContext = requireNonNull(variableContext, "variableContext");
        requireNonNull(monitor, "monitor");
        m_jdbcLogger = new JDBCLogger(new JDBCLoggerConfig(m_attributeValues.get(ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS)));
        m_parent = null;
        m_transaction = null;
        m_reconnect = m_attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT);
        //convert the user entered seconds to milliseconds
        m_reconnectTimeout = m_attributeValues.get(ATTRIBUTE_RECONNECT_TIMEOUT) * TO_MS;
        m_validationQuery = m_attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY);
        monitor.checkCanceled();
        initializeConnection(m_variableContext, monitor);
        m_idleConnectionTimeout = m_attributeValues.get(ATTRIBUTE_IDLE_CONNECTION_TIMEOUT) * TO_MS;
        scheduleConnectionClose();
    }

    private DBConnectionManager(final DBConnectionManager parent, final AbstractRelinquishableConnection connection,
        final BroadTransaction transaction) throws SQLException {
        m_parent = requireNonNull(parent, "parent");
        m_connection = requireNonNull(connection, "connection");
        m_transaction = requireNonNull(transaction, "transaction");
        m_controller = parent.m_controller;
        m_attributeValues = parent.m_attributeValues;
        m_variableContext = parent.m_variableContext;
        m_driverWrapper = null;
        m_jdbcLogger = parent.m_jdbcLogger;
        m_reconnect = parent.m_reconnect;
        m_reconnectTimeout = parent.m_reconnectTimeout;
        m_idleConnectionTimeout = parent.m_idleConnectionTimeout;
        m_validationQuery = parent.m_validationQuery;
        scheduleConnectionClose();
    }

    private void scheduleConnectionClose() {
        m_scheduledCloseFuture = m_idleConnectionTimeout == 0 ? Optional.empty()
            : Optional.of(IDLE_CONNECTION_CLOSER_EXECUTOR.schedule(this::closeIdleConnection,
                m_idleConnectionTimeout, TimeUnit.MILLISECONDS));
    }

    /**
     * Creates a <em>child</em> {@link DBConnectionManager} object with a global transaction. The transaction will be
     * rolled back and closed with the created connection manager.
     *
     * @param monitor the {@link ExecutionMonitor} for detecting cancellation.
     * @return a {@link DBConnectionManager} object.
     * @throws CanceledExecutionException if the execution has been cancelled.
     * @throws SQLException if a database error occurs.
     */
    public DBConnectionManager createGlobalTransactionManager(final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final AbstractRelinquishableConnection connection = borrowConnection(monitor, true);
        try {
            return new DBConnectionManager(this, connection,
                connection.unwrap(BroadTransactionManagingConnection.class).beginTransaction());
        } catch (Error | RuntimeException | SQLException error) {
            try (Connection connectionToClose = connection) {
                throw error;
            }
        }
    }

    @Override
    public TransactionManagingConnection getConnection(final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final Connection connection = borrowConnection(monitor, false);
        try {
            return addTransactionManagement(addMonitoring(enhance(addLogging(connection)), monitor));
        } catch (Error | RuntimeException | SQLException error) {
            try (Connection connectionToClose = connection) {
                throw error;
            }
        }
    }

    @Override
    public <T> Optional<T> getController(final Class<? extends T> controllerType) {
        return m_controller.getController(controllerType);
    }

    @Override
    public void close() throws SQLException {
        // This method is called only when the session is closed, i.e. a connector node is being reset or disposed. At
        // that time, and later, no related executions are allowed. For these reasons the borrowed connection is not
        // managed and locking is not needed; the closed native connection and missing reference prevent any erroneous
        // further usage and/or acquisition attempts.
        final Connection connection = m_connection;
        if (connection != null) {
            try {
                if (m_parent == null) {
                    // The connection is owned by this manager.
                    closeAsynchronously(connection, m_controller.getConnectionDescription());
                } else {
                    // The connection has been borrowed with a transaction.
                    // Relinquishing the connection cannot hang.
                    try (Connection connectionToClose = connection) {
                        // The transaction closure might hang,
                        // but it would be unsafe to return the connection before it is closed.
                        m_transaction.close();
                    }
                }
            } finally {
                m_connection = null;
            }
        }
    }

    /**
     * If reconnection is supported e.g. the method returns <code>true</code>, this class checks the database connection
     * each time before it is returned and tries to reconnect to the database if the connection is no longer valid.
     * If reconnection is disabled e.g. the method returns <code>false</code>, this class returns the database
     * connection without checking it.
     *
     * @return <code>true</code> if database connection recreation is enabled
     */
    public boolean supportsReconnect() {
        return m_reconnect;
    }

    /**
     * Relinquishes the connection, letting someone else to borrow it.
     *
     * @param connection the connection to relinquish.
     * @throws IllegalArgumentException if {@code connection} is not the last borrowed connection object.
     */
    void relinquishConnection(final AbstractRelinquishableConnection connection) {
        m_connectionLock.lock();
        try {
            if (m_lastBorrowedConnection != connection) {
                LOGGER.error("Connection relinquishment is attempted by other than the last borrowed connection.");
                throw new IllegalArgumentException("connection must be the last borrowed connection.");
            }
            connection.markRelinquished();
            m_lastBorrowedConnection = null;
            m_connectionAvailable.signal();
            m_scheduledCloseFuture.ifPresent(f -> f.cancel(false));
            scheduleConnectionClose();
        } finally {
            m_connectionLock.unlock();
        }
    }

    private void closeIdleConnection() {
        m_connectionLock.lock();
        try {
            if (m_connection != null && m_lastBorrowedConnection == null) {
                final Connection connectionToClose;
                if (m_parent != null) {
                    //this is within a transaction block so we have to close the parent connection
                    connectionToClose = m_parent.m_connection;
                } else {
                    connectionToClose = m_connection;
                }
                final String description = m_controller.getConnectionDescription();
                LOGGER.debugWithFormat("Try to close the database connection: %s after %d seconds of idle time.",
                    description, m_idleConnectionTimeout / TO_MS);
                closeAsynchronously(connectionToClose, description);
            }
        } catch (SQLException ex) {
            LOGGER.warn("Cannot close idle connection", ex);
        } finally {
            m_connectionLock.unlock();
        }
    }

    private Connection addLogging(final Connection connection) {
        if (!m_attributeValues.get(ATTRIBUTE_JDBC_LOGGER_ENABLED)) {
            // Do not wrap the connection if JDBC logger is not enabled.
            return connection;
        }
        return new LoggedConnection(connection, m_controller.getConnectionDescription(), m_jdbcLogger);
    }

    private Connection addMonitoring(final Connection connection, final ExecutionMonitor monitor) {
        final AttributeValueRepository attributeValues = m_attributeValues;
        if (monitor == null || !attributeValues.get(ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED)) {
            // Monitoring is only used for cancellation now.
            // Do not wrap the connection if cancellation is not enabled or there is no monitor.
            return connection;
        }
        return new MonitoredConnection(connection, monitor,
            attributeValues.get(ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD));
    }

    private AbstractRelinquishableConnection borrowConnection(final ExecutionMonitor monitor, final boolean unmanaged)
        throws CanceledExecutionException, SQLException {
        requireNonNull(monitor, "monitor").checkCanceled();

        final Callable<AbstractRelinquishableConnection> connectionProvider = ThreadUtils.callableWithContext(
            new Callable<AbstractRelinquishableConnection>() {
                @Override
                public AbstractRelinquishableConnection call() throws Exception {
                    LOGGER.debug("Acquiring connection.");
                    m_connectionLock.lock();
                    try (JdbcCanceler canceler = new JdbcCanceler(monitor, CONNECTION_ACQUISITION_POLLING_PERIOD)) {
                        while (m_lastBorrowedConnection != null) {
                            final Optional<BroadTransaction> transaction =
                                m_connection.unwrap(BroadTransactionManagingConnection.class).getTransaction();
                            if (transaction.isPresent()) {
                                if (m_transaction != transaction.get()) {
                                    throw new SQLException(m_transaction == null // Forced line break.
                                        ? "A transaction has been started in parallel."
                                            + " Please use another connection to the database"
                                            + " or execute the node after the corresponding DB Transaction End node."
                                        : "A different transaction is in progress.");
                                }
                            } else if (m_transaction != null) {
                                throw new SQLException("The transaction is no longer in progress.");
                            }
                            try {
                                m_connectionAvailable.await();
                            } catch (final InterruptedException interruptedException) {
                                throwCanceledExecutionException(interruptedException, monitor,
                                    "Connection acquisition");
                            }
                        }
                        //check if the connection is valid before returning it if reconnecting is enabled by the user
                        if (m_reconnect && !isValidConnection(m_connection)) {
                            LOGGER.infoWithFormat("Invalid connection found. Reconnecting to database: %s",
                                m_controller.getConnectionDescription());
                            if (m_transaction != null) {
                                throw new SQLException("Cannot reconnect to database within an open transaction");
                            }
                            try {
                                final ExecutionMonitor reconnectionMonitor =
                                    m_reconnectTimeout > 0
                                        ? new TimeoutExecutionMonitor(m_reconnectTimeout,
                                            "Timeout while trying to to reconnect to database")
                                        : new ExecutionMonitor();
                                initializeConnection(m_variableContext, reconnectionMonitor);
                            } catch (CanceledExecutionException ex) {
                                throw new SQLException("Reconnection to database was aborted after "
                                    + m_reconnectTimeout / TO_MS + " seconds. To change the timeout parameter '"
                                    + ATTRIBUTE_RECONNECT_TIMEOUT.getLabel()
                                    + "' go to the 'Advanced' tab of the database connector node.");
                            } catch (SQLException sqlex) {
                                throw new SQLException("Reconnection to database failed.", sqlex);
                            }
                        }
                        final AbstractRelinquishableConnection borrowedConnection =
                            unmanaged ? new RelinquishableConnection(m_connection, DBConnectionManager.this)
                                : new ManagedConnection(m_connection, DBConnectionManager.this);
                        m_lastBorrowedConnection = borrowedConnection;
                        m_scheduledCloseFuture.ifPresent(f -> f.cancel(false));
                        return borrowedConnection;
                    } finally {
                        m_connectionLock.unlock();
                    }
                }
            });
        try {
            //Check if this code is executed in the KNIME ThreadPool
            final ThreadPool currentPool = ThreadPool.currentPool();
            if (currentPool != null) {
                //run invisible if this code is executed from a KNIME worker thread to not count against
                //the available threads while waiting for the connection in KNIME Executor
                return currentPool.runInvisible(connectionProvider);
            }
            //connection is requested outside of node execution e.g. metadata browser in node dialog
            return connectionProvider.call();
        } catch (CanceledExecutionException | SQLException ex) {
            throw ex;
        } catch (Exception ex) {
            final Throwable cause = ex.getCause();
            if (cause instanceof CanceledExecutionException) {
                throw (CanceledExecutionException)cause;
            }
            if (cause instanceof SQLException) {
                throw (SQLException)cause;
            }
            throw new SQLException(ex);
        }
    }

    private Connection enhance(final Connection connection) {
        return new EnhancedConnection(connection, m_attributeValues);
    }

    private void initializeConnection(final VariableContext variableContext, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final DBDriverWrapper driverWrapper = m_driverWrapper;
        final Driver driver;
        try {
            driver = (Driver)Class
                .forName(driverWrapper.getDriverDefinition().getDriverClass(), true, driverWrapper.getClassLoader())
                .getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException | Error | IllegalAccessException | InstantiationException
                | NoSuchMethodException | RuntimeException exception) {
            LOGGER.error(DRIVER_CREATION_FAILED, exception);
            throw new SQLException(DRIVER_CREATION_FAILED, exception);
        } catch (final InvocationTargetException exception) {
            final Throwable cause = exception.getCause();
            final Throwable throwable = cause == null ? exception : cause;
            LOGGER.error(DRIVER_CREATION_FAILED, throwable);
            throw new SQLException(DRIVER_CREATION_FAILED, throwable);
        }
        monitor.checkCanceled();
        Connection connection = null;
        try (JdbcCanceler canceler = new JdbcCanceler(monitor, CONNECTION_ACQUISITION_POLLING_PERIOD)) {
            // To support derived attributes with type context, the thread local node context must be available
            // to the connection creator thread (AP-12364)!
            final NodeContext nodeContext = NodeContext.getContext();
            final Future<Connection> connectionCreatorFuture = CONNECTION_CREATOR_EXECUTOR.submit(() -> {
                final boolean nodeContextPresent = nodeContext != null;
                try {
                    if (nodeContextPresent) {
                        NodeContext.pushContext(nodeContext);
                    }
                    return createConnection(m_controller, m_attributeValues, driver, variableContext, monitor);
                } finally {
                    if (nodeContextPresent) {
                        NodeContext.removeLastContext();
                    }
                }
            });
            try {
                // In case the connect method hangs, cancellation interrupts the thread.
                connection = connectionCreatorFuture.get();
            } catch (final CancellationException cancellationException) {
                final String message = "The connection creation task has been unexpectedly canceled.";
                LOGGER.error(message, cancellationException);
                throw new SQLException(message, cancellationException);
            } catch (final ExecutionException executionException) {
                throwDatabaseExecutionException(executionException);
            } catch (final InterruptedException interruptedException) {
                cancelConnectionCreation(connectionCreatorFuture);
                throwCanceledExecutionException(interruptedException, monitor, "Connection creation");
            }
        }
        if (connection == null) {
            throw new SQLException(
                "Could not create a connection to the database. The driver did not return a connection.");
        }
        try {
            m_connection = new BroadTransactionManagingConnectionWrapper(connection, m_attributeValues);
        } catch (Error | RuntimeException error) {
            try (Connection connectionToClose = connection) {
                throw error;
            }
        }
    }

    private boolean isValidConnection(final Connection connection) {
        boolean valid = false;
        try {
            if (isBlank(m_validationQuery)) {
                valid = connection.isValid(0);
            } else {
                try (Statement statement = connection.createStatement();
                        ResultSet rs = statement.executeQuery(m_validationQuery)) {
                    rs.next();
                    valid = true;
                }
            }
        } catch (Throwable throwable) {
            LOGGER.debug("Exception validating database connection", throwable);
        }
        return valid;
    }
}
