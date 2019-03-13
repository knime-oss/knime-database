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

import java.lang.reflect.InvocationTargetException;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.connection.impl.enhanced.EnhancedConnection;
import org.knime.database.connection.impl.logged.LoggedConnection;
import org.knime.database.connection.impl.managed.ManagedConnection;
import org.knime.database.connection.impl.monitored.JdbcCanceler;
import org.knime.database.connection.impl.monitored.MonitoredConnection;
import org.knime.database.connection.logger.JDBCLogger;
import org.knime.database.connection.logger.JDBCLoggerConfig;
import org.knime.database.driver.DBDriverWrapper;

/**
 * Database connections coordinator to originate and provide database connections.
 *
 * @author Noemi Balassa
 */
public class DBConnectionManager extends DBConnectionManagerAttributes implements ConnectionProvider, AutoCloseable {

    private static final int CONNECTION_ACQUISITION_POLLING_PERIOD = 125;

    private static final String DRIVER_CREATION_FAILED = "Could not instantiate the JDBC driver.";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBConnectionManager.class);

    private Connection m_connection;

    private final Condition m_connectionAvailable;

    private final Lock m_connectionLock;

    {
        final Lock lock = new ReentrantLock(true);
        m_connectionLock = lock;
        m_connectionAvailable = lock.newCondition();
    }

    private final DBConnectionParameters m_connectionParameters;

    private final DBDriverWrapper m_driverWrapper;

    private final JDBCLogger m_jdbcLogger;

    private ManagedConnection m_lastBorrowedConnection;

    /**
     * Constructs a {@link DBConnectionManager} object.
     *
     * @param connectionParameters the {@linkplain Properties properties} that describe the crucial connection
     *            parameters.
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param driverWrapper the wrapper class that associates driver information with the driver class.
     * @param variableContext the provider of the currently available variables.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the database connection.
     */
    public DBConnectionManager(final DBConnectionParameters connectionParameters,
        final AttributeValueRepository attributeValues, final DBDriverWrapper driverWrapper,
        final VariableContext variableContext, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        super(attributeValues);
        m_connectionParameters = requireNonNull(connectionParameters, "connectionParameters");
        m_driverWrapper = requireNonNull(driverWrapper, "driverWrapper");
        requireNonNull(monitor, "monitor");
        m_jdbcLogger = new JDBCLogger(new JDBCLoggerConfig(attributeValues.get(ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS)));
        monitor.checkCanceled();
        initializeConnection(variableContext, monitor);
    }

    @Override
    public Connection getConnection(final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        final Connection connection = acquireConnection(requireNonNull(monitor, "monitor"));
        try {
            return addMonitoring(enhance(addLogging(connection)), monitor);
        } catch (Error | RuntimeException error) {
            try (Connection connectionToClose = connection) {
                throw error;
            }
        }
    }

    /**
     * Relinquishes the managed connection, letting someone else to borrow it.
     *
     * @param connection the managed connection to relinquish.
     * @throws IllegalArgumentException if {@code connection} is not the last borrowed managed connection object.
     */
    public void relinquishConnection(final ManagedConnection connection) {
        m_connectionLock.lock();
        try {
            if (m_lastBorrowedConnection != connection) {
                LOGGER.error(
                    "Connection relinquishment is attempted by other than the last borrowed managed connection.");
                throw new IllegalArgumentException("connection must be the last borrowed connection.");
            }
            ((AbstractRelinquishableConnection)connection).markRelinquished();
            m_lastBorrowedConnection = null;
            m_connectionAvailable.signal();
        } finally {
            m_connectionLock.unlock();
        }
    }

    @Override
    public void close() throws Exception {
        // This method is called only when the session is closed, i.e. a connector node is being reset or disposed. At
        // that time, and later, no related executions are allowed. For these reasons the borrowed connection is not
        // managed and locking is not needed; the closed native connection and missing reference prevent any erroneous
        // further usage and/or acquisition attempts.
        if (m_connection != null) {
            try {
                m_connection.close();
            } finally {
                m_connection = null;
            }
        }
    }

    private Connection acquireConnection(final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        LOGGER.debug("Acquiring connection.");
        m_connectionLock.lock();
        try (JdbcCanceler canceler = new JdbcCanceler(monitor, CONNECTION_ACQUISITION_POLLING_PERIOD)) {
            while (m_lastBorrowedConnection != null) {
                try {
                    m_connectionAvailable.await();
                } catch (final InterruptedException interruptedException) {
                    LOGGER.debug("Connection acquisition has been interrupted.");
                    Thread.currentThread().interrupt();
                    monitor.checkCanceled(); // This throws after the interrupt.
                    throw new IllegalStateException("CanceledExecutionException should have been thrown.");
                }
            }
            final ManagedConnection borrowedConnection = new ManagedConnection(m_connection, this);
            m_lastBorrowedConnection = borrowedConnection;
            return borrowedConnection;
        } finally {
            m_connectionLock.unlock();
        }
    }

    private Connection addLogging(final Connection connection) {
        if (!getAttributeValues().get(ATTRIBUTE_JDBC_LOGGER_ENABLED)) {
            // Do not wrap the connection if JDBC logger is not enabled.
            return connection;
        }
        return new LoggedConnection(connection, m_connectionParameters, m_jdbcLogger);
    }

    private Connection addMonitoring(final Connection connection, final ExecutionMonitor monitor) {
        final AttributeValueRepository attributeValues = getAttributeValues();
        if (monitor == null || !attributeValues.get(ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED)) {
            // Monitoring is only used for cancellation now.
            // Do not wrap the connection if cancellation is not enabled or there is no monitor.
            return connection;
        }
        return new MonitoredConnection(connection, monitor,
            attributeValues.get(ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD));
    }

    private Connection enhance(final Connection connection) {
        return new EnhancedConnection(connection, getAttributeValues());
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
        final AttributeValueRepository attributeValues = getAttributeValues();
        final Properties jdbcProperties =
            attributeValues.get(ATTRIBUTE_JDBC_PROPERTIES).getDerivedProperties(variableContext);
        final DBConnectionParameters connectionParameters = m_connectionParameters;
        final String user = connectionParameters.getUser();
        final String password = connectionParameters.getPassword();
        if (user != null) {
            jdbcProperties.setProperty("user", user);
        }
        if (password != null) {
            jdbcProperties.setProperty("password", password);
        }
        monitor.checkCanceled();
        try (JdbcCanceler canceler = new JdbcCanceler(monitor, CONNECTION_ACQUISITION_POLLING_PERIOD)) {
            // In case connect hangs, cancellation tries to interrupt the thread.
            // Other options are database specific, e.g. socket timeouts.
            m_connection = driver.connect(connectionParameters.getJdbcUrl(), jdbcProperties);
        }
        monitor.checkCanceled();
    }

}
