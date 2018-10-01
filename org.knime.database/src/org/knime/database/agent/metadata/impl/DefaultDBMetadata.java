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

package org.knime.database.agent.metadata.impl;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;

/**
 * Default implementation of the {@link DBMetadata} interface.
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBMetadata implements DBMetadata {

    private final DBMetadataReader m_metadataReader;

    private final ExecutionMonitor m_executionMonitor;

    private final Iterable<DBSchema> m_schemas;

    private final String m_databaseName;

    private final Timestamp m_timestamp = new Timestamp(System.currentTimeMillis());

    /**
     * Constructor for the DBMetadata. It fetches metadata information.
     *
     * @param executionMonitor the {@link ExecutionMonitor}
     * @param metadataReader the {@link DBMetadataReader}
     * @throws SQLException if a database throw an exception
     * @throws CanceledExecutionException if the user has canceled the operation
     */
    public DefaultDBMetadata(final ExecutionMonitor executionMonitor, final DBMetadataReader metadataReader)
        throws SQLException, CanceledExecutionException {
        m_metadataReader = metadataReader;
        m_executionMonitor = executionMonitor;

        m_databaseName = m_metadataReader.getDatabaseName(executionMonitor);

        m_schemas = fetchSchemas();
    }

    @Override
    public Timestamp getTimestamp() {
        return m_timestamp;
    }

    /**
     * Get the schemas data with table and views includes.
     *
     * @return list of {@link DBSchema}
     * @throws SQLException if a database throw an exception
     * @throws CanceledExecutionException if the user has canceled the operation
     */
    private List<DBSchema> fetchSchemas() throws SQLException, CanceledExecutionException {
        try {
            return m_metadataReader.getDBSchemas(m_executionMonitor);
        } catch (SQLException ex) {
            throw new SQLException("Cannot get schemas from database. Reason: " + ex.getMessage());
        }
    }

    @Override
    public String getDatabaseName() {
        return m_databaseName;

    }

    @Override
    public Iterable<DBSchema> getSchemas() {
        return m_schemas;
    }

    /**
     * Gets metadata reader.
     *
     * @return the {@link DBMetadataReader} object.
     */
    protected DBMetadataReader getMetadataReader() {
        return m_metadataReader;
    }

    /**
     * Gets assigned execution monitor.
     *
     * @return the {@link ExecutionMonitor} object.
     */
    protected ExecutionMonitor getExecutionMonitor() {
        return m_executionMonitor;
    }

}
