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

package org.knime.database.agent.metadata.impl;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBCatalog;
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

    private final Collection<DBCatalog> m_catalogues;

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
        if (m_metadataReader.supportsCatalogs()) {
            m_catalogues = fetchCatalogues();
            m_schemas = null;
        } else {
            m_catalogues = null;
            m_schemas = fetchSchemas();
        }
    }

    @Override
    public Timestamp getTimestamp() {
        return m_timestamp;
    }

    /**
     * Get the catalogues and schema data with table and views includes.
     *
     * @return list of {@link DBCatalog}
     * @throws SQLException if a database throw an exception
     * @throws CanceledExecutionException if the user has canceled the operation
     */
    private List<DBCatalog> fetchCatalogues() throws SQLException, CanceledExecutionException {
        try {
            return m_metadataReader.getDBCatalogs(m_executionMonitor);
        } catch (SQLException ex) {
            throw new SQLException("Cannot get schemas from database. Reason: " + ex.getMessage(), ex);
        }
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
            throw new SQLException("Cannot get schemas from database. Reason: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String getDatabaseName() {
        return m_databaseName;
    }

    @Override
    public boolean supportsCatalogs() {
        return m_metadataReader.supportsCatalogs();
    }

    @Override
    public Iterable<DBCatalog> getCatalogues() {
        if (m_catalogues == null) {
            throw new IllegalStateException("Catalogues not supported");
        }
        return m_catalogues;
    }

    @Override
    public Iterable<DBSchema> getSchemas() {
        if (m_schemas != null) {
            return m_schemas;
        }
        final Collection<DBSchema> schemaCollection = new LinkedList<>();
        for (DBCatalog dbCatalog : m_catalogues) {
            final Iterable<DBSchema> dbSchema = dbCatalog.getSchemas();
            for (DBSchema s : dbSchema) {
                schemaCollection.add(s);
            }
        }
        return schemaCollection;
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
