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
 */
package org.knime.database.connection.impl.managing.transaction;

import static java.util.Objects.requireNonNull;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_TRANSACTION_ENABLED;
import static org.knime.database.connection.transaction.Transaction.Status.ACTIVE;
import static org.knime.database.connection.transaction.Transaction.Status.INACTIVE;

import java.sql.Array;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.util.Optional;

import org.knime.core.node.NodeLogger;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.transaction.LocalTransaction;
import org.knime.database.connection.transaction.LocalTransaction.CompletionAction;
import org.knime.database.connection.transaction.Transaction;
import org.knime.database.connection.transaction.impl.BroadTransaction;
import org.knime.database.connection.transaction.impl.BroadTransactionManagingConnection;
import org.knime.database.connection.wrappers.AbstractArrayWrapper;
import org.knime.database.connection.wrappers.AbstractCallableStatementWrapper;
import org.knime.database.connection.wrappers.AbstractConnectionWrapper;
import org.knime.database.connection.wrappers.AbstractDatabaseMetaDataWrapper;
import org.knime.database.connection.wrappers.AbstractPreparedStatementWrapper;
import org.knime.database.connection.wrappers.AbstractResultSetWrapper;
import org.knime.database.connection.wrappers.AbstractStatementWrapper;
import org.knime.database.util.Wrappers;

/**
 * {@link Connection} wrapper that manages broad and local transactions.
 *
 * @author Noemi Balassa
 */
