/*
 * ------------------------------------------------------------------------
 *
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
 * ---------------------------------------------------------------------
 */

package org.knime.database.agent.metadata.impl;

import static java.util.Objects.requireNonNull;
import static org.knime.database.agent.metadata.DBMetaDataHelper.createKNIMETableSpec;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.JDBCType;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBCatalog;
import org.knime.database.model.impl.DefaultDBColumn;
import org.knime.database.model.impl.DefaultDBColumnContainer;
import org.knime.database.model.impl.DefaultDBSchema;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.model.impl.DefaultDBView;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.database.util.query.SQLQueryFlattener;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Default {@link DBMetadataReader} implementation.
 *
 * @author Mor Kalla
 */
public class DefaultDBMetadataReader implements DBMetadataReader {
    /**
     * Attribute that indicates the capability to support multiple databases within the same statement.
     * @since 4.4
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_MULTI_DBS;

    /**
     * Attribute with a list of table types to retrieve and show in the metadata browser.
     * @since 4.7
     */
    public static final Attribute<String> ATTRIBUTE_TABLE_TYPES;

    /**
     * Attribute that enables query flattening before returning the {@link DBDataObject}.
     * @since 4.7
     */
    public static final Attribute<Boolean> ATTRIBUTE_FLATTEN_QUERY;

