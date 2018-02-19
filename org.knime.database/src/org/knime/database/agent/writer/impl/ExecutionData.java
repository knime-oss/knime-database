/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.agent.writer.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.SQLQuery;

/**
 * This is a container for DBWriter execution.
 *
 * @author Mor Kalla, KNIME.com
 */
public class ExecutionData {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ExecutionData.class);

    private Connection m_connection;

    private ExecutionMonitor m_exec;

    private SQLQuery m_statement;

    private SQLQuery m_insertForMergeStatement;

    private int m_batchSize;

    private boolean m_failOnError;

    /**
     * Constructor for class ExecutionData.
     *
     * @param connection
     * @param exec
     * @param batchSize
     * @param failOnError
     * @param statement
     */
    public ExecutionData(final Connection connection, final ExecutionMonitor exec, final int batchSize,
        final boolean failOnError, final SQLQuery statement) {

        m_connection = connection;
        m_exec = exec;
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_statement = statement;
    }

    /**
     * Constructor for class ExecutionData.
     *
     * @param connection
     * @param exec
     * @param batchSize
     * @param failOnError
     * @param statement
     * @param insertForMergeStatement
     */
    public ExecutionData(final Connection connection, final ExecutionMonitor exec, final int batchSize,
        final boolean failOnError, final SQLQuery statement, final SQLQuery insertForMergeStatement) {

        m_connection = connection;
        m_exec = exec;
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_statement = statement;
        m_insertForMergeStatement = insertForMergeStatement;
    }

    /**
     * @return the statement
     */
    public SQLQuery getStatement() {
        return m_statement;
    }

    /**
     * @return a new prepared statement from statement
     * @throws SQLException
     */
    public PreparedStatement createPreparedStatementFromStatement() throws SQLException {
        LOGGER.debug("Create SQL statement as prepareStatement: " + getStatement());
        return m_connection.prepareStatement(m_statement.getQuery());
    }

    /**
     * @return the statement
     */
    public SQLQuery getInsertMergeStatement() {
        return m_insertForMergeStatement;
    }

    /**
     * @return a new prepared statement from insert statement for merge
     * @throws SQLException
     */
    public PreparedStatement createInsertPreparedStatementFromInsertForMergeStatement() throws SQLException {
        LOGGER.debug("Create SQL statement for merge insert as prepareStatement: " + getStatement());
        return m_connection.prepareStatement(m_insertForMergeStatement.getQuery());
    }

    /**
     * @return the connection
     */
    public Connection getConnection() {
        return m_connection;
    }

    /**
     * @return the execution monitor
     */
    public ExecutionMonitor getExecutionMonitor() {
        return m_exec;
    }

    /**
     * @return the batchSize
     */
    public int getBatchSize() {
        return m_batchSize;
    }

    /**
     * @return the failOnError
     */
    public boolean isFailOnError() {
        return m_failOnError;
    }

    /**
     * @return if it's batch mode or not
     */
    public boolean isBatchMode() {
        return m_batchSize > 1;
    }

    /**
     * @return the connection's auto commit value
     * @throws SQLException
     */
    public boolean getAutoCommit() throws SQLException {
        return m_connection.getAutoCommit();
    }

    /**
     * @return true if manual merge needed
     */
    public boolean isMultiStepMerge() {
        return m_insertForMergeStatement != null;
    }

}
