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
  /** The type of the column. */
  type: ColumnType;
}

export interface Table extends Insertable {
  /** The name of the table or view. */
  name: string;
  /** Whether this is a table or a view. */
  type: "TABLE" | "VIEW";
}

// API function signatures
export interface MetadataBrowserAPI {
  /**
   * Retrieves all available database catalogs.
   * @returns Promise that resolves to an array of catalog names, or null if the database doesn't support catalogs
   */
  getCatalogs(): Promise<string[] | null>;

  /**
   * Retrieves all available database schemas.
   * @param catalog - Catalog name (null for databases that don't support catalogs)
   * @returns Promise that resolves to an array of schema names
   */
  getSchemas(catalog: string | null): Promise<string[]>;

  /**
   * Retrieves all tables within a specific schema.
   * @param catalog - Catalog name (null for databases that don't support catalogs)
   * @param schema - The name of the schema to query
   * @returns Promise that resolves to an array of Table objects
   */
  getTables(catalog: string | null, schema: string): Promise<Table[]>;

  /**
   * Retrieves all columns for a specific table within a schema.
   * @param catalog - Catalog name (null for databases that don't support catalogs)
   * @param schema - The name of the schema containing the table
   * @param table - The name of the table to query
   * @returns Promise that resolves to an array of Column objects
   */
  getColumns(
    catalog: string | null,
    schema: string,
    table: string,
  ): Promise<Column[]>;
}
