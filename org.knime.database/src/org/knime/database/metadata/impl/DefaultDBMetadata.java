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
import org.knime.database.api.DBSchemaObject;
import org.knime.database.api.DBTableObject;
import org.knime.database.api.DBViewObject;
import org.knime.database.metadata.model.DBMetadata;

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
    protected final Iterable<DBSchemaObject> m_schemas;

    /**
     * Constructor for the DBMetadata. It fetches metadata information.
     * @param metadataReader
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
     * @return list of @{DBSchemaObject}
     *
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    protected List<DBSchemaObject> fetchSchemasAndSetDBName(final ExecutionMonitor executionMonitor) throws SQLException, CanceledExecutionException {
        try {
            DatabaseMetaData dbMetaData = m_metadataReader.readDatabaseMetaData(executionMonitor);
            m_databaseName = dbMetaData.getDatabaseProductName();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()){
                List<DBSchemaObject> schemaList = new ArrayList<>();
                while (rsSchemas.next()) {
                    String schemaName = rsSchemas.getString("TABLE_SCHEM");
                    List<DBTableObject> tableList = getTables(schemaName, dbMetaData);
                    List<DBViewObject> viewList = getViews(schemaName, dbMetaData);
                    schemaList.add(new DefaultDBSchemaObject(schemaName,tableList,viewList));
                }
                if (schemaList.isEmpty()) {
                    try (ResultSet rsCatalogs = dbMetaData.getCatalogs()){
                        while (rsCatalogs.next()) {
                            String catalogName = rsCatalogs.getString("TABLE_CAT");
                            List<DBTableObject> tableList = getTablesFromCatalog(catalogName, dbMetaData);
                            List<DBViewObject> viewList = getViewsFromCatalog(catalogName, dbMetaData);
                            schemaList.add(new DefaultDBSchemaObject(catalogName,tableList,viewList));
                        }
                    }
                }
                return schemaList;
            }
        } catch (SQLException ex) {
            throw new SQLException("Cannot get catalog from database. Reason: " + ex.getMessage());
        }
    }

    /** get the tables from a specific schema
     * @param schemaName
     * @param dbMetaData
     * @return list of @{DBTableObject}
     * @throws SQLException
     */
    protected List<DBTableObject> getTables(final String schemaName, final DatabaseMetaData dbMetaData) throws SQLException {
        try (ResultSet rsTables = dbMetaData.getTables(null, schemaName, "%", new String[] {"TABLE"})){
            List<DBTableObject> tableList = new ArrayList<>();
            while (rsTables.next()) {
                String tableName = rsTables.getString("TABLE_NAME");
                tableList.add(new DefaultDBTableObject(tableName));
            }

            return tableList;
        }
    }

    /** get the tables from a specific catalog
     * @param catalogName
     * @param dbMetaData
     * @return list of @{DBTableObject}
     * @throws SQLException
     */
    protected List<DBTableObject> getTablesFromCatalog(final String catalogName, final DatabaseMetaData dbMetaData) throws SQLException {
        try (ResultSet rsTables = dbMetaData.getTables(catalogName, null, "%", new String[] {"TABLE"})){
            List<DBTableObject> tableList = new ArrayList<>();
            while (rsTables.next()) {
                String tableName = rsTables.getString("TABLE_NAME");
                tableList.add(new DefaultDBTableObject(tableName));
            }

            return tableList;
        }
    }


    /** get the views from a specific schema
     * @param schemaName
     * @param dbMetaData
     * @return list of @{DBViewObject}
     * @throws SQLException
     */
    protected List<DBViewObject> getViews(final String schemaName, final DatabaseMetaData dbMetaData) throws SQLException {
        try (ResultSet rsTables = dbMetaData.getTables(null, schemaName, "%", new String[] {"VIEW"})){
            List<DBViewObject> viewList = new ArrayList<>();
            while (rsTables.next()) {
                String viewName = rsTables.getString("TABLE_NAME");
                viewList.add(new DefaultDBViewObject(viewName));
            }

            return viewList;
        }
    }


    /** get the views from a specific catalog
     * @param catalogName
     * @param dbMetaData
     * @return list of @{DBViewObject}
     * @throws SQLException
     */
    protected List<DBViewObject> getViewsFromCatalog(final String catalogName, final DatabaseMetaData dbMetaData) throws SQLException {
        try (ResultSet rsTables = dbMetaData.getTables(catalogName, null, "%", new String[] {"VIEW"})){
            List<DBViewObject> viewList = new ArrayList<>();
            while (rsTables.next()) {
                String viewName = rsTables.getString("TABLE_NAME");
                viewList.add(new DefaultDBViewObject(viewName));
            }

            return viewList;
        }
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
    public Iterable<DBSchemaObject> getSchemas() {
        return m_schemas;
    }


}


