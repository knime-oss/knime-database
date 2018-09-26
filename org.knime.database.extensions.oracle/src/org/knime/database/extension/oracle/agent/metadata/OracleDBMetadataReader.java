/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.extension.oracle.agent.metadata;

import java.sql.Connection;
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
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBSchema;

/**
 * Oracle database metadata reader.
 * 
 * @author Viktor Buria
 */
public class OracleDBMetadataReader extends DefaultDBMetadataReader {

    private static final Set<String> IGNORED_ORACLE_SCHEMAS = new HashSet<>(Arrays.asList("APEX_040000",
        "APEX_PUBLIC_USER", "CTXSYS", "FLOWS_FILES", "MDSYS", "OUTLN", "SYS", "SYSTEM", "XDB", "XS$NULL"));

    /**
     * Constructs an {@link OracleDBMetadataReader} object.
     * 
     * @param connectionProvider the connection supplier
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     */
    public OracleDBMetadataReader(final ConnectionProvider connectionProvider, final DBSQLDialect dialect) {
        super(connectionProvider, dialect);
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            final DatabaseMetaData dbMetaData = connection.getMetaData();
            final List<DBSchema> schemas = new ArrayList<>();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()) {
                while (rsSchemas.next()) {
                    final String schema = rsSchemas.getString("TABLE_SCHEM");
                    if (!IGNORED_ORACLE_SCHEMAS.contains(schema)) {
                        final List<DBColumnContainer> columnContainers =
                            getTablesAndViews(exec, connection, null, schema);
                        schemas.add(new DefaultDBSchema(schema, columnContainers));
                    }
                }
            }
            return schemas;
        }
    }

}
