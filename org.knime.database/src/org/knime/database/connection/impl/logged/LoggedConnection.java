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
 *   May 09, 2018 (Viktor_Buria): created
 */
package org.knime.database.connection.impl.logged;

import java.sql.Array;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.connection.impl.AbstractConnectionWrapper;
import org.knime.database.connection.logger.JDBCLogger;
import org.knime.database.connection.logger.Loggable;
import org.knime.database.connection.logger.MethodCall;

/**
 * {@link Connection} wrapper that add logger for JDBC operations.
 *
 * @author Viktor Buria
 */
public class LoggedConnection extends AbstractConnectionWrapper implements Loggable {

    private static final AtomicLong CONNECTION_COUNTER = new AtomicLong(0);

    private final long m_connectionID;

    private final JDBCLogger m_jdbcLogger;

    private volatile boolean m_closed;

    /**
     * Constructs a {@link LoggedConnection}.
     *
     * @param connection the {@link Connection} object to wrap.
     * @param parameters the database connection parameters.
     * @param jdbcLogger the instance of the {@link JDBCLogger}.
     */
    public LoggedConnection(final Connection connection, final DBConnectionParameters parameters,
        final JDBCLogger jdbcLogger) {
        super(connection);

        m_connectionID = CONNECTION_COUNTER.incrementAndGet();
        m_jdbcLogger = jdbcLogger;

        m_jdbcLogger.logConnectionOpened(this, Objects.requireNonNull(parameters, "parameters"));
    }

    /**
     * Gets the {@link JDBCLogger}.
     *
     * @return the {@link JDBCLogger} instance.
     */
    JDBCLogger getLogger() {
        return m_jdbcLogger;
    }

    @Override
    public void close() throws SQLException {
        if (!m_closed) {
            m_closed = true;
            getLogger().logConnectionClosed(this);
        }
        try {
            super.close();
        } catch (SQLException e) {
            getLogger().logException(new MethodCall(this, "close"), e);
            throw e;
        }
    }

    @Override
    protected Array wrap(final Array array) throws SQLException {
        return array instanceof LoggedArray ? array : new LoggedArray(this, array);
    }

    @Override
    protected DatabaseMetaData wrap(final DatabaseMetaData metadata) throws SQLException {
        return metadata instanceof LoggedDatabaseMetaData ? metadata : new LoggedDatabaseMetaData(this, metadata);
    }

    @Override
    protected CallableStatement wrap(final CallableStatement statement) throws SQLException {
        throw new UnsupportedOperationException("Use the wrap(CallableStatement, String) method instead.");
    }

    @Override
    protected CallableStatement wrap(final CallableStatement statement, final String sql) throws SQLException {
        return statement instanceof LoggedCallableStatement ? statement
            : new LoggedCallableStatement(this, statement, sql);
    }

    @Override
    protected PreparedStatement wrap(final PreparedStatement statement) throws SQLException {
        throw new UnsupportedOperationException("Use the wrap(PreparedStatement, String) method instead.");
    }

    @Override
    protected PreparedStatement wrap(final PreparedStatement statement, final String sql) throws SQLException {
        return statement instanceof CallableStatement ? wrap((CallableStatement)statement, sql)
            : statement instanceof LoggedPreparedStatement ? statement
                : new LoggedPreparedStatement(this, statement, sql);
    }

    @Override
    protected Statement wrap(final Statement statement) throws SQLException {
        return statement instanceof PreparedStatement ? wrap((PreparedStatement)statement, "undefined")
            : statement instanceof LoggedStatement ? statement : new LoggedStatement(this, statement);
    }

    @Override
    public String getClassType() {
        return "Connection";
    }

    @Override
    public Long getConnectionID() {
        return m_connectionID;
    }

    // Abstract

    /**
     * Wraps a {@link ResultSet} object.
     *
     * @param statement the {@link Statement} object that produced the result set. May be {@code null}.
     * @param resultSet the {@link ResultSet} object to wrap.
     * @return the wrapped {@link ResultSet} object.
     * @throws SQLException if a database access error occurs or called on a closed instance.
     */
    ResultSet wrap(final Statement statement, final ResultSet resultSet) throws SQLException {
        return resultSet instanceof LoggedResultSet ? resultSet
            : new LoggedResultSet(this, statement == null ? null : wrap(statement), resultSet);
    }

}
