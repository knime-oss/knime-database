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
 *
 * History
 *   Oct 21, 2025 (benjaminwilhelm): created
 */
package org.knime.database.node.webui.dbbrowsertree;

import java.util.List;

import org.knime.core.data.DataType;

/**
 * Service definition of the DB Metadata Browser. The methods defined here are intended to be called from the
 * DBMetadataBrowser frontend component. To ensure consistency with the frontend component, any changes to this
 * interface should be reflected in frontend backend.ts file.
 *
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
public interface DBBrowserTreeAPI {

    /**
     * Retrieves all available database catalogs.
     *
     * @param forceReload if true, bypasses cache and fetches fresh data from database
     * @return a {@link Result} of an array of catalog names, or null if the database doesn't support catalogs
     */
    Result<List<String>> getCatalogs(boolean forceReload);

    /**
     * Retrieves the available database schemas for the catalog or for the database.
     *
     * @param catalog name of the catalog or <code>null</code> for databases that don't support catalogs
     * @param forceReload if true, bypasses cache and fetches fresh data from database
     * @return a {@link Result} of an array of schema names
     */
    Result<List<String>> getSchemas(String catalog, boolean forceReload);

    /**
     * Retrieves all available tables and views for the given catalog and schema.
     *
     * @param catalog name of the catalog or <code>null</code> for databases that don't support catalogs
     * @param schema name of the schema
     * @param includeViews if true, views are included in the result. A view is a table with {@link TableType#VIEW}
     *            type.
     * @param forceReload if true, bypasses cache and fetches fresh data from database
     * @return a {@link Result} of an array of {@link Table}s
     */
    Result<List<Table>> getTables(String catalog, String schema, boolean includeViews, boolean forceReload);

    /**
     * Retrieves all available columns for the given catalog, schema and table.
     *
     * @param catalog name of the catalog or <code>null</code> for databases that don't support catalogs
     * @param schema name of the schema
     * @param table name of the table
     * @param forceReload if true, bypasses cache and fetches fresh data from database
     * @return a {@link Result} of an array of {@link Column}s
     */
    Result<List<Column>> getColumns(String catalog, String schema, String table, boolean forceReload);

    /**
     * Starts a background fetch of all tables across all schemas. Progress can be monitored via
     * {@link #pollFetchAllTables()}.
     *
     * @param includeViews if true, views are included alongside tables
     * @return the total number of schemas to be processed, or an error if the schema list could not be loaded
     */
    Result<Long> startFetchAllTables(boolean includeViews);

    /**
     * Returns the current status of the background fetch started by {@link #startFetchAllTables(boolean)}.
     *
     * @return the current {@link FetchAllTablesStatus}
     */
    FetchAllTablesStatus pollFetchAllTables();

    /**
     * Cancels any running fetch-all-tables operation and discards its result. Safe to call when no operation is active.
     */
    void stopFetchAllTables();

    /**
     * Status of the fetch-all-tables background operation.
     *
     * @param processedSchemaCount number of schemas whose tables have been fetched so far
     * @param schemas the per-schema table lists once all schemas are processed, or {@code null} while in progress
     */
    record FetchAllTablesStatus(int processedSchemaCount, Result<List<SchemaWithTables>> schemas) {

        /** @return {@code true} if all schemas have been processed and the full table list is available */
        public boolean isDone() {
            return schemas != null;
        }
    }

    /**
     * A schema together with all its tables.
     *
     * @param schema name of the schema
     * @param catalog name of the catalog the schema is contained in, or {@code null} if the database does not support
     *            catalogs
     * @param tables the tables and views in this schema
     * @param fetchedAt timestamp when the tables of this schema were fetched from the database in milliseconds since
     *            epoch
     */
    record SchemaWithTables(String schema, String catalog, List<Table> tables, Long fetchedAt) {
    }

    /**
     * Generic result wrapper for DB metadata browser API calls. It contains either the requested data or error
     * information.
     *
     * @param <T> type of the data
     * @param data the requested data or <code>null</code> in case of an error
     * @param fetchedAt timestamp when the data was fetched from the database in milliseconds since epoch or
     *            <code>null</code> in case of an error. Note that this is not the current time because the data might
     *            come from a cache in the backend and was not re-fetched from the database.
     * @param errorMessage error message or <code>null</code> if the call was successful
     * @param errorDetail detailed error message or <code>null</code> if the call was successful
     */
    record Result<T>(T data, Long fetchedAt, String errorMessage, String errorDetail) {

        /**
         * Creates a successful Result containing the given data and timestamp.
         *
         * @param <T> type of the data
         * @param data the requested data
         * @param timestamp timestamp when the data was fetched from the database in milliseconds since epoch
         * @return a successful Result
         */
        public static <T> Result<T> ofData(final T data, final Long timestamp) {
            return new Result<>(data, timestamp, null, null);
        }

        /**
         * Creates an error Result containing the given error message and detail.
         *
         * @param <T> type of the data
         * @param error error message
         * @param detail detailed error message
         * @return an error Result
         */
        public static <T> Result<T> ofError(final String error, final String detail) {
            return new Result<>(null, null, error, detail);
        }
    }

    /** Type of a database table. */
    enum TableType {
            /** A regular database table. */
            TABLE,
            /** A database view. */
            VIEW
    }

    /**
     * Representation of a database table.
     *
     * @param name name of the table
     * @param containingSchema the name of the schema the table is contained in or "" if none
     * @param containingCatalog the name of the catalog the table is contained in or "" if none
     * @param type type of the table
     * @param insertionText text to be used for inserting the table in a query editor
     */
    record Table(String name, String containingSchema, String containingCatalog, TableType type, String insertionText) {
    }

    /**
     * Representation of a column type.
     *
     * @param knimeTypeId the id of the KNIME {@link DataType} that this column maps to (to show the correct DataType
     *            icon)
     * @param sqlType SQL type name of the column
     */
    record ColumnType(String knimeTypeId, String sqlType) {
    }

    /**
     * Representation of a database column.
     *
     * @param name name of the column
     * @param alias optional alias for the column that should be used instead of the name.
     * @param type type of the column
     * @param insertionText text to be used for inserting the column in a query editor
     */
    record Column(String name, String alias, ColumnType type, String insertionText) {
    }

    /**
     * Creates a DBMetadataBrowserAPI implementation that always returns the given error.
     *
     * @param errorMessage the {@link Result#errorMessage() error message}
     * @param errorDetail the {@link Result#errorDetail() error detail}
     * @return a DBMetadataBrowserAPI implementation that always returns the given error
     */
    static DBBrowserTreeAPI withStaticError(final String errorMessage, final String errorDetail) {
        return new DBBrowserTreeAPI() {

            @Override
            public Result<List<String>> getCatalogs(final boolean forceReload) {
                return Result.ofError(errorMessage, errorDetail);
            }

            @Override
            public Result<List<String>> getSchemas(final String catalog, final boolean forceReload) {
                return Result.ofError(errorMessage, errorDetail);
            }

            @Override
            public Result<List<Table>> getTables(final String catalog, final String schema, final boolean includeViews,
                final boolean forceReload) {
                return Result.ofError(errorMessage, errorDetail);
            }

            @Override
            public Result<List<Column>> getColumns(final String catalog, final String schema, final String table,
                final boolean forceReload) {
                return Result.ofError(errorMessage, errorDetail);
            }

            @Override
            public Result<Long> startFetchAllTables(final boolean includeViews) {
                return Result.ofError(errorMessage, errorDetail);
            }

            @Override
            public FetchAllTablesStatus pollFetchAllTables() {
                return new FetchAllTablesStatus(0, null);
            }

            @Override
            public void stopFetchAllTables() {
                // no-op: no session available
            }
        };
    }
}
