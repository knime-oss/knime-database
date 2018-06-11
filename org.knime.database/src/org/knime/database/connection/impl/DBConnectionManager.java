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
 *   Sep 26, 2017 (Viktor_Buria): created
 */
package org.knime.database.connection.impl;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;

import org.apache.commons.lang3.StringUtils;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.apache.tomcat.jdbc.pool.PoolProperties;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.attribute.AttributeGroup;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.connection.impl.logged.LoggedConnection;
import org.knime.database.connection.impl.monitored.MonitoredConnection;
import org.knime.database.connection.logger.JDBCLogger;
import org.knime.database.connection.logger.JDBCLoggerConfig;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.util.closeable.AutoSetContextClassLoader;

/**
 * Database connections coordinator to originate and provide databse connections.
 *
 * @author Viktor Buria
 */
public class DBConnectionManager implements ConnectionProvider, AutoCloseable {
    /**
     * Attribute that defines the fetch size to be applied to data retrieval operations.
     */
    public static final Attribute<Integer> ATTRIBUTE_FETCH_SIZE;

    /**
     * Attribute that contains the JDBC properties.
     */
    public static final Attribute<Properties> ATTRIBUTE_JDBC_PROPERTIES;

    /**
     * Attribute that contains the connection pool size.
     */
    public static final Attribute<Integer> ATTRIBUTE_POOL_SIZE;

    /**
     * Attribute that enables or disables logger for JDBC operations.
     */
    public static final Attribute<Boolean> ATTRIBUTE_JDBC_LOGGER_ENABLED;

    /**
     * Attribute that enables or disables ERROR logging for JDBC operations.
     */
    public static final Attribute<Boolean> ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS;

    /**
     * Attribute that indicates to attempt canceling JDBC statements upon node execution cancellation.
     */
    public static final Attribute<Boolean> ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED;

