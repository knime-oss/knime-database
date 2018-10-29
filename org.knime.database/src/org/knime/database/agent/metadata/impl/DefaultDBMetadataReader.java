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
package org.knime.database.agent.metadata.impl;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.JDBCType;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBColumn;
import org.knime.database.model.impl.DefaultDBSchema;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.model.impl.DefaultDBView;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Default {@link DBMetadataReader} implementation.
 *
 * @author Mor Kalla
 */
public class DefaultDBMetadataReader implements DBMetadataReader {

    private static final String[] DATABASE_TABLE_TYPE = {"TABLE"};

    private static final String[] DATABASE_VIEW_TYPE = {"VIEW"};

    private final ConnectionProvider m_connectionProvider;

    private final DBSQLDialect m_dialect;

    private DBMetadata m_metadata;

    private static Pair<DBColumn[], DataTableSpec> getDBAndKNIMETableSpec(final ResultSet rs,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws InvalidSettingsException, SQLException {
        final ResultSetMetaData metaData = rs.getMetaData();
        final int columnCount = metaData.getColumnCount();
        final DBColumn[] dbCols = new DBColumn[columnCount];
        for (int i = 0; i < columnCount; i++) {
            final int dbColIdx = i + 1;
            final SQLType sqlType = JDBCType.valueOf(metaData.getColumnType(dbColIdx));
            final String columnName = metaData.getColumnLabel(dbColIdx);
            dbCols[i] = new DefaultDBColumn(columnName, sqlType, metaData.getColumnTypeName(dbColIdx));
        }
        final DBTableSpec tableSpec = new DefaultDBTableSpec(dbCols);
        final DataTableSpec spec = DBMetaDataHelper.createKNIMETableSpec(tableSpec,
            dataTypeMappingConfiguration.getProductionPathsFor(tableSpec.toExternalDataTableSpec()));
        return new Pair<>(dbCols, spec);
    }

    /**
     * Constructs a {@link DefaultDBMetadataReader} object.
     *
     * @param connectionProvider the connection supplier
     * @param dialect the {@link DBSQLDialect} to use for statement creation
     */
    public DefaultDBMetadataReader(final ConnectionProvider connectionProvider, final DBSQLDialect dialect) {
        m_connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
        m_dialect = Objects.requireNonNull(dialect, "dialect");
        m_metadata = null;
    }

    /**
     * {@inheritDoc}
     *
     * @throws SQLException if a database error occurs.
     */
    @Override
    public String[] getSQLKeywords() throws SQLException {
        try (Connection connection = m_connectionProvider.getConnection(null)) {
            return connection.getMetaData().getSQLKeywords().split(",");
        }
    }

    @Override
    public String[] getFunctions() throws SQLException {
        try (Connection connection = m_connectionProvider.getConnection(null)) {
            final DatabaseMetaData metaData = connection.getMetaData();
            return (metaData.getNumericFunctions() + metaData.getStringFunctions() + metaData.getSystemFunctions()
                + metaData.getTimeDateFunctions()).split(",");

        }
    }

    @Override
    public String getDatabaseName(final ExecutionMonitor exec) throws SQLException, CanceledExecutionException {
        try (Connection connection = m_connectionProvider.getConnection(exec);) {
            final DatabaseMetaData dbMetaData = connection.getMetaData();
            return dbMetaData.getDatabaseProductName();
        } catch (SQLException e) {
            throw new SQLException("unable to retrieve database name from meta data", e);
        }
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {
            final DatabaseMetaData dbMetaData = connection.getMetaData();
            final List<DBSchema> schemas = new ArrayList<>();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()) {
                while (rsSchemas.next()) {
                    final String schema = rsSchemas.getString("TABLE_SCHEM");
                    final List<DBColumnContainer> columnContainers = getTablesAndViews(exec, connection, null, schema);
                    schemas.add(new DefaultDBSchema(schema, columnContainers));
                }
            }
            if (schemas.isEmpty()) {
                try (ResultSet rsCatalogs = dbMetaData.getCatalogs()) {
                    while (rsCatalogs.next()) {
                        final String catalog = rsCatalogs.getString("TABLE_CAT");
                        final List<DBColumnContainer> columnContainers =
                            getTablesAndViews(exec, connection, catalog, null);
                        schemas.add(new DefaultDBSchema(catalog, columnContainers));
                    }
                }
            }
            return schemas;
        }
    }

//    @Override
//    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final SQLQuery query)
//        throws CanceledExecutionException, InvalidSettingsException, SQLException {
//        return getDBDataObject(exec, query,
//            DBTypeMappingRegistry.getInstance().getExtendedDefaultExternalToKnimeMappingConfiguration());
//    }

    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final SQLQuery query,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        exec.checkCanceled();
        final SQLQuery forMetadataOnly = m_dialect.dataManipulation().forMetadataOnly(query);
        exec.checkCanceled();
        try (Connection connection = m_connectionProvider.getConnection(exec);
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(forMetadataOnly.getQuery());) {
            exec.checkCanceled();
            final Pair<DBColumn[], DataTableSpec> specs = getDBAndKNIMETableSpec(rs, dataTypeMappingConfiguration);
            exec.checkCanceled();
            return new DBDataObject(query, specs.getSecond(), new DefaultDBTableSpec(specs.getFirst()));
        }
    }

    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final String schema, final String table,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final SQLQuery query = m_dialect.dataManipulation().createSelectStatement(schema, table);
        return getDBDataObject(exec, query, dataTypeMappingConfiguration);
    }

    /**
     * Gets database connection provider.
     *
     * @return the {@link ConnectionProvider}
     */
    protected ConnectionProvider getConnectionProvider() {
        return m_connectionProvider;
    }

    /**
     * Gets the tables and views from the underlying database's catalog and schema.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param connection the database connection
     * @param catalog the database catalog name
     * @param schema the database schema name
     * @return the tables and views from the underlying database's catalog
     * @throws SQLException on database error
     * @throws CanceledExecutionException on client cancellation
     */
    protected List<DBColumnContainer> getTablesAndViews(final ExecutionMonitor exec, final Connection connection,
        final String catalog, final String schema) throws SQLException, CanceledExecutionException {
        final List<DBColumnContainer> columnContainers = new ArrayList<>();
        final DatabaseMetaData dbMetaData = connection.getMetaData();
        final String schemaName = schema != null ? schema : catalog;
        try (ResultSet rsTables = dbMetaData.getTables(catalog, schema, "%", DATABASE_TABLE_TYPE)) {
            while (rsTables.next()) {
                exec.checkCanceled();
                final String tableName = rsTables.getString("TABLE_NAME");
                final DefaultDBTable table = new DefaultDBTable(tableName, schemaName);
                table.setMetadataReader(this);
                columnContainers.add(table);
            }
        }

        try (ResultSet rsViews = dbMetaData.getTables(catalog, schema, "%", DATABASE_VIEW_TYPE)) {
            while (rsViews.next()) {
                exec.checkCanceled();
                final String viewName = rsViews.getString("TABLE_NAME");
                final DefaultDBView view = new DefaultDBView(viewName, schemaName);
                view.setMetadataReader(this);
                columnContainers.add(view);
            }
        }

        return columnContainers;
    }

    @Override
    public boolean isTableExist(final ExecutionMonitor exec, final DBTable table)
        throws CanceledExecutionException, SQLException {
        final SQLQuery ifExistsQuery = m_dialect.dataManipulation().getTableExistsStatement(table);
        try (Connection con = m_connectionProvider.getConnection(exec);
                Statement statement = con.createStatement();
                ResultSet executeQuery = statement.executeQuery(ifExistsQuery.getQuery())) {
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws CanceledExecutionException
     */
    @Override
    public DBMetadata refreshMetadata(final ExecutionMonitor executionMonitor)
        throws SQLException, CanceledExecutionException {
        m_metadata = new DefaultDBMetadata(executionMonitor, this);
        return m_metadata;
    }

    @Override
    public Optional<DBMetadata> getMetadata() {
        return Optional.ofNullable(m_metadata);
    }

}
