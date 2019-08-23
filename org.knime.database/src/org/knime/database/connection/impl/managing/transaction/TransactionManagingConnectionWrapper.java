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
package org.knime.database.connection.impl.managing.transaction;

import static java.util.Objects.requireNonNull;

import java.sql.Array;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

import org.knime.core.node.NodeLogger;
import org.knime.database.connection.impl.AbstractArrayWrapper;
import org.knime.database.connection.impl.AbstractCallableStatementWrapper;
import org.knime.database.connection.impl.AbstractConnectionWrapper;
import org.knime.database.connection.impl.AbstractDatabaseMetaDataWrapper;
import org.knime.database.connection.impl.AbstractPreparedStatementWrapper;
import org.knime.database.connection.impl.AbstractResultSetWrapper;
import org.knime.database.connection.impl.AbstractStatementWrapper;
import org.knime.database.connection.transaction.LocalTransaction;
import org.knime.database.connection.transaction.LocalTransaction.CompletionAction;
import org.knime.database.connection.transaction.Transaction;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.connection.transaction.impl.BroadTransactionManagingConnection;
import org.knime.database.util.Wrappers;
import org.knime.database.util.closeable.ThrowingCloseable;

/**
 * {@link Connection} wrapper that allows the management of transactions through dedicated objects.
 *
 * @author Noemi Balassa
 */
