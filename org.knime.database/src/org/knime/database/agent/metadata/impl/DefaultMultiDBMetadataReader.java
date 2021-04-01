/*
 * ------------------------------------------------------------------------
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.metadata.impl;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBCatalog;
import org.knime.database.model.impl.DefaultDBSchema;
import org.knime.database.session.DBSessionReference;

/**
 * Default {@link DBMetadataReader} implementation that supports multiple databases.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.4
 */
public class DefaultMultiDBMetadataReader extends DefaultDBMetadataReader {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultMultiDBMetadataReader.class);

    /**
     * Constructs a {@link DefaultMultiDBMetadataReader} object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultMultiDBMetadataReader(final DBSessionReference sessionReference) {
        super(sessionReference);
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            return getDBSchemas(connection, exec, null);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsCatalogs() {
        return true;
    }

    @Override
    public List<DBCatalog> getDBCatalogs(final ExecutionMonitor exec)
            throws CanceledExecutionException, SQLException {
        final List<DBCatalog> schemas = new ArrayList<>();
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            final DatabaseMetaData dbMetaData = connection.getMetaData();
            final Collection<String> catalogs = new LinkedList<>();
            try (ResultSet rsCatalogs = dbMetaData.getCatalogs()) {
                while (rsCatalogs.next()) {
                    catalogs.add(rsCatalogs.getString(TABLE_CAT));
                }
            }
            for (String catalog : catalogs) {
                try {
                    schemas.add(new DefaultDBCatalog(catalog, getDBSchemas(connection, exec, catalog)));
                } catch (Exception ex) {
                    LOGGER.debug("Could not fetch schema information for catalog:" + catalog, ex);
                }
            }
            return schemas;
        }
    }

    private List<DBSchema> getDBSchemas(final Connection connection, final ExecutionMonitor exec, final String catalog)
            throws CanceledExecutionException, SQLException {
        final DatabaseMetaData dbMetaData = connection.getMetaData();
        final List<DBSchema> schemas = new ArrayList<>();
        try (ResultSet rsSchemas = dbMetaData.getSchemas(catalog, null)) {
            while (rsSchemas.next()) {
                final String schema = rsSchemas.getString(TABLE_SCHEM);
                final List<DBColumnContainer> columnContainers = getTablesAndViews(exec, connection, catalog, schema);
                schemas.add(new DefaultDBSchema(schema, columnContainers));
            }
        }
        return schemas;
    }
//
//    /**
//     * Gets the tables and views from the underlying database's catalog and schema.
//     *
//     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
//     * @param connection the database connection
//     * @param catalog the database catalog name
//     * @param schema the database schema name
//     * @return the tables and views from the underlying database's catalog
//     * @throws SQLException on database error
//     * @throws CanceledExecutionException on client cancellation
//     */
//    @Override
//    protected List<DBColumnContainer> getTablesAndViews(final ExecutionMonitor exec, final Connection connection,
//        final String catalog, final String schema) throws SQLException, CanceledExecutionException {
//        final List<DBColumnContainer> columnContainers = new ArrayList<>();
//        final DatabaseMetaData dbMetaData = connection.getMetaData();
//        final String schemaName = schema != null ? schema : catalog;
//        try (ResultSet rsTables = dbMetaData.getTables(catalog, schema, "%", DATABASE_TABLE_TYPE)) {
//            while (rsTables.next()) {
//                exec.checkCanceled();
//                final String tableName = rsTables.getString(TABLE_NAME_COLUMN);
//                final DefaultDBTable table = new DefaultDBTable(tableName, schemaName, catalog);
//                table.setMetadataReader(this);
//                columnContainers.add(table);
//            }
//        }
//
//        try (ResultSet rsViews = dbMetaData.getTables(catalog, schema, "%", DATABASE_VIEW_TYPE)) {
//            while (rsViews.next()) {
//                exec.checkCanceled();
//                final String viewName = rsViews.getString(TABLE_NAME_COLUMN);
//                final DefaultDBView view = new DefaultDBView(viewName, schemaName, catalog);
//                view.setMetadataReader(this);
//                columnContainers.add(view);
//            }
//        }
//
//        return columnContainers;
//    }

}