    /**
     * The {@link AttributeCollection} of this {@link DBMetadataReader}.
     *
     * @since 4.4
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder();
        ATTRIBUTE_CAPABILITY_MULTI_DBS =
                builder.add(Accessibility.EDITABLE, "knime.db.capability.multi.dbs", false,
                    "Support multiple databases",
                    "Enables or disables support for multiple databases in a single statement.");

        ATTRIBUTE_TABLE_TYPES =
            builder.setGroup(DBConnectionManagerAttributes.ATTRIBUTE_GROUP_METADATA).add(
                Accessibility.EDITABLE, "knime.db.connection.metadata.table.types", "TABLE, VIEW",
                "List of table types to show in metadata browser",
                "Comma separated list of table types to show in metadata browser.");

        ATTRIBUTE_FLATTEN_QUERY =
                builder.add(Accessibility.EDITABLE, "knime.db.connection.metadata.query.flatten", false,
                    "Flatten sub-queries where possible",
                    "Enables or disables sub-query flattening where possible.");

        ATTRIBUTES = builder.build();
    }

    private static final class ColumnContainerComparator implements Comparator<DBColumnContainer>, Serializable {

        private static final long serialVersionUID = 1L;
        private final Map<String, Integer> m_typeIdx;

        private ColumnContainerComparator(final String[] tableTypeArray) {
            m_typeIdx = new HashMap<>();
            for (int i = 0, length = tableTypeArray.length; i < length; i++) {
                m_typeIdx.put(tableTypeArray[i], i);
            }
        }

        private int getTypeIdx(final DBColumnContainer c) {
            final Optional<String> t = c.getTypeName();
            if (t.isEmpty()) {
                return -1;
            }
            final Integer idx = m_typeIdx.get(t.get());
            return idx != null ? idx : -1;
        }

        @Override
        public int compare(final DBColumnContainer o1, final DBColumnContainer o2) {
            if (o1 == o2) {
                return 0;
            }
            if (o1 == null) {
                return -1;
            }
            if (o2 == null) {
                return 1;
            }
            int result = StringUtils.compare(o1.getCatalogName(), o2.getCatalogName());
            if (result == 0) {
                result = StringUtils.compare(o1.getSchemaName(), o2.getSchemaName());
                if (result == 0) {
                    result = Integer.compare(getTypeIdx(o1), getTypeIdx(o2));
                    if (result == 0) {
                        //catalog, schema and type are equal only the name is left
                        result = StringUtils.compare(o1.getName(), o2.getName());
                    }
                }
            }
            return result;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBMetadataReader.class);

    private static final String TABLE_CAT = "TABLE_CAT";

    private static final String TABLE_SCHEM = "TABLE_SCHEM";

    private static final String TABLE_NAME_COLUMN = "TABLE_NAME";

    private static final String TABLE_TYPE_COLUMN = "TABLE_TYPE";

    private static final String DATABASE_TABLE_TYPE = "TABLE";

    private static final String DATABASE_VIEW_TYPE = "VIEW";

    private DBMetadata m_metadata;

    private final DBSessionReference m_sessionReference;

    private Pair<DBTableSpec, DataTableSpec> getDBAndKNIMETableSpec(final ExecutionMonitor exec, final ResultSet rs,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final ResultSetMetaData metaData = rs.getMetaData();
        final DBTableSpec tableSpec = getDBTableSpec(exec, metaData);
        final DataTableSpec spec =
            createKNIMETableSpec(tableSpec, externalToKnime.getProductionPathsFor(tableSpec.toExternalDataTableSpec()));
        return new Pair<>(tableSpec, spec);
    }

    /**
     * Constructs a {@link DefaultDBMetadataReader} object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBMetadataReader(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
        m_metadata = null;
    }

    @Override
    public boolean supportsCatalogs() {
        final Boolean supports = getSession().getAttributeValues().get(ATTRIBUTE_CAPABILITY_MULTI_DBS);
        return supports.booleanValue();
    }

    @Override
    public String getDatabaseName(final ExecutionMonitor exec) throws SQLException, CanceledExecutionException {
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            final DatabaseMetaData dbMetaData = connection.getMetaData();
            return dbMetaData.getDatabaseProductName();
        } catch (SQLException e) {
            throw new SQLException("unable to retrieve database name from meta data", e);
        }
    }

    @Override
    public List<DBCatalog> getDBCatalogs(final ExecutionMonitor exec)
            throws CanceledExecutionException, SQLException {
        if (!supportsCatalogs()) {
            throw new IllegalStateException("DB does not support catalogs");
        }
        final List<DBCatalog> catalogs = new ArrayList<>();
        final List<String> catalogNames = new LinkedList<>();
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            final DatabaseMetaData dbMetaData = connection.getMetaData();
            try (ResultSet rsCatalogs = dbMetaData.getCatalogs()) {
                while (rsCatalogs.next()) {
                    catalogNames.add(rsCatalogs.getString(TABLE_CAT));
                }
            }
        }
        //sort alphabetically
        Collections.sort(catalogNames);

        for (String catalogName : catalogNames) {
            try {
                catalogs.add(
                    new DefaultDBCatalog(catalogName, (e) -> {
                        try (Connection connection = getConnectionProvider().getConnection(exec)) {
                            final DatabaseMetaData dbMetaData = connection.getMetaData();
                            return getDBSchemasForCatalog(e, dbMetaData, catalogName);
                        }
                    }));
            } catch (Exception ex) {
                LOGGER.debug("Could not fetch schema information for catalog:" + catalogName, ex);
            }
        }
        return catalogs;
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        if (supportsCatalogs()) {
            LOGGER.debug("Using getSchema for multi database db");
        }
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            //single database support
            return getDBSchemas(exec, connection);
        }
    }

    /**
     * Returns the {@link DBSchema}s for the provided catalog name.
     *
     * @param exec {@link ExecutionMonitor} to provide progress
     * @param dbMetaData {@link DatabaseMetaData} to use
     * @param catalog the catalog name
     * @return the {@link List} of {@link DBSchema}s
     * @throws SQLException if an exception occurs
     * @throws CanceledExecutionException if the operation has been canceled by the user
     * @since 4.4
     */
    protected List<DBSchema> getDBSchemasForCatalog(final ExecutionMonitor exec, final DatabaseMetaData dbMetaData,
        final String catalog) throws CanceledExecutionException, SQLException {
        final List<String> schemaNames = new ArrayList<>();
        try (ResultSet rsSchemas = dbMetaData.getSchemas(catalog, null)) {
            while (rsSchemas.next()) {
                schemaNames.add(rsSchemas.getString(TABLE_SCHEM));
            }
        }
        //sort alphabetically
        Collections.sort(schemaNames);

        final List<DBSchema> schemas = new ArrayList<>(schemaNames.size());
        for (String schemaName : schemaNames) {
            schemas.add(new DefaultDBSchema(schemaName, (e) -> {
                try (Connection connection = getConnectionProvider().getConnection(exec)) {
                    //we need to fetch the meta data again to get the latest info
                    final DatabaseMetaData metaData = connection.getMetaData();
                    return getTablesAndViews(e, metaData, catalog, schemaName);
                }
            }));
        }
        return schemas;
    }

