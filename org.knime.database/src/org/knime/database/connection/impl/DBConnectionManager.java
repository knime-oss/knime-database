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
 *   Sep 26, 2017 (Viktor Buria): created
 */
package org.knime.database.connection.impl;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeoutException;

import org.apache.commons.lang3.StringUtils;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.apache.tomcat.jdbc.pool.PoolProperties;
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
import org.knime.database.connection.impl.monitored.JdbcCanceler;
import org.knime.database.connection.impl.monitored.MonitoredConnection;
import org.knime.database.connection.logger.JDBCLogger;
import org.knime.database.connection.logger.JDBCLoggerConfig;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.util.closeable.AutoSetContextClassLoader;

/**
 * Database connections coordinator to originate and provide database connections.
 *
 * @author Viktor Buria
 */
public class DBConnectionManager extends DBConnectionManagerAttributes implements ConnectionProvider, AutoCloseable {

    private static final int CONNECTION_ACQUISITION_POLLING_PERIOD = 50;

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBConnectionManager.class);

    private static final int MILLISECONDS_IN_SECOND = 1000;

    private static final int DEFAULT_VALIDATION_INTERVAL = 30 * MILLISECONDS_IN_SECOND;

    private static final int DEFAULT_TIME_BETWEEN_EVICTION_RUN = 5 * MILLISECONDS_IN_SECOND;

    private static Connection getConnectionFromFuture(final Future<Connection> connectionFuture,
        final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        try (JdbcCanceler canceler =
            new JdbcCanceler(connectionFuture, monitor, CONNECTION_ACQUISITION_POLLING_PERIOD)) {
            try {
                try {
                    return connectionFuture.get();
                } catch (final InterruptedException interruptedException) {
                    LOGGER.debug("Connection acquisition has been interrupted.");
                    connectionFuture.cancel(true);
                    Thread.currentThread().interrupt();
                    monitor.checkCanceled(); // This throws after the interrupt.
                    throw new IllegalStateException("CanceledExecutionException should have been thrown.");
                }
            } catch (final ExecutionException executionException) {
                final Throwable cause = executionException.getCause();
                if (cause != null) {
                    if (cause instanceof CanceledExecutionException) {
                        throw (CanceledExecutionException)cause;
                    }
                    if (cause instanceof SQLException) {
                        throw (SQLException)cause;
                    }
                    if (cause instanceof TimeoutException) {
                        throw (TimeoutException)cause;
                    }
                    throw new SQLException(cause);
                }
                throw new SQLException(executionException);
            }
        } catch (final TimeoutException timeoutException) {
            LOGGER.debug("Connection acquisition has timed out.", timeoutException);
            throw new CanceledExecutionException(timeoutException.getMessage());
        }
    }

    private final DBConnectionParameters m_connectionParameters;

    private final DBDriverWrapper m_driverWrapper;

    private final DataSource m_dataSource;

    private final JDBCLogger m_jdbcLogger;

    /**
     * Constructs a {@link DBConnectionManager} object.
     *
     * @param connectionParameters the {@linkplain Properties properties} that describe the crucial connection
     *            parameters.
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param driverWrapper the wrapper class that associates driver information with the driver class.
     * @param variableContext the provider of the currently available variables.
     */
    public DBConnectionManager(final DBConnectionParameters connectionParameters,
        final AttributeValueRepository attributeValues, final DBDriverWrapper driverWrapper,
        final VariableContext variableContext) {
        super(attributeValues);
        m_connectionParameters = Objects.requireNonNull(connectionParameters, "connectionParameters");
        m_driverWrapper = driverWrapper;
        try (AutoSetContextClassLoader setContextClassLoader =
            new AutoSetContextClassLoader(driverWrapper.getClassLoader())) {
            final PoolProperties properties = createPoolProperties(variableContext);
            m_dataSource = new DataSource(properties);
        }
        m_jdbcLogger = new JDBCLogger(new JDBCLoggerConfig(attributeValues.get(ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS)));
    }

    private PoolProperties createPoolProperties(final VariableContext variableContext) {
        final AttributeValueRepository attributeValues = getAttributeValues();
        final PoolProperties properties = new PoolProperties();
        final Properties jdbcProperties =
            attributeValues.get(ATTRIBUTE_JDBC_PROPERTIES).getDerivedProperties(variableContext);
        properties.setDbProperties(jdbcProperties);
        properties.setDriverClassName(m_driverWrapper.getDriverDefinition().getDriverClass());
        properties.setUrl(m_connectionParameters.getJdbcUrl());
        properties.setUsername(m_connectionParameters.getUser());
        properties.setPassword(m_connectionParameters.getPassword());

        // Register a connection pool without JMX.
        properties.setJmxEnabled(false);

        // Disable timeout for awaiting an active connection from a connection pool.
        properties.setMaxWait(Integer.MAX_VALUE);

        // Enable asynchronous connection acquisition
        properties.setFairQueue(true);

        // Disable abandoned connections check.
        properties.setRemoveAbandoned(false);
        // Logging of abandoned Connections adds overhead for every Connection borrow
        // because a stack trace has to be generated.
        properties.setLogAbandoned(false);

        // Connection pool eviction
        properties.setTestWhileIdle(attributeValues.get(ATTRIBUTE_EVICTION_ENABLED));
        properties
            .setMinEvictableIdleTimeMillis(attributeValues.get(ATTRIBUTE_EVICTABLE_IDLE_TIME) * MILLISECONDS_IN_SECOND);
        properties.setTimeBetweenEvictionRunsMillis(DEFAULT_TIME_BETWEEN_EVICTION_RUN);

        // Validate connection before getting from a pool.
        properties.setTestOnConnect(true);
        properties.setTestOnBorrow(true);

        // Pool size attributes
        properties.setInitialSize(1);
        // Set the minIdle to 1 to ensure that the single connection that we create is alive as long as possible.
        properties.setMinIdle(1);
        final int poolSize = attributeValues.get(ATTRIBUTE_POOL_SIZE);
        properties.setMaxIdle(poolSize);
        properties.setMaxActive(poolSize);

        // Validation query
        final String validationQuery = attributeValues.get(ATTRIBUTE_VALIDATION_QUERY);
        if (StringUtils.isBlank(validationQuery)) {
            // Explicitly set the validation query to null in order to use the driver provided isValid() method.
            // An implementation detail of the used connection pool.
            properties.setValidationQuery(null);
        } else {
            properties.setValidationQuery(validationQuery);
        }
        properties.setValidationInterval(DEFAULT_VALIDATION_INTERVAL);

        // Interceptors
        properties.setJdbcInterceptors("org.apache.tomcat.jdbc.pool.interceptor.ConnectionState;"
            + "org.apache.tomcat.jdbc.pool.interceptor.StatementFinalizer;"
            + "org.apache.tomcat.jdbc.pool.interceptor.StatementDecoratorInterceptor");
        return properties;
    }

    @Override
    public Connection getConnection(final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        final Connection connection = getConnectionFromPool(monitor);
        try {
            return addMonitoring(connection, monitor);
        } catch (Error | RuntimeException error) {
            try (Connection connectionToClose = connection) {
                throw error;
            }
        }
    }

    @Override
    public void close() throws Exception {
        m_dataSource.close(true);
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

    @SuppressWarnings("resource")
    private Connection getConnectionFromPool(final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        LOGGER.debug("Acquiring connection.");
        final Connection connection;
        if (monitor == null) {
            try (AutoSetContextClassLoader setContextClassLoader =
                new AutoSetContextClassLoader(m_driverWrapper.getClassLoader())) {
                connection = m_dataSource.getConnection();
            }
        } else {
            final Future<Connection> connectionFuture;
            try (AutoSetContextClassLoader setContextClassLoader =
                new AutoSetContextClassLoader(m_driverWrapper.getClassLoader())) {
                connectionFuture = m_dataSource.getConnectionAsync();
            }
            connection = getConnectionFromFuture(connectionFuture, monitor);
        }
        LOGGER.debug("A connection has been acquired.");
        try {
            return enhanceConnection(addLogging(connection));
        } catch (Error | RuntimeException error) {
            try (Connection connectionToClose = connection) {
                throw error;
            }
        }
    }

    private Connection addLogging(final Connection connection) {
        if (!getAttributeValues().get(ATTRIBUTE_JDBC_LOGGER_ENABLED)) {
            // Do not wrap the connection if JDBC logger is not enabled.
            return connection;
        }
        return new LoggedConnection(connection, m_connectionParameters, m_jdbcLogger);
    }

    private Connection enhanceConnection(final Connection connection) {
        return new EnhancedConnection(connection, getAttributeValues());
    }

}
