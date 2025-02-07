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
package org.knime.database.connection.impl;

import java.sql.Array;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.database.connection.wrappers.AbstractArrayWrapper;
import org.knime.database.connection.wrappers.AbstractCallableStatementWrapper;
import org.knime.database.connection.wrappers.AbstractDatabaseMetaDataWrapper;
import org.knime.database.connection.wrappers.AbstractPreparedStatementWrapper;
import org.knime.database.connection.wrappers.AbstractResultSetWrapper;
import org.knime.database.connection.wrappers.AbstractStatementWrapper;
import org.knime.database.util.Wrappers;

/**
 * {@link Connection} wrapper that lets its wrapped connection be returned to its manager, i.e.&nbsp;relinquished.
 *
 * @author Noemi Balassa
 * @see AbstractRelinquishableConnection
 */
class RelinquishableConnection extends AbstractRelinquishableConnection implements RelinquishableWrapper {
    private class RelinquishableArray extends AbstractArrayWrapper implements RelinquishableWrapper {
        RelinquishableArray(final Array array) {
            super(array);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return RelinquishableConnection.this.wrap(resultSet.getStatement(), resultSet);
        }
    }

    private class RelinquishableCallableStatement extends AbstractCallableStatementWrapper
        implements RelinquishableWrapper {
        RelinquishableCallableStatement(final CallableStatement statement) {
            super(RelinquishableConnection.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return RelinquishableConnection.this.wrap(this, resultSet);
        }
    }

    private class RelinquishableDatabaseMetaData extends AbstractDatabaseMetaDataWrapper
        implements RelinquishableWrapper {
        RelinquishableDatabaseMetaData(final DatabaseMetaData databaseMetaData) {
            super(RelinquishableConnection.this, databaseMetaData);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return RelinquishableConnection.this.wrap(resultSet.getStatement(), resultSet);
        }
    }

    private class RelinquishablePreparedStatement extends AbstractPreparedStatementWrapper
        implements RelinquishableWrapper {
        RelinquishablePreparedStatement(final PreparedStatement statement) {
            super(RelinquishableConnection.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return RelinquishableConnection.this.wrap(this, resultSet);
        }
    }

    private class RelinquishableResultSet extends AbstractResultSetWrapper implements RelinquishableWrapper {
        RelinquishableResultSet(final Statement statement, final ResultSet resultSet) throws SQLException {
            super(requireRelinquishableStatement(statement), resultSet);
        }

        @Override
        protected Array wrap(final Array array) throws SQLException {
            return RelinquishableConnection.this.wrap(array);
        }
    }

    private class RelinquishableStatement extends AbstractStatementWrapper implements RelinquishableWrapper {
        RelinquishableStatement(final Statement statement) {
            super(RelinquishableConnection.this, statement);
        }

        @Override
        protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
            return RelinquishableConnection.this.wrap(this, resultSet);
        }
    }

    private static boolean isRelinquishable(final Object object) throws SQLException {
        return Wrappers.isWrapperFor(object, RelinquishableWrapper.class);
    }

    private static Statement requireRelinquishableStatement(final Statement statement) throws SQLException {
        if (statement != null && !isRelinquishable(statement)) {
            throw new IllegalArgumentException("statement must be a relinquishable statement.");
        }
        return statement;
    }

    /**
     * Constructs a {@link RelinquishableConnection} object.
     *
     * @param connection the {@link Connection} object to wrap.
     * @param manager the manager of the connection.
     */
    RelinquishableConnection(final Connection connection, final DBConnectionManager manager) {
        super(connection, manager);
    }

    @Override
    protected Array wrap(final Array array) throws SQLException {
        return isRelinquishable(array) ? array : new RelinquishableArray(array);
    }

    @Override
    protected CallableStatement wrap(final CallableStatement statement) throws SQLException {
        return isRelinquishable(statement) ? statement : new RelinquishableCallableStatement(statement);
    }

    @Override
    protected DatabaseMetaData wrap(final DatabaseMetaData metadata) throws SQLException {
        return isRelinquishable(metadata) ? metadata : new RelinquishableDatabaseMetaData(metadata);
    }

    @Override
    protected PreparedStatement wrap(final PreparedStatement statement) throws SQLException {
        return isRelinquishable(statement) ? statement : statement instanceof CallableStatement
            ? wrap((CallableStatement)statement) : new RelinquishablePreparedStatement(statement);
    }

    @Override
    protected Statement wrap(final Statement statement) throws SQLException {
        return isRelinquishable(statement) ? statement : statement instanceof PreparedStatement
            ? wrap((PreparedStatement)statement) : new RelinquishableStatement(statement);
    }

    private ResultSet wrap(final Statement statement, final ResultSet resultSet) throws SQLException {
        return isRelinquishable(resultSet) ? resultSet
            : new RelinquishableResultSet(statement == null ? null : wrap(statement), resultSet);
    }
}