    /**
     * Returns the {@link DBSchema}s for the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress
     * @param connection {@link Connection} to use
     * @return the {@link List} of {@link DBSchema}s
     * @throws SQLException if an exception occurs
     * @throws CanceledExecutionException if the operation has been canceled by the user
     * @since 4.4
     */
    protected List<DBSchema> getDBSchemas(final ExecutionMonitor exec, final Connection connection)
        throws SQLException, CanceledExecutionException {
        final DatabaseMetaData dbMetaData = connection.getMetaData();
        final List<DBSchema> schemas = new ArrayList<>();
        try (ResultSet rsSchemas = dbMetaData.getSchemas()) {
            while (rsSchemas.next()) {
                final String schema = rsSchemas.getString(TABLE_SCHEM);
                schemas.add(new DefaultDBSchema(schema, (e) -> {
                    //get a fresh connection and metadata to get the latest info
                    try (Connection con = getConnectionProvider().getConnection(exec)) {
                        final DatabaseMetaData metaData = con.getMetaData();
                        return getTablesAndViews(e, metaData, null, schema);
                    }
                }));
            }
        }
        if (schemas.isEmpty()) {
            //db might use catalogs instead of schemas
            try (ResultSet rsCatalogs = dbMetaData.getCatalogs()) {
                while (rsCatalogs.next()) {
                    final String catalog = rsCatalogs.getString(TABLE_CAT);
                    schemas.add(new DefaultDBSchema(catalog, (e) -> {
                        //get a fresh connection and metadata to get the latest info
                        try (Connection con = getConnectionProvider().getConnection(exec)) {
                            final DatabaseMetaData metaData = con.getMetaData();
                            return getTablesAndViews(e, metaData, catalog, null);
                        }
                    }));
                }
            }
        }
        if (schemas.isEmpty()) {
            //db has no schemas and catalogs e.g. Firebird
            schemas.add(new DefaultDBSchema((e) -> {
                //get a fresh connection and metadata to get the latest info
                try (Connection con = getConnectionProvider().getConnection(exec)) {
                    final DatabaseMetaData metaData = con.getMetaData();
                    return getTablesAndViews(e, metaData, null, null);
                }
            }));
        }
        return schemas;
    }

    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final SQLQuery query,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        exec.checkCanceled();
        final DBSession session = getSession();
        final SQLQuery forMetadataOnly = session.getDialect().dataManipulation().forMetadataOnly(query);
        exec.checkCanceled();

        final SQLQuery metadataQuery;
        if (getSession().getAttributeValues().get(ATTRIBUTE_FLATTEN_QUERY)) {
            final SQLQueryFlattener flattener = new SQLQueryFlattener(forMetadataOnly);
            metadataQuery = flattener.getOptimizedQuery();
        } else {
            metadataQuery = forMetadataOnly;
        }

