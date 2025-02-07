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

package org.knime.database.agent.writer.impl;

import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.SQLCommand;
import org.knime.database.connection.transaction.LocalTransaction;
import org.knime.database.session.DBSession;

/**
 * This is a container for DBWriter execution.
 *
 * @author Mor Kalla
 */
public class ExecutionData {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ExecutionData.class);

    private final int m_batchSize;

    private final Connection m_connection;

    private final ExecutionMonitor m_exec;

    private final boolean m_failOnError;

    private final SQLCommand m_insertForMergeStatement;

    private final LocalTransaction m_localTransaction;

    private final DBSession m_session;

    private final SQLCommand m_statement;

    /**
     * Constructs a {@link ExecutionData} object.
     *
     * @param connection {@link Connection} object from the connection pool
     * @param localTransaction the local transaction of the execution.
     * @param exec {@link ExecutionMonitor} object from the node
     * @param batchSize the size of the batch, 1 if it's a single mode
     * @param failOnError the fail on error option from the node
     * @param statement the {@link SQLCommand} object
     * @param session the current session.
     */
    public ExecutionData(final Connection connection, final LocalTransaction localTransaction,
        final ExecutionMonitor exec, final int batchSize, final boolean failOnError, final SQLCommand statement,
        final DBSession session) {
        m_connection = requireNonNull(connection, "connection");
        m_localTransaction = requireNonNull(localTransaction, "localTransaction");
        m_exec = requireNonNull(exec, "exec");
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_statement = requireNonNull(statement, "statement");
        m_insertForMergeStatement = null;
        m_session = requireNonNull(session, "session");
    }

    /**
     * Constructs a {@link ExecutionData} object for merge operation with merge statement.
     *
     * @param connection {@link Connection} object from the connection pool
     * @param localTransaction the local transaction of the execution.
     * @param exec {@link ExecutionMonitor} object from the node
     * @param batchSize the size of the batch, 1 if it's a single mode
     * @param failOnError the fail on error option from the node
     * @param statement the {@link SQLCommand} object
     * @param insertForMergeStatement the {@link SQLCommand} object if manual merge is needed
     * @param session the current session.
     */
    public ExecutionData(final Connection connection, final LocalTransaction localTransaction,
        final ExecutionMonitor exec, final int batchSize, final boolean failOnError, final SQLCommand statement,
        final SQLCommand insertForMergeStatement, final DBSession session) {
        m_connection = requireNonNull(connection, "connection");
        m_localTransaction = requireNonNull(localTransaction, "localTransaction");
        m_exec = requireNonNull(exec, "exec");
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_statement = requireNonNull(statement, "statement");
        m_insertForMergeStatement = insertForMergeStatement;
        m_session = requireNonNull(session, "session");
    }

    /**
     * Gets the local transaction of this execution.
     *
     * @return a {@link LocalTransaction} object.
     */
    public LocalTransaction getLocalTransaction() {
        return m_localTransaction;
    }

    /**
     * Gets the session.
     *
     * @return a {@link DBSession} object.
     */
    public DBSession getSession() {
        return m_session;
    }

    /**
     * Gets the statement.
     *
     * @return the {@link SQLCommand} object
     */
    public SQLCommand getStatement() {
        return m_statement;
    }

    /**
     * Gets the prepared statement from the statement.
     *
     * @return a new {@link PreparedStatement} object from statement
     * @throws SQLException if something happens in the database
     */
    public PreparedStatement createPreparedStatementFromStatement() throws SQLException {
        LOGGER.debug("Create SQL statement as prepareStatement: " + getStatement());
        return m_connection.prepareStatement(m_statement.getSQL());
    }

    /**
     * Gets the additional insert statement for merge operation.
     *
     * @return the {@link SQLCommand} object
     */
    public SQLCommand getInsertMergeStatement() {
        return m_insertForMergeStatement;
    }

    /**
     * Gets the prepared statement from the insert for merge statement.
     *
     * @return a new {@link PreparedStatement} from insert statement for merge
     * @throws SQLException if something happens in the database
     */
    public PreparedStatement createInsertPreparedStatementFromInsertForMergeStatement() throws SQLException {
        LOGGER.debug("Create SQL statement for merge insert as prepareStatement: " + getStatement());
        return m_connection.prepareStatement(m_insertForMergeStatement.getSQL());
    }

    /**
     * Gets the execution monitor.
     *
     * @return the {@link ExecutionMonitor} object
     */
    public ExecutionMonitor getExecutionMonitor() {
        return m_exec;
    }

    /**
     * Gets the batch size.
     *
     * @return the batch size
     */
    public int getBatchSize() {
        return m_batchSize;
    }

    /**
     * Gets the fail on error option.
     *
     * @return {@code true} if database should fail in case of error
     */
    public boolean isFailOnError() {
        return m_failOnError;
    }

    /**
     * Gets if the execution is in the batch mode.
     *
     * @return {@code true} if it's batch mode
     */
    public boolean isBatchMode() {
        return m_batchSize > 1;
    }

    /**
     * Gets if manual merge is needed or not.
     *
     * @return {@code true} if manual merge needed
     */
    public boolean isMultiStepMerge() {
        return m_insertForMergeStatement != null;
    }

}