public class BroadTransactionManagingConnectionWrapper extends AbstractConnectionWrapper
    implements BroadTransactionManagingConnection, BroadTransactionManagingWrapper {
    private class BroadTransactionManagingArray extends AbstractArrayWrapper
        implements BroadTransactionManagingWrapper {
        BroadTransactionManagingArray(final Array array) {
            super(array);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return BroadTransactionManagingConnectionWrapper.this.wrap(resultSet.getStatement(), resultSet);
        }
    }

    private class BroadTransactionManagingCallableStatement extends AbstractCallableStatementWrapper
        implements BroadTransactionManagingWrapper {
        BroadTransactionManagingCallableStatement(final CallableStatement statement) {
            super(BroadTransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return BroadTransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    private class BroadTransactionManagingDatabaseMetaData extends AbstractDatabaseMetaDataWrapper
        implements BroadTransactionManagingWrapper {
        BroadTransactionManagingDatabaseMetaData(final DatabaseMetaData databaseMetaData) {
            super(BroadTransactionManagingConnectionWrapper.this, databaseMetaData);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return BroadTransactionManagingConnectionWrapper.this.wrap(resultSet.getStatement(), resultSet);
        }
    }

    private class BroadTransactionManagingPreparedStatement extends AbstractPreparedStatementWrapper
        implements BroadTransactionManagingWrapper {
        BroadTransactionManagingPreparedStatement(final PreparedStatement statement) {
            super(BroadTransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return BroadTransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    private class BroadTransactionManagingResultSet extends AbstractResultSetWrapper
        implements BroadTransactionManagingWrapper {
        BroadTransactionManagingResultSet(final Statement statement, final ResultSet resultSet) throws SQLException {
            super(requireBroadTransactionManagingStatement(statement), resultSet);
        }

        @Override
        protected Array wrap(final Array array) throws SQLException {
            return BroadTransactionManagingConnectionWrapper.this.wrap(array);
        }
    }

    private class BroadTransactionManagingStatement extends AbstractStatementWrapper
        implements BroadTransactionManagingWrapper {
        BroadTransactionManagingStatement(final Statement statement) {
            super(BroadTransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return BroadTransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    // Locking is not used because the associated connection is expected to be exclusively owned.
    private class LongTransaction implements BroadTransaction {
        private Status m_status = ACTIVE;

        LongTransaction() throws SQLException {
            final Connection connection = m_connection;
            if (!connection.getAutoCommit()) {
                throw new SQLException("Auto-commit mode has already been disabled.");
            }
            connection.setAutoCommit(false);
        }

        @Override
        public void close() throws SQLException {
            if (isActive() && !m_connection.isClosed()) {
                LONG_TRANSACTION_LOGGER.debug("Closing the large-scale transaction...");
                final Connection connection = m_connection;
                LONG_TRANSACTION_LOGGER.debug("Rolling back all uncommitted changes...");
                connection.rollback();
                LONG_TRANSACTION_LOGGER.debug("Enabling auto-commit mode...");
                connection.setAutoCommit(true);
                m_status = INACTIVE;
                LONG_TRANSACTION_LOGGER.debug("The large-scale transaction has been successfully closed.");
                m_broadTransaction = Optional.empty();
            }
        }

        @Override
        public void commit() throws SQLException {
            if (isActive()) {
                LONG_TRANSACTION_LOGGER.debug("Committing the large-scale transaction...");
                m_connection.commit();
                LONG_TRANSACTION_LOGGER.debug("The large-scale transaction has been successfully committed.");
            }
        }

        @Override
        public Status getStatus() {
            return m_status;
        }

        @Override
        public void rollback() throws SQLException {
            if (isActive()) {
                LONG_TRANSACTION_LOGGER.debug("Rolling back the large-scale transaction...");
                m_connection.rollback();
                LONG_TRANSACTION_LOGGER.debug("The large-scale transaction has been successfully rolled back.");
            }
        }

        private boolean isActive() {
            return m_status == ACTIVE;
        }
    }

    private class ShortTransaction implements LocalTransaction {
        private final CompletionAction m_completionAction;

        private Status m_status;

        ShortTransaction(final CompletionAction completionAction, final Status status) {
            m_completionAction = requireNonNull(completionAction, "completionAction");
            m_status = requireNonNull(status, "status");
        }

        @Override
        public void close() throws SQLException {
            if (isActive() && !m_connection.isClosed()) {
                SHORT_TRANSACTION_LOGGER.debug("Closing the small-scale transaction...");
                final Connection connection = m_connection;
                if (m_completionAction == CompletionAction.ROLLBACK) {
                    SHORT_TRANSACTION_LOGGER.debug("Rolling back all uncommitted changes...");
                    connection.rollback();
                }
                SHORT_TRANSACTION_LOGGER.debug("Enabling auto-commit mode...");
                connection.setAutoCommit(true);
                m_status = INACTIVE;
                SHORT_TRANSACTION_LOGGER.debug("The small-scale transaction has been successfully closed.");
            }
            if (m_localTransaction.orElse(null) == this) {
                m_localTransaction = Optional.empty();
                SHORT_TRANSACTION_LOGGER.debug("The small-scale transaction has been removed.");
            } else {
                //usually this should not happen only if someone kept the transaction object and reused it after closing
                SHORT_TRANSACTION_LOGGER
                    .warn("The small-scale transaction could not be removed because it is not the current one.");
            }
        }

        @Override
        public void commit() throws SQLException {
            if (isActive()) {
                SHORT_TRANSACTION_LOGGER.debug("Committing the small-scale transaction...");
                m_connection.commit();
                SHORT_TRANSACTION_LOGGER.debug("The small-scale transaction has been successfully committed.");
            }
        }

        @Override
        public CompletionAction getCompletionAction() {
            return m_completionAction;
        }

        @Override
        public Status getStatus() {
            return m_status;
        }

        @Override
        public void rollback() throws SQLException {
            if (isActive()) {
                SHORT_TRANSACTION_LOGGER.debug("Rolling back the small-scale transaction...");
                m_connection.rollback();
                SHORT_TRANSACTION_LOGGER.debug("The small-scale transaction has been successfully rolled back.");
            }
        }

        private boolean isActive() {
            return m_status == ACTIVE;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(BroadTransactionManagingConnectionWrapper.class);

    private static final NodeLogger LONG_TRANSACTION_LOGGER = NodeLogger.getLogger(LongTransaction.class);

    private static final NodeLogger SHORT_TRANSACTION_LOGGER = NodeLogger.getLogger(ShortTransaction.class);

    private static boolean isBroadTransactionManaging(final Object object) throws SQLException {
        return Wrappers.isWrapperFor(object, BroadTransactionManagingWrapper.class);
    }

    private static SQLException jdbcTransactionConfigurationException() {
        return new SQLException("Direct JDBC transaction configuration is not allowed.");
    }

    private static Statement requireBroadTransactionManagingStatement(final Statement statement) throws SQLException {
        if (statement != null && !isBroadTransactionManaging(statement)) {
            throw new IllegalArgumentException("statement must be a broad transaction managing statement.");
        }
        return statement;
    }

    private final AttributeValueRepository m_attributeValues;

    private Optional<BroadTransaction> m_broadTransaction = Optional.empty();

    private final Connection m_connection;

    private Optional<LocalTransaction> m_localTransaction = Optional.empty();

    /**
     * Constructs a {@link BroadTransactionManagingConnectionWrapper} object.
     *
     * @param connection the {@link Connection} object to wrap.
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     */
    public BroadTransactionManagingConnectionWrapper(final Connection connection,
        final AttributeValueRepository attributeValues) {
        super(connection);
        m_connection = connection;
        m_attributeValues = requireNonNull(attributeValues, "attributeValues");
    }

    @Override
    public BroadTransaction beginTransaction() throws SQLException {
        if (!m_attributeValues.get(ATTRIBUTE_TRANSACTION_ENABLED)) {
            throw new SQLException("Transactions are disabled.");
        }
        if (m_broadTransaction.isPresent()) {
            if (m_broadTransaction.get().getStatus() == ACTIVE) {
                throw new SQLException("An active transaction already exists.");
            } else {
                LOGGER.error("An inactive transaction has not been removed.");
                // To avoid repeating the message if the new transaction creation fails.
                m_broadTransaction = Optional.empty();
            }
        }
        if (m_localTransaction.isPresent()) {
            if (m_localTransaction.get().getStatus() == ACTIVE) {
                throw new SQLException("A local transaction is in progress.");
            } else {
                LOGGER.error("An inactive local transaction exists without a broad transaction.");
            }
        }
        final BroadTransaction transaction = new LongTransaction();
        m_broadTransaction = Optional.of(transaction);
        return transaction;
    }

    @Override
    public LocalTransaction beginLocalTransaction(final CompletionAction completionAction) throws SQLException {
        if (m_localTransaction.isPresent()) {
            throw new SQLException("A local transaction already exists.");
        }
        final boolean active = m_attributeValues.get(ATTRIBUTE_TRANSACTION_ENABLED)
            && m_broadTransaction.map(Transaction::getStatus).orElse(INACTIVE) != ACTIVE
            && m_connection.getAutoCommit(); //check auto commit to see if someone has tampered with original connection
        if (active) {
            m_connection.setAutoCommit(false);
        }
        final LocalTransaction transaction = new ShortTransaction(completionAction, active ? ACTIVE : INACTIVE);
        m_localTransaction = Optional.of(transaction);
        return transaction;
    }

    @Override
    public void commit() throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public boolean getAutoCommit() throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public Optional<LocalTransaction> getLocalTransaction() throws SQLException {
        return m_localTransaction;
    }

    @Override
    public Optional<BroadTransaction> getTransaction() throws SQLException {
        return m_broadTransaction;
    }

    @Override
    public int getTransactionIsolation() throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public void releaseSavepoint(final Savepoint savepoint) throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public void rollback() throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public void rollback(final Savepoint savepoint) throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public void setAutoCommit(final boolean autoCommit) throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public Savepoint setSavepoint() throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public Savepoint setSavepoint(final String name) throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    public void setTransactionIsolation(final int level) throws SQLException {
        throw jdbcTransactionConfigurationException();
    }

    @Override
    protected Array wrap(final Array array) throws SQLException {
        return isBroadTransactionManaging(array) ? array : new BroadTransactionManagingArray(array);
    }

    @Override
    protected CallableStatement wrap(final CallableStatement statement) throws SQLException {
        return isBroadTransactionManaging(statement) ? statement
            : new BroadTransactionManagingCallableStatement(statement);
    }

    @Override
    protected DatabaseMetaData wrap(final DatabaseMetaData metadata) throws SQLException {
        return isBroadTransactionManaging(metadata) ? metadata : new BroadTransactionManagingDatabaseMetaData(metadata);
    }

    @Override
    protected PreparedStatement wrap(final PreparedStatement statement) throws SQLException {
        return isBroadTransactionManaging(statement) ? statement : statement instanceof CallableStatement
            ? wrap((CallableStatement)statement) : new BroadTransactionManagingPreparedStatement(statement);
    }

    @Override
    protected Statement wrap(final Statement statement) throws SQLException {
        return isBroadTransactionManaging(statement) ? statement : statement instanceof PreparedStatement
            ? wrap((PreparedStatement)statement) : new BroadTransactionManagingStatement(statement);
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
        return isBroadTransactionManaging(resultSet) ? resultSet
            : new BroadTransactionManagingResultSet(statement == null ? null : wrap(statement), resultSet);
    }
}
