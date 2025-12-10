/**
 * List of all database nodes and their corresponding dynamic import functions.
 * This is used to load the correct Vue component for each node type based on the nodeId.
 * The vite build splits these imports into separate chunks for optimization.
 */
export const DB_NODES_CONFIG = {
  "db-query": () => import("@/nodes/db-query/DBQueryDialog.vue"),
  "db-sql-executor": () =>
    import("@/nodes/sql-executor/DBSQLExecutorDialog.vue"),
  "db-query-reader": () =>
    import("@/nodes/db-query-reader/DBQueryReaderDialog.vue"),
  "db-looper": () => import("@/nodes/db-looper/DBLooperDialog.vue"),
  "db-row-manipulator": () =>
    import("@/nodes/db-row-manipulator/DBRowManipulatorDialog.vue"),
  "db-parameterized-query-reader": () =>
    import("@/nodes/db-parameterized-query-reader/DBParameterizedQueryReaderDialog.vue"),
} as const;

export type NodeId = keyof typeof DB_NODES_CONFIG;
