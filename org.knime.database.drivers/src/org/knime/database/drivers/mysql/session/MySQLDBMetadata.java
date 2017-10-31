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

package org.knime.database.drivers.mysql.session;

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
import org.knime.database.metadata.impl.DefaultDBMetadata;
import org.knime.database.metadata.impl.DefaultDBSchemaObject;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class MySQLDBMetadata extends DefaultDBMetadata {

	private final static NodeLogger LOGGER = NodeLogger.getLogger(MySQLDBMetadata.class);

	/**Constructor for class MySQLDBMetadata.
	 * @param metadataReader
	 * @param executionMonitor
	 * @throws SQLException
	 * @throws CanceledExecutionException
	 */
	public MySQLDBMetadata(final DBMetaDataReader metadataReader, final ExecutionMonitor executionMonitor)
			throws SQLException, CanceledExecutionException {
		super(metadataReader, executionMonitor);
	}

    /**
     * Get the schemas data with table and views includes and set the database name
     *
     * @throws SQLException
     * @throws CanceledExecutionException
     */
	@Override
	protected List<DBSchemaObject> fetchSchemasAndSetDBName(final ExecutionMonitor executionMonitor)
			throws SQLException,CanceledExecutionException {
        try {
        	final DatabaseMetaData dbMetaData = m_metadataReader.readDatabaseMetaData(executionMonitor);
        	m_databaseName = dbMetaData.getDatabaseProductName();
            final List<DBSchemaObject> catalogList = new ArrayList<>();
            try (ResultSet rsCatalogs = dbMetaData.getCatalogs()){
                while (rsCatalogs.next()) {
                    final String catalogName = rsCatalogs.getString("TABLE_CAT");
                    final List<DBTableObject> tableList = getTablesFromCatalog(catalogName, dbMetaData);
                    final List<DBViewObject> viewList = getViewsFromCatalog(catalogName, dbMetaData);
                    catalogList.add(new DefaultDBSchemaObject(catalogName,tableList,viewList));
                }
            }
            return catalogList;
        } catch (final SQLException ex) {
            throw new SQLException("Cannot get catalog from database. Reason: " + ex.getMessage());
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


