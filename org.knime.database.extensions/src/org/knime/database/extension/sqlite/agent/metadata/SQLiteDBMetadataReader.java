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

package org.knime.database.extension.sqlite.agent.metadata;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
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
 * SQLite database metadata reader.
 * 
 * @author Viktor Buria
 */
public class SQLiteDBMetadataReader extends DefaultDBMetadataReader {

    /**
     * Constructs a {@link SQLiteDBMetadataReader} object.
     * 
     * @param connectionProvider the connection supplier
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     */
    public SQLiteDBMetadataReader(final ConnectionProvider connectionProvider, final DBSQLDialect dialect) {
        super(connectionProvider, dialect);
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            final List<DBColumnContainer> columnContainers = getTablesAndViews(exec, connection, null, null);
            return Arrays.asList(new DefaultDBSchema("default", columnContainers));
        }
    }

}
