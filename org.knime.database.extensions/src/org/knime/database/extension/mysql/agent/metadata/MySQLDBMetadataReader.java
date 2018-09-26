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

package org.knime.database.extension.mysql.agent.metadata;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBSchema;

/**
 * MySQL database metadata reader.
 * 
 * @author Viktor Buria
 */
public class MySQLDBMetadataReader extends DefaultDBMetadataReader {

    /**
     * Constructs a {@link MySQLDBMetadataReader} object.
     * 
     * @param connectionProvider the connection supplier
     * @param dialect the {@link DBSQLDialect} to use for statement creation
     */
    public MySQLDBMetadataReader(final ConnectionProvider connectionProvider, final DBSQLDialect dialect) {
        super(connectionProvider, dialect);
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            final DatabaseMetaData dbMetaData = connection.getMetaData();
            final List<DBSchema> schemas = new ArrayList<>();
            try (ResultSet rsCatalogs = dbMetaData.getCatalogs()) {
                while (rsCatalogs.next()) {
                    final String catalog = rsCatalogs.getString("TABLE_CAT");
                    final List<DBColumnContainer> columnContainers = getTablesAndViews(exec, connection, catalog, null);
                    schemas.add(new DefaultDBSchema(catalog, columnContainers));
                }
            }
            return schemas;
        }
    }

}
