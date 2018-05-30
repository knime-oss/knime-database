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
 *   May 08, 2018 (Noemi_Balassa): created
 */
package org.knime.database.connection.impl;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.Statement;
import java.util.Objects;

/**
 * {@link Statement} wrapper that delegates every call to the wrapped instance.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractStatementWrapper implements Statement {

    private final Connection m_connection;

    private final Statement m_statement;

    /**
     * Constructs an {@link AbstractStatementWrapper}.
     *
     * @param connection the {@link Connection} object that produces the statement.
     * @param statement the {@link Statement} object to wrap.
     */
    protected AbstractStatementWrapper(final Connection connection, final Statement statement) {
        m_connection = Objects.requireNonNull(connection, "connection");
        m_statement = Objects.requireNonNull(statement, "statement");
    }

    @Override
    public <T> T unwrap(final Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        return m_statement.unwrap(iface);
    }

    @Override
    public boolean isWrapperFor(final Class<?> iface) throws SQLException {
        return iface.isInstance(this) || m_statement.isWrapperFor(iface);
    }

    @Override
    public ResultSet executeQuery(final String sql) throws SQLException {
        final ResultSet resultSet = m_statement.executeQuery(sql);
        try {
            return wrap(resultSet);
        } catch (Error | RuntimeException | SQLException error) {
            try (ResultSet resultSetToClose = resultSet) {
                throw error;
            }
        }
    }

    @Override
    public int executeUpdate(final String sql) throws SQLException {
        return m_statement.executeUpdate(sql);
    }

    @Override
    public void close() throws SQLException {
        m_statement.close();
    }

    @Override
    public int getMaxFieldSize() throws SQLException {
        return m_statement.getMaxFieldSize();
    }

    @Override
    public void setMaxFieldSize(final int max) throws SQLException {
        m_statement.setMaxFieldSize(max);
    }

    @Override
    public int getMaxRows() throws SQLException {
        return m_statement.getMaxRows();
    }

    @Override
    public void setMaxRows(final int max) throws SQLException {
        m_statement.setMaxRows(max);
    }

    @Override
    public void setEscapeProcessing(final boolean enable) throws SQLException {
        m_statement.setEscapeProcessing(enable);
    }

    @Override
    public int getQueryTimeout() throws SQLException {
        return m_statement.getQueryTimeout();
    }

    @Override
    public void setQueryTimeout(final int seconds) throws SQLException {
        m_statement.setQueryTimeout(seconds);
    }

    @Override
    public void cancel() throws SQLException {
        m_statement.cancel();
    }

    @Override
    public SQLWarning getWarnings() throws SQLException {
        return m_statement.getWarnings();
    }

    @Override
    public void clearWarnings() throws SQLException {
        m_statement.clearWarnings();
    }

    @Override
    public void setCursorName(final String name) throws SQLException {
        m_statement.setCursorName(name);
    }

    @Override
    public boolean execute(final String sql) throws SQLException {
        return m_statement.execute(sql);
    }

    @Override
    public ResultSet getResultSet() throws SQLException {
        return wrap(m_statement.getResultSet());
    }

    @Override
    public int getUpdateCount() throws SQLException {
        return m_statement.getUpdateCount();
    }

    @Override
    public boolean getMoreResults() throws SQLException {
        return m_statement.getMoreResults();
    }

    @Override
    public void setFetchDirection(final int direction) throws SQLException {
        m_statement.setFetchDirection(direction);
    }

    @Override
    public int getFetchDirection() throws SQLException {
        return m_statement.getFetchDirection();
    }

    @Override
    public void setFetchSize(final int rows) throws SQLException {
        m_statement.setFetchSize(rows);
    }

    @Override
    public int getFetchSize() throws SQLException {
        return m_statement.getFetchSize();
    }

    @Override
    public int getResultSetConcurrency() throws SQLException {
        return m_statement.getResultSetConcurrency();
    }

    @Override
    public int getResultSetType() throws SQLException {
        return m_statement.getResultSetType();
    }

    @Override
    public void addBatch(final String sql) throws SQLException {
        m_statement.addBatch(sql);
    }

    @Override
    public void clearBatch() throws SQLException {
        m_statement.clearBatch();
    }

    @Override
    public int[] executeBatch() throws SQLException {
        return m_statement.executeBatch();
    }

    @Override
    public Connection getConnection() throws SQLException {
        return m_connection;
    }

    @Override
    public boolean getMoreResults(final int current) throws SQLException {
        return m_statement.getMoreResults(current);
    }

    @Override
    public ResultSet getGeneratedKeys() throws SQLException {
        return wrap(m_statement.getGeneratedKeys());
    }

    @Override
    public int executeUpdate(final String sql, final int autoGeneratedKeys) throws SQLException {
        return m_statement.executeUpdate(sql, autoGeneratedKeys);
    }

    @Override
    public int executeUpdate(final String sql, final int[] columnIndexes) throws SQLException {
        return m_statement.executeUpdate(sql, columnIndexes);
    }

    @Override
    public int executeUpdate(final String sql, final String[] columnNames) throws SQLException {
        return m_statement.executeUpdate(sql, columnNames);
    }

    @Override
    public boolean execute(final String sql, final int autoGeneratedKeys) throws SQLException {
        return m_statement.execute(sql, autoGeneratedKeys);
    }

    @Override
    public boolean execute(final String sql, final int[] columnIndexes) throws SQLException {
        return m_statement.execute(sql, columnIndexes);
    }

    @Override
    public boolean execute(final String sql, final String[] columnNames) throws SQLException {
        return m_statement.execute(sql, columnNames);
    }

    @Override
    public int getResultSetHoldability() throws SQLException {
        return m_statement.getResultSetHoldability();
    }

    @Override
    public boolean isClosed() throws SQLException {
        return m_statement.isClosed();
    }

    @Override
    public void setPoolable(final boolean poolable) throws SQLException {
        m_statement.setPoolable(poolable);
    }

    @Override
    public boolean isPoolable() throws SQLException {
        return m_statement.isPoolable();
    }

    @Override
    public void closeOnCompletion() throws SQLException {
        m_statement.closeOnCompletion();
    }

    @Override
    public boolean isCloseOnCompletion() throws SQLException {
        return m_statement.isCloseOnCompletion();
    }

    /**
     * Wraps a {@link ResultSet} object.
     *
     * @param resultSet the {@link ResultSet} object to wrap.
     * @return the wrapped {@link ResultSet} object.
     * @throws SQLException if a database access error occurs or called on a closed instance.
     */
    protected abstract ResultSet wrap(ResultSet resultSet) throws SQLException;

}
