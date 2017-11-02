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

package org.knime.database.metadata.impl;

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.impl.DBTableName;
import org.knime.database.api.impl.DBViewName;
import org.knime.database.api.impl.DefaultDBSchema;
import org.knime.database.metadata.model.DBColumnContainer;
import org.knime.database.metadata.model.DBMetadata;
import org.knime.database.metadata.model.DBSchema;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBMetadata implements DBMetadata {


    private final static NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBMetadata.class);

    /**
     *
     */
    protected final DBMetaDataReader m_metadataReader;

    /**
     * Name of the database
     */
    protected String m_databaseName;

    /**
     * Iterable of schemas from database
     */
    protected final Iterable<DBSchema> m_schemas;

    /**
     * Constructor for the DBMetadata. It fetches metadata information.
     * @param metadataReader
     * @param executionMonitor
     *
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    public DefaultDBMetadata(final DBMetaDataReader metadataReader, final ExecutionMonitor executionMonitor) throws SQLException, CanceledExecutionException{
        m_metadataReader = metadataReader;
        m_schemas = fetchSchemasAndSetDBName(executionMonitor);
    }

    /**
     * Get the schemas data with table and views includes and set the database name
     * @param executionMonitor
     * @return list of @{DBSchema}
     *
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    protected List<DBSchema> fetchSchemasAndSetDBName(final ExecutionMonitor executionMonitor) throws SQLException, CanceledExecutionException {
        try {
            DatabaseMetaData dbMetaData = m_metadataReader.readDatabaseMetaData(executionMonitor);
            m_databaseName = dbMetaData.getDatabaseProductName();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()){
                List<DBSchema> schemaList = new ArrayList<>();
                while (rsSchemas.next()) {
                    String schemaName = rsSchemas.getString("TABLE_SCHEM");
                    List<DBColumnContainer> columnContainerList = getTablesAndViews(schemaName, dbMetaData);
                    schemaList.add(new DefaultDBSchema(schemaName,columnContainerList));
                }
                if (schemaList.isEmpty()) {
                    try (ResultSet rsCatalogs = dbMetaData.getCatalogs()){
                        while (rsCatalogs.next()) {
                            String catalogName = rsCatalogs.getString("TABLE_CAT");
                            List<DBColumnContainer> columnContainerList = getTablesAndViewsFromCatalog(catalogName, dbMetaData);
                            schemaList.add(new DefaultDBSchema(catalogName,columnContainerList));
                        }
                    }
                }
                return schemaList;
            }
        } catch (SQLException ex) {
            throw new SQLException("Cannot get catalog from database. Reason: " + ex.getMessage());
        }
    }

    /** get the tables and views from a specific schema
     * @param schemaName
     * @param dbMetaData
     * @return list of @{DBColumnContainer}
     * @throws SQLException
     */
    protected List<DBColumnContainer> getTablesAndViews(final String schemaName, final DatabaseMetaData dbMetaData) throws SQLException {
        List<DBColumnContainer> columnContainerList = new ArrayList<>();

        try (ResultSet rsTables = dbMetaData.getTables(null, schemaName, "%", new String[] {"TABLE"})){
            while (rsTables.next()) {
                String tableName = rsTables.getString("TABLE_NAME");
                DBTableName table = new DBTableName(tableName, schemaName);
                table.setMetadataReader(m_metadataReader);
                columnContainerList.add(table);
            }
        }

        try (ResultSet rsTables = dbMetaData.getTables(null, schemaName, "%", new String[] {"VIEW"})){
            while (rsTables.next()) {
                String viewName = rsTables.getString("TABLE_NAME");
                DBViewName view = new DBViewName(viewName, schemaName);
                view.setMetadataReader(m_metadataReader);
                columnContainerList.add(view);
            }
        }


        return columnContainerList;
    }

    /** get the tables from a specific catalog
     * @param catalogName
     * @param dbMetaData
     * @return list of @{DBColumnContainer}
     * @throws SQLException
     */
    protected List<DBColumnContainer> getTablesAndViewsFromCatalog(final String catalogName, final DatabaseMetaData dbMetaData) throws SQLException {
        List<DBColumnContainer> columnContainerList = new ArrayList<>();

        try (ResultSet rsTables = dbMetaData.getTables(catalogName, null, "%", new String[] {"TABLE"})){
            while (rsTables.next()) {
                String tableName = rsTables.getString("TABLE_NAME");
                DBTableName table = new DBTableName(tableName, catalogName);
                table.setMetadataReader(m_metadataReader);
                columnContainerList.add(table);
            }

        }

        try (ResultSet rsTables = dbMetaData.getTables(catalogName, null, "%", new String[] {"VIEW"})){
            while (rsTables.next()) {
                String viewName = rsTables.getString("TABLE_NAME");
                DBViewName view = new DBViewName(viewName, catalogName);
                view.setMetadataReader(m_metadataReader);
                columnContainerList.add(view);
            }

        }

        return columnContainerList;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDatabaseName() {
        return m_databaseName;

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Iterable<DBSchema> getSchemas() {
        return m_schemas;
    }


}


