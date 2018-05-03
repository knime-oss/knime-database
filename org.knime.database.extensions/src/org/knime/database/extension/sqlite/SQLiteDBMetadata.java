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

package org.knime.database.extension.sqlite;

import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadata;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBSchema;

/**
 * A SQL meta-data class for the SQLite database.
 *
 * @author Mor Kalla, KNIME.com
 */
public class SQLiteDBMetadata extends DefaultDBMetadata {

    /**
     * Constructor.
     *
     * @param metadataReader the instance of {@linkplain DBMetadataReader meta-data reader}.
     * @param executionMonitor the {@linkplain ExecutionMonitor execution monitor}.
     * @throws SQLException throws when SQL statement has been executed with an exception.
     * @throws CanceledExecutionException throws when user asked to cancel a current operation.
     */
    public SQLiteDBMetadata(final DBMetadataReader metadataReader, final ExecutionMonitor executionMonitor)
        throws SQLException, CanceledExecutionException {
        super(metadataReader, executionMonitor);
    }

    /**
     * Get the schemas data with table and views includes and set the database name.
     *
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    @Override
    protected List<DBSchema> fetchSchemasAndSetDBName() throws SQLException, CanceledExecutionException {
        try {
            final DatabaseMetaData dbMetaData = getMetadataReader().readDatabaseMetaData(getExecutionMonitor());
            setDatabaseName(dbMetaData.getDatabaseProductName());
            final List<DBColumnContainer> columnContainers = getTablesAndViewsFromCatalog(null, dbMetaData);
            return Arrays.asList(new DefaultDBSchema("default", columnContainers));

        } catch (final SQLException ex) {
            throw new SQLException("Cannot get schemas from database. Reason: " + ex.getMessage());
        }
    }

}
