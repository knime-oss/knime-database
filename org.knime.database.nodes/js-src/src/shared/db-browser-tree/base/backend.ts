export interface ColumnType {
  /**
   * The id of the KNIME type that is used for this column.
   * Used for rendering the correct type icon.
   */
  // One of the values in ID_TO_ICON_MAP
  knimeTypeId: string;
  /** The original type of the database column as used in the DB itself. */
  sqlType: string;
}

// NOTE: This is not applicable if the browser is used outside of the SQL Editor context.
// For other usages this should be generalized to hold specific information needed if an item is selected.
export interface Insertable {
  /** Text that is inserted into the editor. Depends on the SQL dialect. */
  insertionText: string;
}

export interface Column extends Insertable {
  /** The name of the column. */
  name: string;
  /** Optional alias for the column that should be used instead of the name. */
  alias: string | null;
  /** The type of the column. */
  type: ColumnType;
}

export interface Table extends Insertable {
  /** The name of the table or view. */
  name: string;
  /** The name of the schema the table is contained in or "" if none */
  containingSchema: string;
  /** The name of the catalog the table is contained in or "" if none */
  containingCatalog: string;
  /** Whether this is a table or a view. */
  type: "TABLE" | "VIEW";
}

export type SuccessResult<T> = {
  /** The data payload */
  data: T;
  /** Epoch timestamp when this data was fetched from the database */
  fetchedAt: number;

  errorMessage: null;
  errorDetail: null;
};

export type ErrorResult = {
  /** Error message if the request failed */
  errorMessage: string;
  /** Detailed error information */
  errorDetail: string | null;

  data: null;
  fetchedAt: null;
};

export type Result<T> = SuccessResult<T> | ErrorResult;

// API function signatures
export interface DBBrowserTreeAPI {
  /**
   * Retrieves all available database catalogs.
   * @returns Promise that resolves to an array of catalog names, or null if the database doesn't support catalogs
   */
  getCatalogs(forceReload: boolean): Promise<Result<string[] | null>>;

  /**
   * Retrieves all available database schemas.
   * @param catalog - Catalog name (null for databases that don't support catalogs)
   * @returns Promise that resolves to an array of schema names
   */
  getSchemas(
    catalog: string | null,
    forceReload: boolean,
  ): Promise<Result<string[]>>;

  /**
   * Retrieves all tables within a specific schema.
   * @param catalog - Catalog name (null for databases that don't support catalogs)
   * @param schema - The name of the schema to query
   * @param includeViews - If true, views are included in the result.
   *       A view is a table with type "VIEW"
   * @param forceReload - If true, bypasses cache and fetches fresh data from database
   * @returns Promise that resolves to TablesResult containing tables and fetch timestamp
   */
  getTables(
    catalog: string | null,
    schema: string,
    includeViews: boolean,
    forceReload: boolean,
  ): Promise<Result<Table[]>>;

  /**
   * Retrieves all columns for a specific table within a schema.
   * @param catalog - Catalog name (null for databases that don't support catalogs)
   * @param schema - The name of the schema containing the table
   * @param table - The name of the table to query
   * @param forceReload - If true, bypasses cache and fetches fresh data from database
   * @returns Promise that resolves to ColumnsResult containing columns and fetch timestamp
   */
  getColumns(
    catalog: string | null,
    schema: string,
    table: string,
    forceReload: boolean,
  ): Promise<Result<Column[]>>;
}
