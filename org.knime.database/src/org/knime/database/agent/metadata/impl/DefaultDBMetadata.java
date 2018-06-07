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

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBSchema;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.model.impl.DefaultDBView;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBMetadata implements DBMetadata {

    private static final String[] DATABASE_TABLE_TYPE = {"TABLE"};

    private static final String[] DATABASE_VIEW_TYPE = {"VIEW"};

    private final DBMetadataReader m_metadataReader;

    private final ExecutionMonitor m_executionMonitor;

    private final Iterable<DBSchema> m_schemas;

    private String m_databaseName;

    /**
     * Constructor for the DBMetadata. It fetches metadata information.
     *
     * @param metadataReader
     * @param executionMonitor
     *
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    public DefaultDBMetadata(final DBMetadataReader metadataReader, final ExecutionMonitor executionMonitor)
        throws SQLException, CanceledExecutionException {
        m_metadataReader = metadataReader;
        m_executionMonitor = executionMonitor;
        m_schemas = fetchSchemasAndSetDBName();
    }

    /**
     * Get the schemas data with table and views includes and set the database name
     *
     * @return list of @{DBSchema}
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    protected List<DBSchema> fetchSchemasAndSetDBName() throws SQLException, CanceledExecutionException {
        try {
            final DatabaseMetaData dbMetaData = m_metadataReader.readDatabaseMetaData(m_executionMonitor);
            m_databaseName = dbMetaData.getDatabaseProductName();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()) {
                final List<DBSchema> schemas = new ArrayList<>();
                while (rsSchemas.next()) {
                    final String schemaName = rsSchemas.getString("TABLE_SCHEM");
                    final List<DBColumnContainer> columnContainers = getTablesAndViews(schemaName, dbMetaData);
                    schemas.add(new DefaultDBSchema(schemaName, columnContainers));
                }
                if (schemas.isEmpty()) {
                    try (ResultSet rsCatalogs = dbMetaData.getCatalogs()) {
                        while (rsCatalogs.next()) {
                            final String catalogName = rsCatalogs.getString("TABLE_CAT");
                            final List<DBColumnContainer> columnContainers =
                                getTablesAndViewsFromCatalog(catalogName, dbMetaData);
                            schemas.add(new DefaultDBSchema(catalogName, columnContainers));
                        }
                    }
                }
                return schemas;
            }
        } catch (SQLException ex) {
            throw new SQLException("Cannot get schemas from database. Reason: " + ex.getMessage());
        }
    }

    /**
     * get the tables and views from a specific schema
     *
     * @param schemaName
     * @param dbMetaData
     * @return list of @{DBColumnContainer}
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    protected List<DBColumnContainer> getTablesAndViews(final String schemaName, final DatabaseMetaData dbMetaData)
        throws SQLException, CanceledExecutionException {
        final List<DBColumnContainer> columnContainers = new ArrayList<>();

        try (ResultSet rsTables = dbMetaData.getTables(null, schemaName, "%", DATABASE_TABLE_TYPE)) {
            while (rsTables.next()) {
                m_executionMonitor.checkCanceled();
                final String tableName = rsTables.getString("TABLE_NAME");
                final DefaultDBTable table = new DefaultDBTable(tableName, schemaName);
                table.setMetadataReader(m_metadataReader);
                columnContainers.add(table);
            }
        }

        try (ResultSet rsViews = dbMetaData.getTables(null, schemaName, "%", DATABASE_VIEW_TYPE)) {
            while (rsViews.next()) {
                m_executionMonitor.checkCanceled();
                final String viewName = rsViews.getString("TABLE_NAME");
                final DefaultDBView view = new DefaultDBView(viewName, schemaName);
                view.setMetadataReader(m_metadataReader);
                columnContainers.add(view);
            }
        }

        return columnContainers;
    }

    /**
     * get the tables from a specific catalog
     *
     * @param catalogName
     * @param dbMetaData
     * @return list of @{DBColumnContainer}
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    protected List<DBColumnContainer> getTablesAndViewsFromCatalog(final String catalogName,
        final DatabaseMetaData dbMetaData) throws SQLException, CanceledExecutionException {
        final List<DBColumnContainer> columnContainers = new ArrayList<>();

        try (ResultSet rsTables = dbMetaData.getTables(catalogName, null, "%", DATABASE_TABLE_TYPE)) {
            while (rsTables.next()) {
                m_executionMonitor.checkCanceled();
                final String tableName = rsTables.getString("TABLE_NAME");
                final DefaultDBTable table = new DefaultDBTable(tableName, catalogName);
                table.setMetadataReader(m_metadataReader);
                columnContainers.add(table);
            }

        }

        try (ResultSet rsViews = dbMetaData.getTables(catalogName, null, "%", DATABASE_VIEW_TYPE)) {
            while (rsViews.next()) {
                m_executionMonitor.checkCanceled();
                final String viewName = rsViews.getString("TABLE_NAME");
                final DefaultDBView view = new DefaultDBView(viewName, catalogName);
                view.setMetadataReader(m_metadataReader);
                columnContainers.add(view);
            }

        }

        return columnContainers;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDatabaseName() {
        return m_databaseName;

    }

    /**
     * Set a database name.
     *
     * @param databaseName the name of database to set.
     */
    protected void setDatabaseName(final String databaseName) {
        m_databaseName = databaseName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Iterable<DBSchema> getSchemas() {
        return m_schemas;
    }

    /**
     * @return the {@link DBMetadataReader} object.
     */
    protected DBMetadataReader getMetadataReader() {
        return m_metadataReader;
    }

    /**
     * @return the {@linkplain ExecutionMonitor execution monitor}.
     */
    protected ExecutionMonitor getExecutionMonitor() {
        return m_executionMonitor;
    }

}
