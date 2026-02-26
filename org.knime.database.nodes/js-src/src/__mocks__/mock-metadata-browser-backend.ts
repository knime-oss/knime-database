/* eslint-disable no-console */
/* eslint-disable camelcase */
import type {
  Column,
  DBBrowserTreeAPI,
  FetchAllTablesStatus,
  SuccessResult,
  Table,
} from "@/shared/db-browser-tree/base/backend";

const SLEEP_TIME_MS = 300;
const SLOW_RESPONSE_MULTIPLIER = 5;
const WITH_CATALOGS = true; // Toggle catalog support

// Cache for simulating backend behavior
const tablesCache = new Map<string, SuccessResult<Table[]>>();
const columnsCache = new Map<string, SuccessResult<Column[]>>();

const sleep = (times: number = 1) =>
  new Promise((resolve) => setTimeout(resolve, SLEEP_TIME_MS * times));

// Mock data - simplified for development
const mockCatalogs = ["PRODUCTION", "DEVELOPMENT"];
const mockSchemas = [
  "public",
  "sales",
  "empty_schema",
  "slow_schema",
  "schema_with_a_very_long_name_exceeding_normal_limits",
];

const mockTables: Record<string, Table[]> = {
  public: [
    {
      name: "users",
      type: "TABLE",
      insertionText: '"users"',
      containingSchema: "",
      containingCatalog: "",
    },
    {
      name: "orders",
      type: "TABLE",
      insertionText: '"orders"',
      containingSchema: "",
      containingCatalog: "",
    },
    {
      name: "error_table",
      type: "TABLE",
      insertionText: '"error_table"',
      containingSchema: "",
      containingCatalog: "",
    },
    {
      name: "user_view",
      type: "VIEW",
      insertionText: '"user_view"',
      containingSchema: "",
      containingCatalog: "",
    },
  ],
  sales: [
    {
      name: "customers",
      type: "TABLE",
      insertionText: "sales.customers",
      containingSchema: "sales",
      containingCatalog: "",
    },
    {
      name: "products",
      type: "TABLE",
      insertionText: "sales.products",
      containingSchema: "sales",
      containingCatalog: "",
    },
  ],
  empty_schema: [],
  slow_schema: [
    {
      name: "slow_table",
      type: "TABLE",
      insertionText: "slow_schema.slow_table",
      containingSchema: "slow_schema",
      containingCatalog: "",
    },
  ],
};

// Reusable column templates
const createColumn = (
  name: string,
  knimeType: string,
  sqlType: string,
  alias: string | null = null,
): Column => ({
  name,
  alias,
  type: { knimeTypeId: knimeType, sqlType },
  insertionText: `"${name}"`,
});

const commonColumns = {
  id: createColumn("id", "org.knime.core.data.IntValue", "INTEGER"),
  name: createColumn("name", "org.knime.core.data.StringValue", "VARCHAR(255)"),
  email: createColumn(
    "email",
    "org.knime.core.data.StringValue",
    "VARCHAR(255)",
  ),
  createdAt: createColumn(
    "timestamp",
    "org.knime.core.data.time.localdatetime.LocalDateTimeValue",
    "TIMESTAMP",
    "created_at", // alias
  ),
  price: createColumn(
    "price",
    "org.knime.core.data.DoubleValue",
    "DECIMAL(10,2)",
  ),
  longName: createColumn(
    "this_is_a_very_long_column_name_exceeding_normal_limits",
    "org.knime.core.data.StringValue",
    "VARCHAR(512)",
  ),
};

const mockColumns: Record<string, Column[]> = {
  // Standard tables
  users: [
    commonColumns.id,
    commonColumns.name,
    commonColumns.email,
    commonColumns.createdAt,
    commonColumns.longName,
  ],
  orders: [
    commonColumns.id,
    createColumn("customer_id", "org.knime.core.data.IntValue", "INTEGER"),
    commonColumns.price,
  ],
  customers: [commonColumns.id, commonColumns.name, commonColumns.email],
  products: [commonColumns.id, commonColumns.name, commonColumns.price],
  user_view: [commonColumns.id, commonColumns.name, commonColumns.email],
  slow_table: [commonColumns.id, commonColumns.name],
  // error_table will be handled in getColumns method
};

export default {
  async getCatalogs(forceReload) {
    console.log("Mock getCatalogs called with:", { forceReload });
    await sleep();
    return {
      data: WITH_CATALOGS ? mockCatalogs : null,
      fetchedAt: new Date().getTime(),
      errorMessage: null,
      errorDetail: null,
    };
  },

  async getSchemas(_catalog, forceReload) {
    console.log("Mock getSchemas called with:", { _catalog, forceReload });
    await sleep();
    return {
      data: mockSchemas,
      fetchedAt: new Date().getTime(),
      errorMessage: null,
      errorDetail: null,
    };
  },

  async getTables(_catalog, schema, forceReload) {
    console.log("Mock getTables called with:", {
      _catalog,
      schema,
      forceReload,
    });
    await sleep();

    const cacheKey = `${_catalog || "null"}_${schema}`;
    const now = new Date();

    // Check cache
    if (!forceReload && tablesCache.has(cacheKey)) {
      return tablesCache.get(cacheKey)!;
    }

    // Simulate slow network for slow_schema
    if (schema === "slow_schema") {
      await sleep(SLOW_RESPONSE_MULTIPLIER);
    }

    const tables = mockTables[schema as keyof typeof mockTables] || [];
    const result: SuccessResult<Table[]> = {
      data: tables,
      fetchedAt: now.getTime(),
      errorMessage: null,
      errorDetail: null,
    };

    tablesCache.set(cacheKey, result);
    return result;
  },

  async getColumns(_catalog, schema, table, forceReload) {
    console.log("Mock getColumns called with:", {
      _catalog,
      schema,
      table,
      forceReload,
    });
    await sleep();

    const cacheKey = `${_catalog || "null"}_${schema}_${table}`;
    const now = new Date();

    // Check cache
    if (!forceReload && columnsCache.has(cacheKey)) {
      return columnsCache.get(cacheKey)!;
    }

    // Edge case: simulate error table
    if (table === "error_table") {
      return {
        data: null,
        fetchedAt: null,
        errorMessage: `Access denied to table "${table}"`,
        errorDetail: "You do not have the necessary permissions.",
      };
    }

    // Edge case: simulate slow table
    if (table === "slow_table") {
      await sleep(SLOW_RESPONSE_MULTIPLIER);
    }

    const columns = mockColumns[table as keyof typeof mockColumns];
    if (!columns) {
      return {
        data: null,
        fetchedAt: null,
        errorMessage: `Table "${table}" not found`,
        errorDetail: "No columns available for the specified table.",
      };
    }

    const result: SuccessResult<Column[]> = {
      data: columns,
      fetchedAt: now.getTime(),
      errorMessage: null,
      errorDetail: null,
    };

    columnsCache.set(cacheKey, result);
    return result;
  },

  startFetchAllTables() {
    throw new Error("Not implemented");
  },
  pollFetchAllTables(): Promise<FetchAllTablesStatus> {
    throw new Error("Not implemented");
  },
  stopFetchAllTables() {
    throw new Error("Not implemented");
  },
} satisfies DBBrowserTreeAPI;
