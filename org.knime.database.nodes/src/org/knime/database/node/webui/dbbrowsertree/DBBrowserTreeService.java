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
package org.knime.database.node.webui.dbbrowsertree;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.knime.core.data.DataType;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBObject;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.node.webui.sql.SQLEditorDialogUtils;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.ExternalDataColumnSpec;
import org.knime.datatype.mapping.ExternalDataTableSpec;

/**
 * Implementation of the {@link DBBrowserTreeAPI} interface using a {@link DBSession} to retrieve the metadata and a
 * type mapping configuration to map external types to KNIME types.
 * <p>
 * Important notes:
 * <ul>
 * <li>The column types are resolved with the type mapping configuration whenever columns are fetched. If the type
 * mapping changes the frontend must re-fetch the columns to show the new types. This service does not handle this
 * logic.</li>
 * <li>Cancellation of operations is currently not supported.</li>
 * </ul>
 *
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
public final class DBBrowserTreeService implements DBBrowserTreeAPI {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBBrowserTreeService.class);

    private final DBSession m_session;

    private final Supplier<DataTypeMappingConfiguration<SQLType>> m_typeMappingSupplier;

    private volatile FetchAllTablesJob m_fetchAllTablesJob;

    /**
     * Constructor.
     *
     * @param session the session to use
     * @param typeMappingSupplier a supplier for the type mapping configuration. The supplier is called whenever column
     *            types are resolved.
     */
    public DBBrowserTreeService( //
        final DBSession session, //
        final Supplier<DataTypeMappingConfiguration<SQLType>> typeMappingSupplier //
    ) {
        m_session = session;
        m_typeMappingSupplier = typeMappingSupplier;
    }

    /**
     * Constructor using the type mapping configuration from the given DBPortObject. Only call this constructor when
     * previously checking the existence of a db session via {@link DBPortObject#isSessionExists()}!
     *
     * @param dbPort the connected input DBPortObject
     */
    public DBBrowserTreeService(final DBPortObject dbPort) {
        this(dbPort.getDBSession(), () -> SQLEditorDialogUtils.getExternalToKnimeMapping(dbPort));
    }

    private DataTypeMappingConfiguration<SQLType> getExternalToKnimeTypeMapping() {
        return m_typeMappingSupplier.get();
    }

    private DBMetadataReader getMetadataReader() {
        return m_session.getAgent(DBMetadataReader.class);
    }

    private DBMetadata getMetadata(final DBMetadataReader metadataReader, final boolean refresh)
        throws SQLException, CanceledExecutionException {
        var metadata = metadataReader.getMetadata();
        if (metadata.isPresent() && !refresh) {
            return metadata.get();
        } else {
            return metadataReader.refreshMetadata(monitor());
        }
    }

    private DBSQLDialect getSQLDialect() {
        return m_session.getDialect();
    }

    // ================================================================================================================
    //                                                           UTILS
    // ================================================================================================================

    /** Create a new, non-cancelable execution monitor. */
    private static ExecutionMonitor monitor() {
        return new ExecutionMonitor();
    }

    /** Utility method to create a stream from an iterable. */
    private static <T> Stream<T> stream(final Iterable<T> iterable) {
        return StreamSupport.stream(iterable.spliterator(), false);
    }

    private static <T extends DBObject> T getDBObjectByName(final String objectTypeName, final Iterable<T> object,
        final String name) throws DBMetadataBrowserException {
        return stream(object) //
            .filter(s -> s.getName().equals(name)) //
            .findFirst() //
            .orElseThrow(
                () -> new DBMetadataBrowserException("Could not find " + objectTypeName + " with name '" + name + "'"));
    }

    private static class DBMetadataBrowserException extends Exception {
        private static final long serialVersionUID = 1L;

        DBMetadataBrowserException(final String message) {
            super(message);
        }
    }

    private interface ThrowingSupplier<T> {
        T get() throws SQLException, CanceledExecutionException, InvalidSettingsException, DBMetadataBrowserException;
    }

    /** Executes the given supplier and handles exceptions, converting them to error Results. */
    private static <T> Result<T> executeWithHandling(final String contextDesc,
        final ThrowingSupplier<Result<T>> supplier) {
        try {
            return supplier.get();
        } catch (CanceledExecutionException ex) {
            // Note: this should never happen because we do not cancel the execution monitor
            LOGGER.error("Operation was cancelled unexpectedly: " + contextDesc, ex);
            return Result.ofError("Operation was cancelled.", "This is an unexpected error.");
        } catch (SQLException | InvalidSettingsException | DBMetadataBrowserException ex) {
            LOGGER.error(contextDesc + " failed: " + ex.getMessage(), ex);
            return Result.ofError(contextDesc + " failed.", ex.getMessage());
        }
    }

    // ================================================================================================================
    //                                                           CATALOGS
    // ================================================================================================================

    @Override
    public Result<List<String>> getCatalogs(final boolean forceReload) {
        return executeWithHandling("Loading DB catalogs", () -> {
            var metadataReader = getMetadataReader();

            if (metadataReader.supportsCatalogs()) {
                var metadata = getMetadata(metadataReader, forceReload);
                var catalogs = metadata.getCatalogs();
                return Result.ofData( //
                    stream(catalogs).map(c -> c.getName()).toList(), //
                    metadata.getTimestamp().getTime() //
                );
            } else {
                return Result.ofData(null, 0L);
            }
        });
    }

    // ================================================================================================================
    //                                                           SHEMAS
    // ================================================================================================================

    /** Loads the schemas either from the catalog or directly from the metadata if catalogs are not supported. */
    private Pair<Iterable<DBSchema>, Long> getSchemasObjects(final String catalog, final boolean forceReload)
        throws CanceledExecutionException, SQLException, DBMetadataBrowserException {
        var metadataReader = getMetadataReader();

        if (metadataReader.supportsCatalogs()) {

            // Get the catalog first (do not force reload here because forceReload is only relevant for the schemas)
            var metadata = getMetadata(metadataReader, false);
            var catalogObj = getDBObjectByName("catalog", metadata.getCatalogs(), catalog);

            // Load the schemas from the catalog
            Iterable<DBSchema> schemas;
            if (catalogObj.childrenFetchedAlready() && !forceReload) {
                schemas = catalogObj.getSchemas();
            } else {
                schemas = catalogObj.fetchChildren(monitor());
            }
            return Pair.create(schemas, catalogObj.getFetchTime().toEpochMilli());

        } else {
            // Database does not support catalogs, load the schemas from the metadata directly
            var metadata = getMetadata(metadataReader, forceReload);
            return Pair.create(metadata.getSchemas(), metadata.getTimestamp().getTime());
        }
    }

    @Override
    public Result<List<String>> getSchemas(final String catalog, final boolean forceReload) {
        var contextMessage = "Loading schemas" + (catalog != null ? " of catalog " + catalog : "");
        return executeWithHandling(contextMessage, () -> {
            var schemasAndTimestamp = getSchemasObjects(catalog, forceReload);
            var schemas = schemasAndTimestamp.getFirst();
            var fetchTime = schemasAndTimestamp.getSecond();

            var schemaNames = stream(schemas) //
                .map(s -> s.getName()) //
                .toList();

            return Result.ofData(schemaNames, fetchTime);

        });
    }

    // ================================================================================================================
    //                                                           TABLES
    // ================================================================================================================

    /** Loads the schema object for the given catalog/schema name. */
    private DBSchema getSchemaByName(final String catalog, final String schema)
        throws CanceledExecutionException, SQLException, DBMetadataBrowserException {
        var schemaObjs = getSchemasObjects(catalog, false).getFirst();
        return getDBObjectByName("schema", schemaObjs, schema);
    }

    /** Loads the column containers (tables/views) for the given schema. */
    private Iterable<DBColumnContainer> getColumnContainers(final DBSchema schemaObj, final boolean forceReload)
        throws CanceledExecutionException, SQLException {
        if (!schemaObj.childrenFetchedAlready() || forceReload) {
            schemaObj.fetchChildren(monitor());
        }
        return schemaObj.getColumnContainers();
    }

    @Override
    public Result<List<Table>> getTables(final String catalog, final String schema, final boolean includeViews,
        final boolean forceReload) {
        return executeWithHandling("Loading tables of " + schema, () -> {
            var schemaObj = getSchemaByName(catalog, schema);
            var tables = getColumnContainers(schemaObj, forceReload);
            var timestamp = schemaObj.getFetchTime().toEpochMilli();

            var tableList = new ArrayList<Table>();
            for (DBColumnContainer tableContainer : tables) {
                var table = toTable(tableContainer);
                if (!includeViews && table.type() == TableType.VIEW) {
                    continue;
                }
                tableList.add(table);
            }
            return Result.ofData(tableList, timestamp);
        });
    }

    // ================================================================================================================
    //                                                           COLUMNS
    // ================================================================================================================

    /** Loads the column container (table/view) for the given catalog/schema/table name. */
    private DBColumnContainer getColumnContainerByName(final String catalog, final String schema, final String table)
        throws CanceledExecutionException, SQLException, DBMetadataBrowserException {
        var schemaObj = getSchemaByName(catalog, schema);
        var columnContainers = getColumnContainers(schemaObj, false);
        return getDBObjectByName("table or view", columnContainers, table);
    }

    @Override
    public Result<List<Column>> getColumns(final String catalog, final String schema, final String table,
        final boolean forceReload) {
        return executeWithHandling("Loading columns of " + table, () -> {
            var tableObj = getColumnContainerByName(catalog, schema, table);

            Iterable<Pair<DBColumn, DataType>> columnsAndTypes;

            var typeMapping = getExternalToKnimeTypeMapping();
            if (!tableObj.childrenFetchedAlready() || forceReload) {
                columnsAndTypes = tableObj.fetchColumns(monitor(), typeMapping);
            } else {
                var columns = tableObj.getStoredColumns();
                columnsAndTypes = addTypesToColumns(table, columns, typeMapping);
            }
            var timestamp = tableObj.getFetchTime().toEpochMilli();

            var columnList = stream(columnsAndTypes).map(this::toColumn).toList();
            return Result.ofData(columnList, timestamp);
        });
    }

    /** Adds data types to the given columns using the given type mapping configuration. */
    private static List<Pair<DBColumn, DataType>> addTypesToColumns(final String tableName,
        final Iterable<DBColumn> columns, final DataTypeMappingConfiguration<SQLType> typeMapping)
        throws InvalidSettingsException {

        var columnList = columns instanceof List ? (List<DBColumn>)columns : stream(columns).toList();

        // Create an external data table spec for all columns
        var externalDataColumnSpecs = columnList.stream() //
            .map(dbColumn -> new ExternalDataColumnSpec<>(dbColumn.getName(), dbColumn.getColumnType())) //
            .toList();
        var dataTableSpec = new ExternalDataTableSpec<SQLType>(externalDataColumnSpecs);

        // Apply the type mapping
        var productionPaths = typeMapping.getProductionPathsFor(dataTableSpec);
        if (productionPaths == null || productionPaths.length != externalDataColumnSpecs.size()) {
            throw new InvalidSettingsException(
                "Could not find type mapping for all columns of table '" + tableName + "'");
        }

        // Combine columns and types
        return IntStream.range(0, columnList.size()) //
            .mapToObj(i -> Pair.create( //
                columnList.get(i), // dbColumn
                productionPaths[i].getConverterFactory().getDestinationType() // dataType
            )) //
            .toList();
    }

    // ================================================================================================================
    //                                                           FETCH ALL TABLES
    // ================================================================================================================

    @Override
    public Result<Long> startFetchAllTables(final boolean includeViews) {
        if (m_fetchAllTablesJob != null) {
            throw new IllegalStateException(
                "A fetch-all-tables operation is already active. Call stopFetchAllTables() first.");
        }
        var schemasResult = gatherSchemas();
        if (schemasResult.errorMessage() != null) {
            return Result.ofError(schemasResult.errorMessage(), schemasResult.errorDetail());
        }
        var schemas = schemasResult.data();
        m_fetchAllTablesJob =
            new FetchAllTablesJob(schemas, (catalog, schema) -> getTables(catalog, schema, includeViews, false));
        return Result.ofData((long)schemas.size(), schemasResult.fetchedAt());
    }

    private Result<List<Pair<String, String>>> gatherSchemas() {
        /**
         * We want to get the currently already fetched schemas.
         */
        final var forceReload = false;
        var catalogs = getCatalogs(forceReload);
        if (catalogs.errorMessage() != null) {
            return Result.ofError(catalogs.errorMessage(), catalogs.errorDetail());
        }
        if (catalogs.data() == null) {
            // catalogs not supported -- fetch schemas directly
            var schemas = getSchemas(null, forceReload);
            if (schemas.errorMessage() != null) {
                return Result.ofError(schemas.errorMessage(), schemas.errorDetail());
            }
            var pairs = schemas.data().stream().map(s -> Pair.create((String)null, s)).toList();
            return Result.ofData(pairs, schemas.fetchedAt());
        }
        var allSchemas = new ArrayList<Pair<String, String>>();
        for (var catalog : catalogs.data()) {
            var schemas = getSchemas(catalog, forceReload);
            if (schemas.errorMessage() != null) {
                return Result.ofError(schemas.errorMessage(), schemas.errorDetail());
            }
            schemas.data().stream().map(s -> Pair.create(catalog, s)).forEach(allSchemas::add);
        }
        return Result.ofData(allSchemas, catalogs.fetchedAt());
    }

    @Override
    public FetchAllTablesStatus pollFetchAllTables() {
        if (m_fetchAllTablesJob == null) {
            return new FetchAllTablesStatus(0, null);
        }
        return m_fetchAllTablesJob.pollFetchAllTables();
    }

    @Override
    public void stopFetchAllTables() {
        if (m_fetchAllTablesJob != null) {
            m_fetchAllTablesJob.cancel();
        }
        m_fetchAllTablesJob = null;
    }

    // ================================================================================================================
    //                                                           CONVERTING DBOBJECTS
    // ================================================================================================================

    /** Converts a {@link DBColumnContainer} to a {@link Table} object. */
    private Table toTable(final DBColumnContainer container) throws DBMetadataBrowserException {
        return new Table( //
            container.getName(), //
            container.getSchemaName(), //
            container.getCatalogName(), //
            toTableType(container), //
            getInsertionText(container) //
        );
    }

    /** Converts a {@link DBColumn} to a {@link Column} object. */
    private Column toColumn(final Pair<DBColumn, DataType> columnAndType) {
        var dbColumn = columnAndType.getFirst();
        var dataType = columnAndType.getSecond();
        return new Column( //
            dbColumn.getName(), //
            dbColumn.getAlias().orElse(null), //
            new ColumnType( //
                dataType.getPreferredValueClass().getName(), // knimeTypeId
                dbColumn.getColumnType().getName() // sqlType
            ), //
            getInsertionText(dbColumn) //
        );
    }

    /** Find the {@link TableType} from the container's type name. */
    private static TableType toTableType(final DBColumnContainer container) throws DBMetadataBrowserException {
        var typeNameOpt = container.getTypeName();
        if (typeNameOpt.isPresent()) {
            var typeName = typeNameOpt.get();
            switch (typeName) {
                case "TABLE":
                    return TableType.TABLE;
                case "VIEW":
                    return TableType.VIEW;
                default:
                    throw new DBMetadataBrowserException(
                        "Unknown type name '" + typeName + "' for '" + container.getName() + "'");
            }
        }
        throw new DBMetadataBrowserException("Type name is not available for '" + container.getName() + "'");
    }

    /** Get the insertion text for the given DBColumnContainer. */
    private String getInsertionText(final DBSchemaObject dbSchemaObj) {
        return getSQLDialect().createFullName(dbSchemaObj);
    }

    /** Get the insertion text for the given DBColumn. */
    private String getInsertionText(final DBColumn dbColumn) {
        var dialect = getSQLDialect();

        var alias = dbColumn.getAlias();
        if (alias.isPresent()) {
            return dialect.asColumn(dialect.delimit(dbColumn.getName()), alias.get());
        } else {
            return dialect.delimit(dbColumn.getName());
        }
    }

}
