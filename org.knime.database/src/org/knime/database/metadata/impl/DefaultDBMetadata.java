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

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.node.NodeLogger;
import org.knime.database.api.DBSchemaObject;
import org.knime.database.api.DBTableObject;
import org.knime.database.api.DBViewObject;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.metadata.model.DBMetadata;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBMetadata implements DBMetadata {


    private final static NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBMetadata.class);

    private final ConnectionProvider m_connectionProvider;
    private final KNIMEDBProperties m_knimeDBProperties;
    private String m_databaseName;

    private final Iterable<DBSchemaObject> m_schemas;

    /**
     * Constructor for the DBMetadata. It fetches metadata information.
     * @param connectionProvider
     * @param knimeDBProperties
     *
     * @throws SQLException
     */
    public DefaultDBMetadata(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimeDBProperties)
            throws SQLException{
        m_connectionProvider = connectionProvider;
        m_knimeDBProperties = knimeDBProperties;
        m_schemas = fetchSchemasAndSetDBName();

    }

    /**
     * Get the schemas data with table and views includes and set the database name
     *
     * @throws SQLException
     */

    //TODO add metadatareader to this object
    private List<DBSchemaObject> fetchSchemasAndSetDBName() throws SQLException {
        final Connection connection = m_connectionProvider.getConnection();

        try {
            DatabaseMetaData dbMetaData = connection.getMetaData();
            m_databaseName = dbMetaData.getDatabaseProductName();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()){
                List<DBSchemaObject> schemaList = new ArrayList<>();
                while (rsSchemas.next()) {
                    String schemaName = rsSchemas.getString("TABLE_SCHEM");
                    List<DBTableObject> tableList = getTables(schemaName, dbMetaData);
                    List<DBViewObject> viewList = getViews(schemaName, dbMetaData);
                    schemaList.add(new DefaultDBSchemaObject(schemaName,tableList,viewList));
                }
                return schemaList;
            }

        } catch (SQLException ex) {
            throw new SQLException("Cannot get catalog from database. Reason: " + ex.getMessage());
        }
    }

    private List<DBTableObject> getTables(final String schemaName, final DatabaseMetaData dbMetaData) throws SQLException {
        try (ResultSet rsTables = dbMetaData.getTables(null, schemaName, "%", new String[] {"TABLE"})){
            List<DBTableObject> tableList = new ArrayList<>();
            while (rsTables.next()) {
                String tableName = rsTables.getString("TABLE_NAME");
                tableList.add(new DefaultDBTableObject(tableName));
            }

            return tableList;
        }
    }

    private List<DBViewObject> getViews(final String schemaName, final DatabaseMetaData dbMetaData) throws SQLException {
        try (ResultSet rsTables = dbMetaData.getTables(null, schemaName, "%", new String[] {"VIEW"})){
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


    @Override
    public Iterable<DBSchemaObject> getSchemas() {
        return m_schemas;
    }


}


