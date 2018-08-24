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
import java.util.Objects;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.SQLCommand;
import org.knime.database.attribute.AttributeValueRepository;

/**
 * This is a container for DBWriter execution.
 *
 * @author Mor Kalla
 */
public class ExecutionData {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ExecutionData.class);

    private final AttributeValueRepository m_attributeValues;

    private final int m_batchSize;

    private final Connection m_connection;

    private final ExecutionMonitor m_exec;

    private final boolean m_failOnError;

    private final SQLCommand m_insertForMergeStatement;

    private final SQLCommand m_statement;

    /**
     * Constructs a {@link ExecutionData} object.
     *
     * @param connection {@link Connection} object from the connection pool
     * @param exec {@link ExecutionMonitor} object from the node
     * @param batchSize the size of the batch, 1 if it's a single mode
     * @param failOnError the fail on error option from the node
     * @param statement the {@link SQLCommand} object
     * @param attributeValues the settings {@linkplain AttributeValueRepository attribute values}.
     */
    public ExecutionData(final Connection connection, final ExecutionMonitor exec, final int batchSize,
        final boolean failOnError, final SQLCommand statement, final AttributeValueRepository attributeValues) {
        m_connection = connection;
        m_exec = exec;
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_statement = statement;
        m_insertForMergeStatement = null;
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
    }

    /**
     * Constructs a {@link ExecutionData} object for merge operation with merge statement.
     *
     * @param connection {@link Connection} object from the connection pool
     * @param exec {@link ExecutionMonitor} object from the node
     * @param batchSize the size of the batch, 1 if it's a single mode
     * @param failOnError the fail on error option from the node
     * @param statement the {@link SQLCommand} object
     * @param insertForMergeStatement the {@link SQLCommand} object if manual merge is needed
     * @param attributeValues the settings {@linkplain AttributeValueRepository attribute values}.
     */
    public ExecutionData(final Connection connection, final ExecutionMonitor exec, final int batchSize,
        final boolean failOnError, final SQLCommand statement, final SQLCommand insertForMergeStatement,
        final AttributeValueRepository attributeValues) {
        m_connection = connection;
        m_exec = exec;
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_statement = statement;
        m_insertForMergeStatement = insertForMergeStatement;
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
    }

    /**
     * Gets the settings {@linkplain AttributeValueRepository attribute values}.
     *
     * @return a {@linkplain AttributeValueRepository repository} of attribute values.
     */
    public AttributeValueRepository getAttributeValues() {
        return m_attributeValues;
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
     * Gets the connection.
     *
     * @return the {@link Connection}
     */
    public Connection getConnection() {
        return m_connection;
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
     * Gets if the connection is in auto commit mode or not.
     *
     * @return {@code true} if the connection is use autocommit
     * @throws SQLException if something happens in the database
     */
    public boolean getAutoCommit() throws SQLException {
        return m_connection.getAutoCommit();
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
