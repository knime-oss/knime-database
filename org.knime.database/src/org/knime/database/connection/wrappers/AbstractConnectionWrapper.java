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

package org.knime.database.connection.wrappers;

import java.sql.Array;
import java.sql.Blob;
import java.sql.CallableStatement;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.NClob;
import java.sql.PreparedStatement;
import java.sql.SQLClientInfoException;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Savepoint;
import java.sql.Statement;
import java.sql.Struct;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.Executor;

/**
 * {@link Connection} wrapper that delegates every call to the wrapped instance.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractConnectionWrapper implements Connection {

    private final Connection m_connection;

    /**
     * Constructs an {@link AbstractConnectionWrapper}.
     *
     * @param connection the {@link Connection} object to wrap.
     */
    protected AbstractConnectionWrapper(final Connection connection) {
        m_connection = Objects.requireNonNull(connection, "connection");
    }

    @Override
    public <T> T unwrap(final Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        return m_connection.unwrap(iface);
    }

    @Override
    public boolean isWrapperFor(final Class<?> iface) throws SQLException {
        return iface.isInstance(this) || m_connection.isWrapperFor(iface);
    }

    @Override
    public Statement createStatement() throws SQLException {
        ensureOpenConnectionWrapper();
        final Statement statement = m_connection.createStatement();
        try {
            return wrap(statement);
        } catch (Error | RuntimeException | SQLException error) {
            try (Statement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public PreparedStatement prepareStatement(final String sql) throws SQLException {
        ensureOpenConnectionWrapper();
        final PreparedStatement statement = m_connection.prepareStatement(sql);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (PreparedStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public CallableStatement prepareCall(final String sql) throws SQLException {
        ensureOpenConnectionWrapper();
        final CallableStatement statement = m_connection.prepareCall(sql);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (CallableStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public String nativeSQL(final String sql) throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.nativeSQL(sql);
    }

    @Override
    public void setAutoCommit(final boolean autoCommit) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.setAutoCommit(autoCommit);
    }

    @Override
    public boolean getAutoCommit() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getAutoCommit();
    }

    @Override
    public void commit() throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.commit();
    }

    @Override
    public void rollback() throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.rollback();
    }

    @Override
    public void close() throws SQLException {
        m_connection.close();
    }

    @Override
    public boolean isClosed() throws SQLException {
        return m_connection.isClosed();
    }

    @Override
    public DatabaseMetaData getMetaData() throws SQLException {
        ensureOpenConnectionWrapper();
        return wrap(m_connection.getMetaData());
    }

    @Override
    public void setReadOnly(final boolean readOnly) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.setReadOnly(readOnly);
    }

    @Override
    public boolean isReadOnly() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.isReadOnly();
    }

    @Override
    public void setCatalog(final String catalog) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.setCatalog(catalog);
    }

    @Override
    public String getCatalog() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getCatalog();
    }

    @Override
    public void setTransactionIsolation(final int level) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.setTransactionIsolation(level);
    }

    @Override
    public int getTransactionIsolation() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getTransactionIsolation();
    }

    @Override
    public SQLWarning getWarnings() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getWarnings();
    }

    @Override
    public void clearWarnings() throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.clearWarnings();
    }

    @Override
    public Statement createStatement(final int resultSetType, final int resultSetConcurrency) throws SQLException {
        ensureOpenConnectionWrapper();
        final Statement statement = m_connection.createStatement(resultSetType, resultSetConcurrency);
        try {
            return wrap(statement);
        } catch (Error | RuntimeException | SQLException error) {
            try (Statement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public PreparedStatement prepareStatement(final String sql, final int resultSetType, final int resultSetConcurrency)
        throws SQLException {
        ensureOpenConnectionWrapper();
        final PreparedStatement statement = m_connection.prepareStatement(sql, resultSetType, resultSetConcurrency);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (PreparedStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public CallableStatement prepareCall(final String sql, final int resultSetType, final int resultSetConcurrency)
        throws SQLException {
        ensureOpenConnectionWrapper();
        final CallableStatement statement = m_connection.prepareCall(sql, resultSetType, resultSetConcurrency);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (CallableStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public Map<String, Class<?>> getTypeMap() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getTypeMap();
    }

    @Override
    public void setTypeMap(final Map<String, Class<?>> map) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.setTypeMap(map);
    }

    @Override
    public void setHoldability(final int holdability) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.setHoldability(holdability);
    }

    @Override
    public int getHoldability() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getHoldability();
    }

    @Override
    public Savepoint setSavepoint() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.setSavepoint();
    }

    @Override
    public Savepoint setSavepoint(final String name) throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.setSavepoint(name);
    }

    @Override
    public void rollback(final Savepoint savepoint) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.rollback(savepoint);
    }

    @Override
    public void releaseSavepoint(final Savepoint savepoint) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.releaseSavepoint(savepoint);
    }

    @Override
    public Statement createStatement(final int resultSetType, final int resultSetConcurrency,
        final int resultSetHoldability) throws SQLException {
        ensureOpenConnectionWrapper();
        final Statement statement =
            m_connection.createStatement(resultSetType, resultSetConcurrency, resultSetHoldability);
        try {
            return wrap(statement);
        } catch (Error | RuntimeException | SQLException error) {
            try (Statement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public PreparedStatement prepareStatement(final String sql, final int resultSetType, final int resultSetConcurrency,
        final int resultSetHoldability) throws SQLException {
        ensureOpenConnectionWrapper();
        final PreparedStatement statement =
            m_connection.prepareStatement(sql, resultSetType, resultSetConcurrency, resultSetHoldability);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (PreparedStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public CallableStatement prepareCall(final String sql, final int resultSetType, final int resultSetConcurrency,
        final int resultSetHoldability) throws SQLException {
        ensureOpenConnectionWrapper();
        final CallableStatement statement =
            m_connection.prepareCall(sql, resultSetType, resultSetConcurrency, resultSetHoldability);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (CallableStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public PreparedStatement prepareStatement(final String sql, final int autoGeneratedKeys) throws SQLException {
        ensureOpenConnectionWrapper();
        final PreparedStatement statement = m_connection.prepareStatement(sql, autoGeneratedKeys);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (PreparedStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public PreparedStatement prepareStatement(final String sql, final int[] columnIndexes) throws SQLException {
        ensureOpenConnectionWrapper();
        final PreparedStatement statement = m_connection.prepareStatement(sql, columnIndexes);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (PreparedStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public PreparedStatement prepareStatement(final String sql, final String[] columnNames) throws SQLException {
        ensureOpenConnectionWrapper();
        final PreparedStatement statement = m_connection.prepareStatement(sql, columnNames);
        try {
            return wrap(statement, sql);
        } catch (Error | RuntimeException | SQLException error) {
            try (PreparedStatement statementToClose = statement) {
                throw error;
            }
        }
    }

    @Override
    public Clob createClob() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.createClob();
    }

    @Override
    public Blob createBlob() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.createBlob();
    }

    @Override
    public NClob createNClob() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.createNClob();
    }

    @Override
    public SQLXML createSQLXML() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.createSQLXML();
    }

    @Override
    public boolean isValid(final int timeout) throws SQLException {
        return m_connection.isValid(timeout);
    }

    @Override
    public void setClientInfo(final String name, final String value) throws SQLClientInfoException {
        try {
            ensureOpenConnectionWrapper();
        } catch (final SQLException sqlException) {
            throw new SQLClientInfoException(sqlException.getMessage(), null, sqlException);
        }
        m_connection.setClientInfo(name, value);
    }

    @Override
    public void setClientInfo(final Properties properties) throws SQLClientInfoException {
        try {
            ensureOpenConnectionWrapper();
        } catch (final SQLException sqlException) {
            throw new SQLClientInfoException(sqlException.getMessage(), null, sqlException);
        }
        m_connection.setClientInfo(properties);
    }

    @Override
    public String getClientInfo(final String name) throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getClientInfo(name);
    }

    @Override
    public Properties getClientInfo() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getClientInfo();
    }

    @Override
    public Array createArrayOf(final String typeName, final Object[] elements) throws SQLException {
        ensureOpenConnectionWrapper();
        return wrap(m_connection.createArrayOf(typeName, elements));
    }

    @Override
    public Struct createStruct(final String typeName, final Object[] attributes) throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.createStruct(typeName, attributes);
    }

    @Override
    public void setSchema(final String schema) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.setSchema(schema);
    }

    @Override
    public String getSchema() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getSchema();
    }

    @Override
    public void abort(final Executor executor) throws SQLException {
        m_connection.abort(executor);
    }

    @Override
    public void setNetworkTimeout(final Executor executor, final int milliseconds) throws SQLException {
        ensureOpenConnectionWrapper();
        m_connection.setNetworkTimeout(executor, milliseconds);
    }

    @Override
    public int getNetworkTimeout() throws SQLException {
        ensureOpenConnectionWrapper();
        return m_connection.getNetworkTimeout();
    }

    /**
     * Throws an exception if this connection wrapper has been closed. Subclasses that do not track their own open or
     * closed state are considered to always be open.
     * <p>
     * The default implementation of this method does nothing.
     * </p>
     *
     * @throws SQLException this method is called on a closed connection wrapper.
     */
    protected void ensureOpenConnectionWrapper() throws SQLException {
    }

    /**
     * Wraps an {@link Array} object.
     *
     * @param array the {@link Array} object to wrap.
     * @return the wrapped {@link Array} object.
     * @throws SQLException if a database access error occurs or this method is called on a closed connection.
     */
    protected abstract Array wrap(Array array) throws SQLException;

    /**
     * Wraps a {@link CallableStatement} object.
     *
     * @param statement the {@link CallableStatement} object to wrap.
     * @return the wrapped {@link CallableStatement} object.
     * @throws SQLException if a database access error occurs or this method is called on a closed connection.
     */
    protected abstract CallableStatement wrap(CallableStatement statement) throws SQLException;

    /**
     * Wraps a {@link DatabaseMetaData} object.
     *
     * @param metadata the {@link DatabaseMetaData} object to wrap.
     * @return the wrapped {@link DatabaseMetaData} object.
     * @throws SQLException if a database access error occurs or this method is called on a closed connection.
     */
    protected abstract DatabaseMetaData wrap(DatabaseMetaData metadata) throws SQLException;

    /**
     * Wraps a {@link CallableStatement} object.
     *
     * @param statement the {@link CallableStatement} object to wrap.
     * @param sql the prepared SQL statement.
     * @return the wrapped {@link CallableStatement} object.
     * @throws SQLException if a database access error occurs or this method is called on a closed connection.
     */
    protected CallableStatement wrap(final CallableStatement statement, final String sql) throws SQLException {
        return wrap(statement);
    }

    /**
     * Wraps a {@link PreparedStatement} object.
     *
     * @param statement the {@link PreparedStatement} object to wrap.
     * @return the wrapped {@link PreparedStatement} object.
     * @throws SQLException if a database access error occurs or this method is called on a closed connection.
     */
    protected abstract PreparedStatement wrap(PreparedStatement statement) throws SQLException;

    /**
     * Wraps a {@link PreparedStatement} object.
     *
     * @param statement the {@link PreparedStatement} object to wrap.
     * @param sql the prepared SQL statement.
     * @return the wrapped {@link PreparedStatement} object.
     * @throws SQLException if a database access error occurs or this method is called on a closed connection.
     */
    protected PreparedStatement wrap(final PreparedStatement statement, final String sql) throws SQLException {
        return wrap(statement);
    }

    /**
     * Wraps a {@link Statement} object.
     *
     * @param statement the {@link Statement} object to wrap.
     * @return the wrapped {@link Statement} object.
     * @throws SQLException if a database access error occurs or this method is called on a closed connection.
     */
    protected abstract Statement wrap(Statement statement) throws SQLException;

}
