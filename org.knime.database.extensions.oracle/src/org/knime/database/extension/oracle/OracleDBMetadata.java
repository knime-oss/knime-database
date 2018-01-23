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

package org.knime.database.extension.oracle;

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadata;
import org.knime.database.agent.metadata.impl.model.DefaultDBSchema;
import org.knime.database.agent.metadata.model.DBColumnContainer;
import org.knime.database.agent.metadata.model.DBSchema;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class OracleDBMetadata extends DefaultDBMetadata {

    private static final Set<String> IGNORED_ORACLE_SCHEMAS = new HashSet<>(Arrays.asList(new String[]{"APEX_040000",
        "APEX_PUBLIC_USER", "CTXSYS", "FLOWS_FILES", "MDSYS", "OUTLN", "SYS", "SYSTEM", "XDB", "XS$NULL"}));

    /**
     * Constructor for class OracleDBMetadata.
     * 
     * @param metadataReader
     * @param executionMonitor
     * @throws SQLException
     * @throws CanceledExecutionException
     */
    public OracleDBMetadata(final DBMetaDataReader metadataReader, final ExecutionMonitor executionMonitor)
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
    protected List<DBSchema> fetchSchemasAndSetDBName() throws SQLException, CanceledExecutionException {
        try {
            final DatabaseMetaData dbMetaData = m_metadataReader.readDatabaseMetaData(m_executionMonitor);
            m_databaseName = dbMetaData.getDatabaseProductName();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()) {
                final List<DBSchema> schemas = new ArrayList<>();
                while (rsSchemas.next()) {
                    final String schemaName = rsSchemas.getString("TABLE_SCHEM");
                    if (!IGNORED_ORACLE_SCHEMAS.contains(schemaName)) {
                        final List<DBColumnContainer> columnContainers = getTablesAndViews(schemaName, dbMetaData);
                        schemas.add(new DefaultDBSchema(schemaName, columnContainers));
                    }
                }
                return schemas;
            }
        } catch (final SQLException ex) {
            throw new SQLException("Cannot get schemas from database. Reason: " + ex.getMessage());
        }
    }
}
