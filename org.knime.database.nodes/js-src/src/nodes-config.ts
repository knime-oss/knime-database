/**
 * List of all database nodes and their corresponding dynamic import functions.
 * This is used to load the correct Vue component for each node type based on the nodeId.
 * The vite build splits these imports into separate chunks for optimization.
 */
export const DB_NODES_CONFIG = {
  "db-query": () => import("@/nodes/db-query/DBQueryDialog.vue"),
} as const;

export type NodeId = keyof typeof DB_NODES_CONFIG;
