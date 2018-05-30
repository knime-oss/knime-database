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
 *   May 09, 2018 (Noemi_Balassa): created
 */
package org.knime.database.connection.impl.monitored;

import java.sql.Array;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.core.node.ExecutionMonitor;
import org.knime.database.connection.impl.AbstractConnectionWrapper;

/**
 * {@link Connection} wrapper that assigns an {@link ExecutionMonitor} for reporting or receiving execution updates.
 *
 * @author Noemi Balassa
 */
public class MonitoredConnection extends AbstractConnectionWrapper {
    private final ExecutionMonitor m_monitor;

    private final int m_pollingPeriod;

    /**
     * Constructs a {@link MonitoredConnection}.
     *
     * @param connection the {@link Connection} object to wrap.
     * @param monitor the monitor of the execution.
     * @param pollingPeriod the execution cancellation polling period in milliseconds.
     */
    public MonitoredConnection(final Connection connection, final ExecutionMonitor monitor, final int pollingPeriod) {
        super(connection);
        m_monitor = Objects.requireNonNull(monitor, "monitor");
        m_pollingPeriod = pollingPeriod;
    }

    @Override
    protected Array wrap(final Array array) throws SQLException {
        return array instanceof MonitoredArray ? array : new MonitoredArray(this, array);
    }

    @Override
    protected DatabaseMetaData wrap(final DatabaseMetaData metadata) throws SQLException {
        return metadata instanceof MonitoredDatabaseMetaData ? metadata : new MonitoredDatabaseMetaData(this, metadata);
    }

    @Override
    protected CallableStatement wrap(final CallableStatement statement) throws SQLException {
        return statement instanceof MonitoredCallableStatement ? statement
            : new MonitoredCallableStatement(this, statement);
    }

    @Override
    protected PreparedStatement wrap(final PreparedStatement statement) throws SQLException {
        return statement instanceof CallableStatement ? wrap((CallableStatement)statement)
            : statement instanceof MonitoredPreparedStatement ? statement
                : new MonitoredPreparedStatement(this, statement);
    }

    @Override
    protected Statement wrap(final Statement statement) throws SQLException {
        return statement instanceof PreparedStatement ? wrap((PreparedStatement)statement)
            : statement instanceof MonitoredStatement ? statement : new MonitoredStatement(this, statement);
    }

    /**
     * Prepares for the argument statement being canceled through this connection's monitor.
     *
     * @param statement the statement to be canceled in response to a cancellation event.
     * @return a {@link StatementCanceler} object.
     */
    // Needs to be protected for testing reasons.
    protected StatementCanceler prepareForCancellation(final Statement statement) {
        Objects.requireNonNull(statement, "statement");
        return new StatementCanceler(statement, m_monitor, m_pollingPeriod);
    }

    /**
     * Wraps a {@link ResultSet} object.
     *
     * @param statement the {@link Statement} object that produced the result set. May be {@code null}.
     * @param resultSet the {@link ResultSet} object to wrap.
     * @return the wrapped {@link ResultSet} object.
     * @throws SQLException if a database access error occurs or called on a closed instance.
     */
    ResultSet wrap(final Statement statement, final ResultSet resultSet) throws SQLException {
        return resultSet instanceof MonitoredResultSet ? resultSet
            : new MonitoredResultSet(this, statement == null ? null : wrap(statement), resultSet);
    }
}
