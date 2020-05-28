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
package org.knime.database.testing.framework.db;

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

import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.transaction.LocalTransaction;
import org.knime.database.connection.transaction.LocalTransaction.CompletionAction;
import org.knime.database.connection.transaction.Transaction;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.connection.wrappers.AbstractArrayWrapper;
import org.knime.database.connection.wrappers.AbstractCallableStatementWrapper;
import org.knime.database.connection.wrappers.AbstractConnectionWrapper;
import org.knime.database.connection.wrappers.AbstractDatabaseMetaDataWrapper;
import org.knime.database.connection.wrappers.AbstractPreparedStatementWrapper;
import org.knime.database.connection.wrappers.AbstractResultSetWrapper;
import org.knime.database.connection.wrappers.AbstractStatementWrapper;
import org.knime.database.util.Wrappers;

/**
 * {@link Connection} wrapper that allows the management of local transactions only, for testing purposes.
 *
 * @author Noemi Balassa
 */
class LocalTestTransactionManagingConnectionWrapper extends AbstractConnectionWrapper
    implements TransactionManagingConnection, LocalTestTransactionManagingWrapper {
    private class LocalTransactionManagingArray extends AbstractArrayWrapper
        implements LocalTestTransactionManagingWrapper {
        LocalTransactionManagingArray(final Array array) {
            super(array);
        }

        @SuppressWarnings("resource")
        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return LocalTestTransactionManagingConnectionWrapper.this.wrap(resultSet.getStatement(), resultSet);
        }
    }

    private class LocalTransactionManagingCallableStatement extends AbstractCallableStatementWrapper
        implements LocalTestTransactionManagingWrapper {
        LocalTransactionManagingCallableStatement(final CallableStatement statement) {
            super(LocalTestTransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return LocalTestTransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    private class LocalTransactionManagingDatabaseMetaData extends AbstractDatabaseMetaDataWrapper
        implements LocalTestTransactionManagingWrapper {
        LocalTransactionManagingDatabaseMetaData(final DatabaseMetaData databaseMetaData) {
            super(LocalTestTransactionManagingConnectionWrapper.this, databaseMetaData);
        }

        @SuppressWarnings("resource")
        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return LocalTestTransactionManagingConnectionWrapper.this.wrap(resultSet.getStatement(), resultSet);
        }
    }

    private class LocalTransactionManagingPreparedStatement extends AbstractPreparedStatementWrapper
        implements LocalTestTransactionManagingWrapper {
        LocalTransactionManagingPreparedStatement(final PreparedStatement statement) {
            super(LocalTestTransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return LocalTestTransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    private class LocalTransactionManagingResultSet extends AbstractResultSetWrapper
        implements LocalTestTransactionManagingWrapper {
        @SuppressWarnings("resource")
        LocalTransactionManagingResultSet(final Statement statement, final ResultSet resultSet) throws SQLException {
            super(requireLocalTransactionManagingStatement(statement), resultSet);
        }

        @Override
        protected Array wrap(final Array array) throws SQLException {
            return LocalTestTransactionManagingConnectionWrapper.this.wrap(array);
        }
    }

    private class LocalTransactionManagingStatement extends AbstractStatementWrapper
        implements LocalTestTransactionManagingWrapper {
        LocalTransactionManagingStatement(final Statement statement) {
            super(LocalTestTransactionManagingConnectionWrapper.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return LocalTestTransactionManagingConnectionWrapper.this.wrap(this, resultSet);
        }
    }

    private static boolean isLocalTransactionManaging(final Object object) throws SQLException {
        return Wrappers.isWrapperFor(object, LocalTestTransactionManagingWrapper.class);
    }

    private static Statement requireLocalTransactionManagingStatement(final Statement statement) throws SQLException {
        if (statement != null && !isLocalTransactionManaging(statement)) {
            throw new IllegalArgumentException("statement must be a transaction managing statement.");
        }
        return statement;
    }

    private final Connection m_connection;

    private final AttributeValueRepository m_attributeValues;

    /**
     * Constructs a {@link LocalTestTransactionManagingConnectionWrapper} object.
     *
     * @param connection the {@link Connection} object to wrap.
     * @param attributeValues the settings attribute values.
     */
    LocalTestTransactionManagingConnectionWrapper(final Connection connection,
        final AttributeValueRepository attributeValues) {
        super(connection);
        m_connection = connection;
        m_attributeValues = requireNonNull(attributeValues, "attributeValues");
    }

    @Override
    public LocalTransaction beginLocalTransaction(final CompletionAction completionAction) throws SQLException {
        return new LocalTestTransaction(m_connection, m_attributeValues, completionAction);
    }

    @Override
    public Optional<? extends Transaction> getTransaction() throws SQLException {
        throw new UnsupportedOperationException();
    }

    @Override
    protected Array wrap(final Array array) throws SQLException {
        return isLocalTransactionManaging(array) ? array : new LocalTransactionManagingArray(array);
    }

    @Override
    protected CallableStatement wrap(final CallableStatement statement) throws SQLException {
        return isLocalTransactionManaging(statement) ? statement
            : new LocalTransactionManagingCallableStatement(statement);
    }

    @Override
    protected DatabaseMetaData wrap(final DatabaseMetaData metadata) throws SQLException {
        return isLocalTransactionManaging(metadata) ? metadata : new LocalTransactionManagingDatabaseMetaData(metadata);
    }

    @SuppressWarnings("resource")
    @Override
    protected PreparedStatement wrap(final PreparedStatement statement) throws SQLException {
        return isLocalTransactionManaging(statement) ? statement : statement instanceof CallableStatement
            ? wrap((CallableStatement)statement) : new LocalTransactionManagingPreparedStatement(statement);
    }

    @SuppressWarnings("resource")
    @Override
    protected Statement wrap(final Statement statement) throws SQLException {
        return isLocalTransactionManaging(statement) ? statement : statement instanceof PreparedStatement
            ? wrap((PreparedStatement)statement) : new LocalTransactionManagingStatement(statement);
    }

    /**
     * Wraps a {@link ResultSet} object.
     *
     * @param statement the {@link Statement} object that produced the result set. May be {@code null}.
     * @param resultSet the {@link ResultSet} object to wrap.
     * @return the wrapped {@link ResultSet} object.
     * @throws SQLException if a database access error occurs or this connection is closed.
     */
    @SuppressWarnings("resource")
    private ResultSet wrap(final Statement statement, final ResultSet resultSet) throws SQLException {
        return isLocalTransactionManaging(resultSet) ? resultSet
            : new LocalTransactionManagingResultSet(statement == null ? null : wrap(statement), resultSet);
    }
}