public class TransactionManagingConnectionWrapper extends AbstractConnectionWrapper
    implements TransactionManagingConnection, TransactionManagingWrapper {
    private class TransactionManagingArray extends AbstractArrayWrapper implements TransactionManagingWrapper {
        TransactionManagingArray(final Array array) {
            super(array);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return TransactionManagingConnectionWrapper.this.wrap(resultSet.getStatement(), resultSet);
        }
    }

    private class TransactionManagingCallableStatement extends AbstractCallableStatementWrapper
        implements TransactionManagingWrapper {
        TransactionManagingCallableStatement(final CallableStatement statement) {
            super(TransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return TransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    private class TransactionManagingDatabaseMetaData extends AbstractDatabaseMetaDataWrapper
        implements TransactionManagingWrapper {
        TransactionManagingDatabaseMetaData(final DatabaseMetaData databaseMetaData) {
            super(TransactionManagingConnectionWrapper.this, databaseMetaData);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return TransactionManagingConnectionWrapper.this.wrap(resultSet.getStatement(), resultSet);
        }
    }

    private class TransactionManagingPreparedStatement extends AbstractPreparedStatementWrapper
        implements TransactionManagingWrapper {
        TransactionManagingPreparedStatement(final PreparedStatement statement) {
            super(TransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return TransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    private class TransactionManagingResultSet extends AbstractResultSetWrapper implements TransactionManagingWrapper {
        TransactionManagingResultSet(final Statement statement, final ResultSet resultSet) throws SQLException {
            super(requireTransactionManagingStatement(statement), resultSet);
        }

        @Override
        protected Array wrap(final Array array) throws SQLException {
            return TransactionManagingConnectionWrapper.this.wrap(array);
        }
    }

    private class TransactionManagingStatement extends AbstractStatementWrapper implements TransactionManagingWrapper {
        TransactionManagingStatement(final Statement statement) {
            super(TransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return TransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(TransactionManagingWrapper.class);

    private static boolean isTransactionManaging(final Object object) throws SQLException {
        return Wrappers.isWrapperFor(object, TransactionManagingWrapper.class);
    }

    private static Statement requireTransactionManagingStatement(final Statement statement) throws SQLException {
        if (statement != null && !isTransactionManaging(statement)) {
            throw new IllegalArgumentException("statement must be a transaction managing statement.");
        }
        return statement;
    }

    private static Connection requireBroadTransactionManagingConnection(final Connection connection)
        throws SQLException {
        if (!Wrappers.isWrapperFor(requireNonNull(connection, "connection"), BroadTransactionManagingConnection.class)
            || !Wrappers.isWrapperFor(connection, BroadTransactionManagingWrapper.class)) {
            throw new IllegalArgumentException("connection must be a wrapped broad transaction managing connection.");
        }
        return connection;
    }

    private boolean m_closed;

    private final Connection m_connection;

    /**
     * Constructs a {@link TransactionManagingConnectionWrapper} object.
     *
     * @param connection the {@link Connection} object to wrap.
     * @throws SQLException if an error occurs while determining whether {@code connection} is a wrapped broad
     *             transaction managing connection.
     */
    public TransactionManagingConnectionWrapper(final Connection connection) throws SQLException {
        super(requireBroadTransactionManagingConnection(connection));
        m_connection = connection;
    }

    @Override
    public LocalTransaction beginLocalTransaction(final CompletionAction completionAction) throws SQLException {
        return m_connection.unwrap(BroadTransactionManagingConnection.class).beginLocalTransaction(completionAction);
    }

    @Override
    public void close() throws SQLException {
        if (!isClosed()) {
            try (ThrowingCloseable<SQLException> wrappedConnectionCloser = super::close) {
                final Optional<LocalTransaction> localTransaction =
                    m_connection.unwrap(BroadTransactionManagingConnection.class).getLocalTransaction();
                if (localTransaction.isPresent()) {
                    final String notice = "A local transaction has not been closed!";
                    LOGGER.coding(notice);
                    // The coding problem is not visible in production.
                    LOGGER.warn(notice);
                    try (LocalTransaction transactionToClose = localTransaction.get()) {
                        LOGGER.debug("Closing the unclosed local transaction...");
                    } catch (final Throwable throwable) {
                        LOGGER.warn("An error occurred during the closure of the unclosed local transaction.",
                            throwable);
                    }
                }
            } finally {
                m_closed = true;
                if (!super.isClosed()) {
                    LOGGER.error("The transaction managing connection has been closed,"
                        + " but the wrapped connection is still open.");
                } else {
                    LOGGER.debug("The transaction managing connection has been closed.");
                }
            }
        }
    }

    @Override
    public Optional<? extends Transaction> getTransaction() throws SQLException {
        return m_connection.unwrap(BroadTransactionManagingConnection.class).getTransaction();
    }

    @Override
    public boolean isClosed() throws SQLException {
        return m_closed || super.isClosed();
    }

    @Override
    protected Array wrap(final Array array) throws SQLException {
        return isTransactionManaging(array) ? array : new TransactionManagingArray(array);
    }

    @Override
    protected CallableStatement wrap(final CallableStatement statement) throws SQLException {
        return isTransactionManaging(statement) ? statement : new TransactionManagingCallableStatement(statement);
    }

    @Override
    protected DatabaseMetaData wrap(final DatabaseMetaData metadata) throws SQLException {
        return isTransactionManaging(metadata) ? metadata : new TransactionManagingDatabaseMetaData(metadata);
    }

    @Override
    protected PreparedStatement wrap(final PreparedStatement statement) throws SQLException {
        return isTransactionManaging(statement) ? statement : statement instanceof CallableStatement
            ? wrap((CallableStatement)statement) : new TransactionManagingPreparedStatement(statement);
    }

    @Override
    protected Statement wrap(final Statement statement) throws SQLException {
        return isTransactionManaging(statement) ? statement : statement instanceof PreparedStatement
            ? wrap((PreparedStatement)statement) : new TransactionManagingStatement(statement);
    }

    /**
     * Wraps a {@link ResultSet} object.
     *
     * @param statement the {@link Statement} object that produced the result set. May be {@code null}.
     * @param resultSet the {@link ResultSet} object to wrap.
     * @return the wrapped {@link ResultSet} object.
     * @throws SQLException if a database access error occurs or this connection is closed.
     */
    private ResultSet wrap(final Statement statement, final ResultSet resultSet) throws SQLException {
        return isTransactionManaging(resultSet) ? resultSet
            : new TransactionManagingResultSet(statement == null ? null : wrap(statement), resultSet);
    }
}
