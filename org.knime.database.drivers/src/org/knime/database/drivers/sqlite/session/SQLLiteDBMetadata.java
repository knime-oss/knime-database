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

package org.knime.database.drivers.sqlite.session;

import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Arrays;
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
public class SQLLiteDBMetadata extends DefaultDBMetadata{

	private final static NodeLogger LOGGER = NodeLogger.getLogger(SQLLiteDBMetadata.class);

	/**Constructor for class SQLLiteDBMetadata.
	 * @param metadataReader
	 * @param executionMonitor
	 * @throws SQLException
	 * @throws CanceledExecutionException
	 */
	public SQLLiteDBMetadata(final DBMetaDataReader metadataReader, final ExecutionMonitor executionMonitor)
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
            final List<DBTableObject> tableList = getTablesFromCatalog(null,dbMetaData);
            final List<DBViewObject> viewList = getViewsFromCatalog(null,dbMetaData);
            return Arrays.asList(new DefaultDBSchemaObject("default", tableList,viewList));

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


