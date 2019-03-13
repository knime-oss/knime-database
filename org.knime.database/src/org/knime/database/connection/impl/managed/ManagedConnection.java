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
package org.knime.database.connection.impl.managed;

import static java.util.Objects.requireNonNull;

import java.lang.ref.WeakReference;
import java.sql.Array;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collection;
import java.util.LinkedList;
import java.util.concurrent.Executor;

import org.knime.core.node.NodeLogger;
import org.knime.database.connection.impl.AbstractRelinquishableConnection;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.util.closeable.SafeCloseable;

/**
 * {@link Connection} wrapper that associates the instance with a connection manager.
 *
 * @author Noemi Balassa
 */
public class ManagedConnection extends AbstractRelinquishableConnection {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(ManagedConnection.class);

    private boolean m_closed;

    private final DBConnectionManager m_manager;

    private final Collection<WeakReference<Statement>> m_statements = new LinkedList<>();

    /**
     * Constructs a {@link ManagedConnection} object.
     *
     * @param connection the {@link Connection} object to wrap.
     * @param manager the manager of the connection.
     */
    public ManagedConnection(final Connection connection, final DBConnectionManager manager) {
        super(connection);
        m_manager = requireNonNull(manager, "manager");
    }

    @Override
    public void abort(final Executor executor) throws SQLException {
        LOGGER.warn(
            "abort has been called. The managed connection will be closed; the native connection will not be aborted.");
        close();
    }

    @Override
    public void close() throws SQLException {
        if (!isClosed()) {
            try (SafeCloseable relinquisher = this::relinquish) {
                final Collection<WeakReference<Statement>> statements = m_statements;
                if (!statements.isEmpty()) {
                    int unclosedCount = 0;
                    for (final WeakReference<Statement> statementReference : statements) {
                        try (Statement statementToClose = statementReference.get()) {
                            if (statementToClose != null && !statementToClose.isClosed()) {
                                ++unclosedCount;
                            }
                        } catch (Error | RuntimeException | SQLException error) {
                            LOGGER.warn("An error occurred during the closure of an unclosed statement.", error);
                        }
                    }
                    statements.clear();
                    if (unclosedCount == 0) {
                        LOGGER.debug("All the statements have already been closed.");
                    } else {
                        LOGGER.warnWithFormat(
                            "%d statements have not been closed before the closure of the managed connection.",
                            unclosedCount);
                    }
                }
            } finally {
                m_closed = true;
                if (!super.isClosed()) {
                    LOGGER.error("The managed connection has been closed, but could not be relinquished.");
                } else {
                    LOGGER.debug("The managed connection has been closed.");
                }
            }
        }
    }

    @Override
    public boolean isClosed() throws SQLException {
        return m_closed || super.isClosed();
    }

    @Override
    public boolean isValid(final int timeout) throws SQLException {
        if (timeout < 0) {
            throw new SQLException("timeout must not be less than 0.");
        }
        return !isClosed() && super.isValid(timeout);
    }

    @Override
    protected void ensureOpenConnectionWrapper() throws SQLException {
        if (isClosed()) {
            throw new SQLException("Connection has already been closed.");
        }
    }

    @Override
    protected Array wrap(final Array array) throws SQLException {
        return array instanceof ManagedArray ? array : new ManagedArray(this, array);
    }

    @Override
    protected DatabaseMetaData wrap(final DatabaseMetaData metadata) throws SQLException {
        return metadata instanceof ManagedDatabaseMetaData ? metadata : new ManagedDatabaseMetaData(this, metadata);
    }

    @Override
    protected CallableStatement wrap(final CallableStatement statement) throws SQLException {
        return statement instanceof ManagedCallableStatement ? statement
            : new ManagedCallableStatement(this, addStatement(statement));
    }

    @Override
    protected PreparedStatement wrap(final PreparedStatement statement) throws SQLException {
        return statement instanceof CallableStatement ? wrap((CallableStatement)statement)
            : statement instanceof ManagedPreparedStatement ? statement
                : new ManagedPreparedStatement(this, addStatement(statement));
    }

    @Override
    protected Statement wrap(final Statement statement) throws SQLException {
        return statement instanceof PreparedStatement ? wrap((PreparedStatement)statement)
            : statement instanceof ManagedStatement ? statement : new ManagedStatement(this, addStatement(statement));
    }

    /**
     * Wraps a {@link ResultSet} object.
     *
     * @param statement the {@link Statement} object that produced the result set. May be {@code null}.
     * @param resultSet the {@link ResultSet} object to wrap.
     * @return the wrapped {@link ResultSet} object.
     * @throws SQLException if a database access error occurs or this connection is closed.
     */
    ResultSet wrap(final Statement statement, final ResultSet resultSet) throws SQLException {
        return resultSet instanceof ManagedResultSet ? resultSet
            : new ManagedResultSet(this, statement == null ? null : wrap(statement), resultSet);
    }

    private <T extends Statement> T addStatement(final T statement) {
        m_statements.add(new WeakReference<>(statement));
        return statement;
    }

    private void relinquish() {
        m_manager.relinquishConnection(this);
        LOGGER.debug("The managed connection has been relinquished.");
    }
}