        try (Connection connection = session.getConnectionProvider().getConnection(exec);
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(metadataQuery.getQuery());) {
            exec.checkCanceled();
            final Pair<DBTableSpec, DataTableSpec> specs = getDBAndKNIMETableSpec(exec, rs, externalToKnime);
            exec.checkCanceled();

            final SQLQuery resultQuery;
            if (getSession().getAttributeValues().get(ATTRIBUTE_FLATTEN_QUERY)) {
                final SQLQueryFlattener flattener = new SQLQueryFlattener(query);
                resultQuery = flattener.getOptimizedQuery();
            } else {
                resultQuery = query;
            }
            return new DBDataObject(resultQuery, specs.getSecond(), specs.getFirst());
        }
    }

    /**
     * Returns the {@link DBSession}.
     *
     * @return the {@link DBSession}
     * @since 4.4
     */
    protected DBSession getSession() {
        return m_sessionReference.get();
    }

    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final DBColumnContainer container,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final SQLQuery query = getSession().getDialect().dataManipulation().createSelectStatement(container);
        return getDBDataObject(exec, query, externalToKnime);
    }

    @Deprecated
    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final String schema, final String table,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final SQLQuery query = getSession().getDialect().dataManipulation().createSelectStatement(
            new DefaultDBColumnContainer(table, schema));
        return getDBDataObject(exec, query, externalToKnime);
    }

    @Override
    public DBTableSpec getDBTableSpec(final ExecutionMonitor exec, final DBTable table)
        throws CanceledExecutionException, SQLException {
        requireNonNull(exec, "exec");
        final DBSession session = getSession();
        final DBSQLDialect dialect = session.getDialect();
        final DBSQLDialect.DataManipulationLanguage dml = dialect.dataManipulation();
        exec.checkCanceled();
        try (Connection connection = session.getConnectionProvider().getConnection(exec);
            Statement statement = connection.createStatement();
            ResultSet resultSet =
                    statement.executeQuery(dml.forMetadataOnly(dml.createSelectStatement(table)).getQuery())) {
            exec.checkCanceled();
            return getDBTableSpec(exec, resultSet.getMetaData());
        }
    }

    @Override
    public DBTableSpec getDBTableSpec(final ExecutionMonitor exec, final ResultSetMetaData metadata)
        throws CanceledExecutionException, SQLException {
        requireNonNull(exec, "exec");
        final int columnCount = requireNonNull(metadata, "metadata").getColumnCount();
        final DBColumn[] columns = new DBColumn[columnCount];
        final DBSQLDialect dialect = getSession().getDialect();
        for (int i = 0; i < columnCount; ++i) {
            final int index = i + 1;
            final String columnTypeName = metadata.getColumnTypeName(index);
            final String columnLabel = metadata.getColumnLabel(index);
            columns[i] = new DefaultDBColumn(dialect.getUnqualifiedColumnName(columnLabel),
                getSqlType(exec, metadata.getColumnType(index), columnTypeName), columnTypeName);
        }
        return new DefaultDBTableSpec(columns);
    }

    @Deprecated
    @Override
    public DBTableSpec getDBTableSpec(final ExecutionMonitor exec, final String schema, final String table)
        throws CanceledExecutionException, SQLException {
        return getDBTableSpec(exec, new DefaultDBTable(table, schema));
    }

    @Override
    public Optional<DBMetadata> getMetadata() {
        return Optional.ofNullable(m_metadata);
    }

    @Override
    public boolean isExistingTable(final ExecutionMonitor exec, final DBTable table)
        throws CanceledExecutionException, SQLException {
        final DBSession session = getSession();
        final SQLQuery ifExistsQuery = session.getDialect().dataManipulation().getTableExistsStatement(table);
        try (Connection con = session.getConnectionProvider().getConnection(exec);
                Statement statement = con.createStatement();
                ResultSet executeQuery = statement.executeQuery(ifExistsQuery.getQuery())) {
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    @Override
    public DBMetadata refreshMetadata(final ExecutionMonitor executionMonitor)
        throws SQLException, CanceledExecutionException {
        m_metadata = new DefaultDBMetadata(executionMonitor, this);
        return m_metadata;
    }

    /**
     * Gets database connection provider.
     *
     * @return the {@link ConnectionProvider}
     */
    protected ConnectionProvider getConnectionProvider() {
        return getSession().getConnectionProvider();
    }

    /**
     * Gets the {@link SQLType} object that identifies the column type, based on the column's {@linkplain Types SQL
     * type}, database-specific type name, or both.
     * <p>
     * This method is used by the default implementations of other methods in this class and can be overridden if not
     * all {@linkplain Types SQL type} returned by the database can be {@linkplain JDBCType#valueOf(int) simply turned
     * into} a {@link JDBCType} constant.
     * </p>
     *
     * @param exec the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @param columnType the {@linkplain Types SQL type} of the column.
     * @param columnTypeName the database-specific type name of the column.
     * @return an {@link SQLType} object that identifies the column type or {@link DBMetadataReader#FALLBACK_SQL_TYPE}
     * for all non-standard JDBC types.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if a database error occurs.
     */
    protected SQLType getSqlType(final ExecutionMonitor exec, final int columnType, final String columnTypeName)
        throws CanceledExecutionException, SQLException {
        try {
            final JDBCType sqlType = JDBCType.valueOf(columnType);
            return sqlType;
        } catch (IllegalArgumentException ex) {
            final DBType dbType = getSession().getDBType();
            LOGGER.infoWithFormat(
                "Non-standard JDBC SQL type found with id: %s and name: %s for DB type: %s. "
                + "Returning standard JDBC type OTHER.", columnType, columnTypeName, dbType.getName());
            return FALLBACK_SQL_TYPE;
        }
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
     * @deprecated use {@link #getTablesAndViews(ExecutionMonitor, DatabaseMetaData, String, String)} instead
     */
    @Deprecated
    protected List<DBColumnContainer> getTablesAndViews(final ExecutionMonitor exec, final Connection connection,
        final String catalog, final String schema) throws SQLException, CanceledExecutionException {
        final DatabaseMetaData dbMetaData = connection.getMetaData();
        return getTablesAndViews(exec, dbMetaData, catalog, schema);
    }

    /**
     * Gets the tables and views from the underlying database's catalog and schema.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param dbMetaData the {@link DatabaseMetaData}
     * @param catalog the database catalog name
     * @param schema the database schema name
     * @return the tables and views from the underlying database's catalog
     * @throws SQLException on database error
     * @throws CanceledExecutionException on client cancellation
     * @since 4.4
     */
    protected List<DBColumnContainer> getTablesAndViews(final ExecutionMonitor exec, final DatabaseMetaData dbMetaData,
        final String catalog, final String schema) throws SQLException, CanceledExecutionException {
        final List<DBColumnContainer> columnContainers = new ArrayList<>();
        final String schemaName = schema != null ? schema : catalog;
        //use the catalog name only if the schema name is also available if not the catalog is used as schema e.g. MySQL
        final String catalogName = catalog != null && schema != null ? catalog : null;

        final String tableTypesString = getSession().getAttributeValues().get(ATTRIBUTE_TABLE_TYPES);
        final String[] tableTypeArray;
        if (tableTypesString == null || tableTypesString.isBlank()) {
            tableTypeArray = new String[] {DATABASE_TABLE_TYPE, DATABASE_VIEW_TYPE};
        } else {
            tableTypeArray = Arrays.stream(tableTypesString.split(",")).map(s -> s.trim()).toArray(String[]::new);
        }

        try (ResultSet rsTables = dbMetaData.getTables(catalog, schema, "%", tableTypeArray)) {
            while (rsTables.next()) {
                exec.checkCanceled();
                final String tableName = rsTables.getString(TABLE_NAME_COLUMN);
                final String tableType = rsTables.getString(TABLE_TYPE_COLUMN);
                final DBColumnContainer container =
                    createColumnContainer(tableName, schemaName, catalogName, tableType);
                columnContainers.add(container);
            }
        }

        //sort alphabetically
        columnContainers.sort(new ColumnContainerComparator(tableTypeArray));
        return columnContainers;
    }

    /**
     * Creates the appropriate {@link DBColumnContainer} for the given information.
     *
     * @param containerName name of the column container
     * @param schemaName name of the schema
     * @param catalogName name of the catalog
     * @param tableType type name
     * @return {@link DBColumnContainer} with the specified information
     * @since 4.7
     */
    protected DBColumnContainer createColumnContainer(final String containerName, final String schemaName,
        final String catalogName, final String tableType) {
        final DefaultDBColumnContainer container;
        if (tableType != null && tableType.toUpperCase().contains("VIEW")) {
            container = new DefaultDBView(containerName, schemaName, catalogName, tableType);
        } else {
            container = new DefaultDBTable(containerName, schemaName, catalogName, tableType);
        }
        container.setMetadataReader(this);
        return container;
    }
}
