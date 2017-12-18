/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
package org.knime.database.session.connection;

import java.sql.Connection;
import java.sql.SQLException;

import org.apache.tomcat.jdbc.pool.DataSource;
import org.apache.tomcat.jdbc.pool.PoolProperties;
import org.knime.database.api.session.KNIMEDBProperties;
import org.knime.database.api.session.connection.DBConnectionManager;
import org.knime.database.api.session.connection.DBConnectionProperties;
import org.knime.database.api.session.connection.JdbcProperties;
import org.knime.database.api.session.driver.DBDriverWrapper;
import org.knime.database.util.closeable.AutoSetContextClassLoader;
import org.knime.database.util.logger.DBLoggerHelper;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class DefaultDBConnectionManager implements DBConnectionManager {

    private final DBConnectionProperties m_connectionProps;

    private final KNIMEDBProperties m_knimeProps;

    private final JdbcProperties m_jdbcProps;

    private final DBDriverWrapper m_driverWrapper;

    private final DataSource m_dataSource;

    public DefaultDBConnectionManager(final DBConnectionProperties connectionProps, final KNIMEDBProperties knimeProps,
        final JdbcProperties jdbcProps, final DBDriverWrapper driverWrapper) {
        m_connectionProps = connectionProps;
        m_knimeProps = knimeProps;
        m_jdbcProps = jdbcProps;
        m_driverWrapper = driverWrapper;
        try (final AutoSetContextClassLoader setContextClassLoader =
            new AutoSetContextClassLoader(driverWrapper.getClassLoader())) {
            final PoolProperties properties = createPoolProperties();
            m_dataSource = new DataSource(properties);
        }
    }

    private PoolProperties createPoolProperties() {
        final PoolProperties properties = new PoolProperties();
        properties.setDbProperties(m_jdbcProps.getProperties());
        properties.setDriverClassName(m_driverWrapper.getDriverDefinition().getDriverClass());
        properties.setUrl(m_connectionProps.getJdbcUrl());
        properties.setUsername(m_connectionProps.getUserName());
        properties.setPassword(m_connectionProps.getPassword());
        properties.setJmxEnabled(false);
        properties.setTestWhileIdle(false);
        properties.setTestOnBorrow(true);
        properties.setValidationQuery(m_knimeProps.getValidateConnectionQuery().getQuery());
        //orElseGet( "SELECT 1")
        properties.setTestOnReturn(false);
        properties.setValidationInterval(30000);
        properties.setTimeBetweenEvictionRunsMillis(30000);
        properties.setMaxActive(m_knimeProps.getConnectionPoolSize());
        properties.setMaxIdle(m_knimeProps.getConnectionPoolSize());
        properties.setInitialSize(1);
        properties.setMaxWait(10000);
        properties.setRemoveAbandonedTimeout(60);
        properties.setMinEvictableIdleTimeMillis(30000);
        properties.setMinIdle(1);
        properties.setLogAbandoned(true);
        properties.setRemoveAbandoned(true);
        properties.setJdbcInterceptors("org.apache.tomcat.jdbc.pool.interceptor.ConnectionState;"
            + "org.apache.tomcat.jdbc.pool.interceptor.StatementFinalizer;"
            + "org.apache.tomcat.jdbc.pool.interceptor.StatementDecoratorInterceptor;"
            + "org.apache.tomcat.jdbc.pool.interceptor.ResetAbandonedTimer");

        return properties;
    }

    /**
     * {@inheritDoc}
     *
     * @throws SQLException
     */
    @Override
    public Connection getConnection() throws SQLException {
        try (final AutoSetContextClassLoader setContextClassLoader =
            new AutoSetContextClassLoader(m_driverWrapper.getClassLoader())) {
            return DBLoggerHelper.wrapToConnectionSpy(m_dataSource.getConnection());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() throws Exception {
        m_dataSource.close(true);
    }

}