    /**
     * Attribute that defines how frequently to check whether JDBC statement cancellation is to be attempted.
     * <p>
     * The time unit is milliseconds.
     * </p>
     */
    public static final Attribute<Integer> ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD;

    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} {@link DBConnectionManager}.
     */
    private static final AttributeCollection ATTRIBUTES;

    private static final int DEFAULT_POOL_SIZE = 10;

    private static final int DEFAULT_FETCH_SIZE = 10_000;

    private static final int DEFAULT_STATEMENT_CANCELLATION_POLLING_PERIOD = 1_000;

    private static final int MAXIMUM_STATEMENT_CANCELLATION_POLLING_PERIOD = 5_000;

    private static final int MINIMUM_STATEMENT_CANCELLATION_POLLING_PERIOD = 100;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder();
        ATTRIBUTE_FETCH_SIZE =
            builder.add(Accessibility.EDITABLE, "knime.db.connection.jdbc.fetch_size", DEFAULT_FETCH_SIZE, "Fetch size",
                "Hint for the JDBC driver about the number of rows that should be fetched from the"
                    + " database when more rows are needed.<p><strong>Valid range:</strong> [0,)</p>",
                fetchSize -> fetchSize >= 0);
        ATTRIBUTE_JDBC_PROPERTIES = builder.add(Accessibility.EDITABLE, "knime.db.connection.jdbc.properties",
            new Properties(), "JDBC Parameters", null);
        ATTRIBUTE_POOL_SIZE = builder.add(Accessibility.EDITABLE, "knime.db.connection.pool_size", DEFAULT_POOL_SIZE,
            "Connection pool size", "The size of the connection pool.<p><strong>Valid range:</strong> [1,)</p>",
            poolSize -> poolSize > 0);
        // JDBC logger
        ATTRIBUTE_JDBC_LOGGER_ENABLED =
            builder.setGroup(new AttributeGroup("knime.db.connection.logger", "JDBC logger")).add(
                Accessibility.EDITABLE, "knime.db.connection.logger.enabled", false, "Enable",
                "Enables or disables logger for JDBC operrations.");
        ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS = builder.add(Accessibility.HIDDEN, "knime.db.connection.logger.log.errors",
            false, "Log errors", "Enables or disables ERROR logging for JDBC operrations.");
        // Statement cancellation
        ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED = builder
            .setGroup(new AttributeGroup("knime.db.connection.statement.cancellation", "JDBC statment cancellation"))
            .add(Accessibility.EDITABLE, "knime.db.connection.statement.cancellation.enabled", true, "Enable",
                "Enables or disables JDBC statement cancellation attempts when node execution is canceled.");
        ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD = builder.add(Accessibility.EDITABLE,
            "knime.db.connection.statement.cancellation.polling_period", DEFAULT_STATEMENT_CANCELLATION_POLLING_PERIOD,
            "Node cancellation polling interval",
            "The amount of milliseconds to wait between two checking of whether the node execution has been canceled."
                + "<p><strong>Valid range:</strong> [100, 5000]</p>",
            value -> value >= MINIMUM_STATEMENT_CANCELLATION_POLLING_PERIOD
                && value <= MAXIMUM_STATEMENT_CANCELLATION_POLLING_PERIOD);
        ATTRIBUTE_VALIDATION_QUERY = builder.setGroup(null).add(Accessibility.EDITABLE,
            "knime.db.connection.validation_query", "", "Connection validation query",
            "The query to be executed for validating that a connection is ready for use."
                + "<br>If no query is specified KNIME calls the Connection.isValid() method to validate the connection."
                + "<br>Only errors are checked, no result is required.");
        ATTRIBUTES = builder.build();
    }

    private static final int DEFAULT_VALIDATION_INTERVAL = 30_000;

    private static final int DEFAULT_MAX_WAIT = 10_000;

    private static final int DEFAULT_MIN_EVICTABLE_IDLE_TIME = 30_000;

    private static final int DEFAULT_TIME_BETWEEN_EVICTION_RUNS = 30_000;

    private static final int DEFAULT_REMOVE_ABANDONED_TIMEOUT_IN_SEC = 60;

    /**
     * Gets the {@linkplain Attribute attributes} of {@link DBConnectionManager}.
     *
     * @return an {@link AttributeCollection} with the {@linkplain Attribute attributes} of {@link DBConnectionManager}.
     */
    public static AttributeCollection getAttributes() {
        return ATTRIBUTES;
    }

    private final DBConnectionParameters m_connectionParameters;

    private final AttributeValueRepository m_attributeValues;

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
     */
    public DBConnectionManager(final DBConnectionParameters connectionParameters,
        final AttributeValueRepository attributeValues, final DBDriverWrapper driverWrapper) {
        m_connectionParameters = Objects.requireNonNull(connectionParameters, "connectionParameters");
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
        m_driverWrapper = driverWrapper;
        try (AutoSetContextClassLoader setContextClassLoader =
            new AutoSetContextClassLoader(driverWrapper.getClassLoader())) {
            final PoolProperties properties = createPoolProperties();
            m_dataSource = new DataSource(properties);
        }
        m_jdbcLogger = new JDBCLogger(new JDBCLoggerConfig(m_attributeValues.get(ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS)));
    }

    private PoolProperties createPoolProperties() {
        final PoolProperties properties = new PoolProperties();
        properties.setDbProperties(m_attributeValues.get(ATTRIBUTE_JDBC_PROPERTIES));
        properties.setDriverClassName(m_driverWrapper.getDriverDefinition().getDriverClass());
        properties.setUrl(m_connectionParameters.getJdbcUrl());
        properties.setUsername(m_connectionParameters.getUserName());
        properties.setPassword(m_connectionParameters.getPassword());
        properties.setJmxEnabled(false);
        properties.setTestWhileIdle(false);
        properties.setTestOnConnect(true);
        properties.setTestOnBorrow(true);
        final String validationQuery = m_attributeValues.get(ATTRIBUTE_VALIDATION_QUERY);
        if (StringUtils.isBlank(validationQuery)) {
            // Explicitly set the validation query to null in order to use the driver provided isValid() method.
            // An implementation detail of the used connection pool.
            properties.setValidationQuery(null);
        } else {
            properties.setValidationQuery(validationQuery);
        }
        properties.setValidationInterval(DEFAULT_VALIDATION_INTERVAL);
        properties.setTimeBetweenEvictionRunsMillis(DEFAULT_TIME_BETWEEN_EVICTION_RUNS);
        properties.setMaxActive(m_attributeValues.get(ATTRIBUTE_POOL_SIZE));
        properties.setMaxIdle(m_attributeValues.get(ATTRIBUTE_POOL_SIZE));
        properties.setInitialSize(1);
        properties.setMaxWait(DEFAULT_MAX_WAIT);
        properties.setRemoveAbandonedTimeout(DEFAULT_REMOVE_ABANDONED_TIMEOUT_IN_SEC);
        properties.setMinEvictableIdleTimeMillis(DEFAULT_MIN_EVICTABLE_IDLE_TIME);
        properties.setMinIdle(1);
        properties.setLogAbandoned(true);
        properties.setRemoveAbandoned(true);
        properties.setJdbcInterceptors("org.apache.tomcat.jdbc.pool.interceptor.ConnectionState;"
            + "org.apache.tomcat.jdbc.pool.interceptor.StatementFinalizer;"
            + "org.apache.tomcat.jdbc.pool.interceptor.StatementDecoratorInterceptor;"
            + "org.apache.tomcat.jdbc.pool.interceptor.ResetAbandonedTimer");
        return properties;
    }

    @Override
    public Connection getConnection(final ExecutionMonitor monitor) throws SQLException {
        final Connection connection = getConnection();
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
        if (monitor == null || !m_attributeValues.get(ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED)) {
            // Monitoring is only used for cancellation now.
            // Do not wrap the connection if cancellation is not enabled or there is no monitor.
            return connection;
        }
        return new MonitoredConnection(connection, monitor,
            m_attributeValues.get(ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD));
    }

    private Connection getConnection() throws SQLException {
        final Connection connection;
        try (AutoSetContextClassLoader setContextClassLoader =
            new AutoSetContextClassLoader(m_driverWrapper.getClassLoader())) {
            connection = m_dataSource.getConnection();
        }
        try {
            return addLogging(connection);
        } catch (Error | RuntimeException error) {
            try (Connection connectionToClose = connection) {
                throw error;
            }
        }
    }

    private Connection addLogging(final Connection connection) {
        if (!m_attributeValues.get(ATTRIBUTE_JDBC_LOGGER_ENABLED)) {
            // Do not wrap the connection if JDBC logger is not enabled.
            return connection;
        }
        return new LoggedConnection(connection, m_connectionParameters, m_jdbcLogger);
    }

}
