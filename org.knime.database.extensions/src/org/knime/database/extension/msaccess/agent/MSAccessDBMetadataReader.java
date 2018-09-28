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

package org.knime.database.extension.msaccess.agent;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBSchema;
import org.knime.database.model.impl.DefaultDBTable;

/**
 * Microsoft specific Meta data reader for UCanAccess.
 * 
 * @author Gal Rubinstein
 *
 */
public class MSAccessDBMetadataReader extends DefaultDBMetadataReader {

    private static final String SCHEMA = "PUBLIC";

    private static final String SELECT_ALL_TABLE_FROM_IS = "SELECT TABLE_NAME FROM UCA_METADATA.TABLES";

    /**
     * Constructor for {@link MSAccessDBMetadataReader}.
     * 
     * @param connectionProvider the connection supplier
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     */
    public MSAccessDBMetadataReader(final ConnectionProvider connectionProvider, final DBSQLDialect dialect) {
        super(connectionProvider, dialect);
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        DefaultDBSchema sc = null;
        try (Connection con = getConnectionProvider().getConnection(exec)) {
            final List<DBColumnContainer> tablesAndViews = getTablesAndViews(exec, con, null, SCHEMA);
            sc = new DefaultDBSchema(SCHEMA, tablesAndViews);
        }
        return Collections.singletonList(sc);
    }

    @Override
    protected List<DBColumnContainer> getTablesAndViews(final ExecutionMonitor exec, final Connection connection,
        final String catalog, final String schema) throws SQLException, CanceledExecutionException {
        //As of UCanAccess 4.0.4, views are not supported
        final List<DBColumnContainer> tables = new ArrayList<>();
        try (Statement stm = connection.createStatement(); ResultSet rs = stm.executeQuery(SELECT_ALL_TABLE_FROM_IS)) {
            while (rs.next()) {
                final DefaultDBTable table = new DefaultDBTable(rs.getString(1), SCHEMA);
                table.setMetadataReader(this);
                tables.add(table);
            }
        }
        return tables;
    }
}
