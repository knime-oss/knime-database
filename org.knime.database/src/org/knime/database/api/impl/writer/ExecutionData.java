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

package org.knime.database.api.impl.writer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class ExecutionData {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ExecutionData.class);

    private Connection m_connection;
    private ExecutionMonitor m_exec;
    private String m_statement;
    private String m_insertForMergeStatement;
    private PreparedStatement m_preparedStatement;
    private PreparedStatement m_insertForMergePreparedStatement;
    private int m_batchSize;
    private boolean m_failOnError;

    /**Constructor for class ExecutionData.
     * @param connection
     * @param exec
     * @param batchSize
     * @param failOnError
     * @param statement
     */
    public ExecutionData(final Connection connection, final ExecutionMonitor exec, final int batchSize, final boolean failOnError, final String statement) {
        m_connection = connection;
        m_exec = exec;
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_statement = statement;
    }

    /**Constructor for class ExecutionData.
     * @param connection
     * @param exec
     * @param batchSize
     * @param failOnError
     * @param statement
     * @param mergeInsertStatement
     */
    public ExecutionData(final Connection connection, final ExecutionMonitor exec, final int batchSize, final boolean failOnError, final String statement, final String mergeInsertStatement) {
        m_connection = connection;
        m_exec = exec;
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_statement = statement;
        m_insertForMergeStatement = mergeInsertStatement;
    }

    /**
     * @return the statement
     */
    public String getStatement() {
        return m_statement;
    }

    /**
     * @return the insertForMergeStatement
     */
    public String getInsertForMergeStatement() {
        return m_insertForMergeStatement;
    }

    /**
     * @return the preparedStatement
     */
    public PreparedStatement getPreparedStatement() {
        return m_preparedStatement;
    }

    /**
     * @return
     * @throws SQLException
     */
    public PreparedStatement createPreparedStatementFromStatement() throws SQLException {
        LOGGER.debug("Create SQL statement as prepareStatement: " + getStatement());
        m_preparedStatement = m_connection.prepareStatement(m_statement);
        return m_preparedStatement;
    }

    /**
     * @return the insertForMergePreparedStatement
     */
    public PreparedStatement getInsertForMergePreparedStatement() {
        return m_insertForMergePreparedStatement;
    }

    /**
     * @return
     * @throws SQLException
     */
    public PreparedStatement createInsertPreparedStatementFromInsertForMergeStatement() throws SQLException {
        if (isMerge()) {
            LOGGER.debug("Create SQL statement for merge insert as prepareStatement: " + getInsertForMergeStatement());
            m_insertForMergePreparedStatement = m_connection.prepareStatement(m_insertForMergeStatement);
            return m_insertForMergePreparedStatement;
        }
        return null;
    }

    /**
     * @return the connection
     */
    public Connection getConnection() {
        return m_connection;
    }

    /**
     * @return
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
     * @return
     */
    public boolean isMerge() {
        return m_insertForMergeStatement != null;
    }

    /**
     * @return
     */
    public boolean isBatchMode() {
        return m_batchSize > 1;
    }

    /**
     * @return
     * @throws SQLException
     */
    public boolean getAutoCommit() throws SQLException {
        return m_connection.getAutoCommit();
    }

}
