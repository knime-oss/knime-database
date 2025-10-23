<script setup lang="ts">
import { type Component, markRaw, onMounted, reactive, ref } from "vue";

import { SkeletonItem } from "@knime/components";
import DBSchemaIcon from "@knime/styles/img/icons/db-schema.svg";
import DBTableViewIcon from "@knime/styles/img/icons/db-table-view.svg";
import DBTableIcon from "@knime/styles/img/icons/db-table.svg";
import DBIcon from "@knime/styles/img/icons/db.svg";
import FolderIcon from "@knime/styles/img/icons/folder.svg";
import {
  type BaseTreeNode,
  type LoadDataFunc,
  type NodeKey,
  Tree,
} from "@knime/virtual-tree";

import DBBrowserErrorNode from "./DBBrowserErrorNode.vue";
import DBBrowserNode, { type DBTreeNodeOptions } from "./DBBrowserNode.vue";
import type { DBBrowserTreeAPI, ErrorResult, Result, Table } from "./backend";
import { loadingState, supportsCatalogs, treeNodes } from "./store";

// Time to wait before firing single-click event on table nodes
// to distinguish from double-click
const TABLE_SINGLE_CLICK_DELAY = 250; // ms

type ErrorNode = DBTreeNodeOptions & {
  hasChildren: false;
};

type SchemaNode = DBTreeNodeOptions & {
  catalogName: string | null;
};

type TableNode = DBTreeNodeOptions & {
  insertionText: string;
  catalogName: string | null;
  schemaName: string;
};

type ColumnNode = DBTreeNodeOptions & {
  insertionText: string;
};

const { backend } = defineProps<{
  backend: DBBrowserTreeAPI;
}>();

const emit = defineEmits<{
  (e: "element-dblclick", args: { insertionText: string }): void;
  (
    e: "loading-error",
    args: { errorMessage: string; errorDetail: string | null },
  ): void;
}>();

const treeRef = ref<InstanceType<typeof Tree>>();

// ================================== TIMESTAMP MANAGEMENT ==================================

// Store timestamps for nodes that have been loaded
const nodeTimestamps = reactive(new Map<string, number>());

/**
 * If true, the next load of the node should use forceReload.
 * Use getAndResetForceReload to access it once.
 */
const forceReload = ref(false);
/** Get the current value of forceReload and reset it to false */
const getAndResetForceReload = () => {
  const force = forceReload.value;
  forceReload.value = false; // reset
  return force;
};

const clearNodesAndTimestamps = (node: BaseTreeNode) => {
  // Note: we do not clear the expanded state of the node itself,
  // only its children to not collapse the node that was just reloaded
  node.children.forEach((child) => {
    // Recursively clear child's children
    clearNodesAndTimestamps(child);

    // Collapse child if expanded
    treeRef.value?.toggleExpand(child.key, false);
  });

  nodeTimestamps.delete(node.key as string);
  treeRef.value?.clearChildren(node.key);
};

/** Trigger a forceReload of the given node */
const reloadNode = (node: BaseTreeNode) => {
  clearNodesAndTimestamps(node);
  forceReload.value = true;
  treeRef.value?.loadChildren(node.key);
};

/**
 * Retry loading the children of a node after an initial load has failed
 * and is currently showing the error node
 */
const retryLoadChildren = (key: NodeKey | undefined) => {
  if (typeof key === "undefined") {
    // TODO the root is an error node - reload everything
  } else {
    // Clear error node and try loading children again
    treeRef.value?.clearChildren(key);
    treeRef.value?.loadChildren(key);
  }
};

// ================================== DYNAMIC LOADING ==================================

const isError = <T,>(result: Result<T>): result is ErrorResult => {
  return result.errorMessage !== null;
};

let nextErrorKey = 0;
const createErrorNode = (): ErrorNode => ({
  nodeKey: nextErrorKey++,
  name: "Fetching data failed",
  hasChildren: false,
  customSlot: "error-node",
});

const emitError = (errorResult: ErrorResult) =>
  emit("loading-error", {
    errorMessage: errorResult.errorMessage,
    errorDetail: errorResult.errorDetail,
  });

const resultToChildrenAndTimestamp = <T, R>(
  result: Result<T>,
  dataToNodes: (data: T) => R[],
) => {
  if (isError(result)) {
    emitError(result);
    return { children: [createErrorNode()], timestamp: null };
  }
  return { children: dataToNodes(result.data), timestamp: result.fetchedAt };
};

/**
 * Called when a catalog node is expanded to load its schemas or initially if there
 * are no catalogs. Returns the schema nodes.
 */
const getSchemaNodes = async (catalog: string | null) =>
  resultToChildrenAndTimestamp(
    await backend.getSchemas(catalog, getAndResetForceReload()),
    (schemas) =>
      schemas.map(
        (schema): SchemaNode => ({
          catalogName: catalog,
          nodeKey: `${catalog ?? ""}_${schema}`,
          name: schema,
          hasChildren: true,
          icon: markRaw(DBSchemaIcon),
          customSlot: "catalog-schema-node",
        }),
      ),
  );

/** Called when a schema node is expanded to load its tables. Returns the table nodes.  */
const getTableNodes = async (catalog: string | null, schema: string) =>
  resultToChildrenAndTimestamp(
    await backend.getTables(catalog, schema, getAndResetForceReload()),
    (tablesAndViews) => {
      // Separate tables and views
      const tables = tablesAndViews.filter((t) => t.type === "TABLE");
      const views = tablesAndViews.filter((t) => t.type === "VIEW");

      // A function to map the individual tables to tree nodes
      const childNode =
        (icon: Component) =>
        (table: Table): TableNode => ({
          catalogName: catalog,
          schemaName: schema,
          nodeKey: `${catalog ?? ""}_${schema}_table_${table.name}`,
          name: table.name,
          icon,
          hasChildren: true,
          customSlot: "table-node",
          insertionText: table.insertionText,
        });

      // A node with all tables as children
      const tablesNode = {
        nodeKey: `${catalog ?? ""}_${schema}_tables`,
        name: "Table",
        hasChildren: true,
        icon: markRaw(FolderIcon),
        children: tables.map(childNode(markRaw(DBTableIcon))),
      };

      // A node with all views as children
      const viewsNode = {
        nodeKey: `${catalog ?? ""}_${schema}_views`,
        name: "View",
        hasChildren: true,
        icon: markRaw(FolderIcon),
        children: views.map(childNode(markRaw(DBTableViewIcon))),
      };

      // Only show the tables or views node if there are tables or views
      return [
        ...(tables.length > 0 ? [tablesNode] : []),
        ...(views.length > 0 ? [viewsNode] : []),
      ];
    },
  );

/** Called when a table node is expanded to load its columns. Returns the column nodes. */
const getColumnNodes = async (
  catalog: string | null,
  schema: string,
  table: string,
) =>
  resultToChildrenAndTimestamp(
    await backend.getColumns(catalog, schema, table, getAndResetForceReload()),
    (columns) =>
      columns.map((col) => ({
        nodeKey: `${catalog ?? ""}_${schema}_${table}_${col.name}`,
        name: col.name,
        hasChildren: false,
        customSlot: "column-node",
        dataType: col.type,
        insertionText: col.insertionText,
      })),
  );

/**
 * Delegates to the appropriate data loading function based on the node's level.
 * @returns The children nodes and their timestamp
 */
const getChildrenNodes = (node: BaseTreeNode) => {
  const levelsForCatalog = supportsCatalogs.value ? 1 : 0;

  if (supportsCatalogs.value && node.level === 0) {
    // ================= CATALOG LEVEL -> LOAD SCHEMAS (only when catalogs supported) =================
    return getSchemaNodes(node.name);
  } else if (node.level === 0 + levelsForCatalog) {
    // ================= SCHEMA LEVEL -> LOAD TABLES =================
    const schemaOptions = node.origin as SchemaNode;
    return getTableNodes(schemaOptions.catalogName, node.name);
  } else if (node.level === 2 + levelsForCatalog) {
    // ================= TABLE LEVEL -> LOAD COLUMNS =================
    const tableOptions = node.origin as TableNode;
    return getColumnNodes(
      tableOptions.catalogName,
      tableOptions.schemaName,
      node.name,
    );
  } else {
    throw new Error(`Unexpected node level: ${node.level}`);
  }
};

/** Called by the tree when a node is expanded to load its children. */
const loadData: LoadDataFunc = async (node, callback) => {
  const { children, timestamp } = await getChildrenNodes(node);
  if (timestamp) {
    // Store the timestamp for the loaded node (if the children were loaded successfully)
    nodeTimestamps.set(node.key as string, timestamp);
  }
  // Return the loaded children to the tree
  callback(children);
};

// ================================== INITIAL LOAD ==================================

onMounted(async () => {
  if (loadingState.value === "not loaded") {
    loadingState.value = "loading";

    try {
      // First check if the database supports catalogs
      const result = await backend.getCatalogs();

      if (isError(result)) {
        // Error fetching catalogs - show error node
        emitError(result);
        treeNodes.value = [createErrorNode()];
      } else if (result.data !== null && result.data.length > 0) {
        // Database supports catalogs - load catalogs as root level
        supportsCatalogs.value = true;
        treeNodes.value = result.data.map((catalog: string) => ({
          nodeKey: catalog,
          name: catalog,
          hasChildren: true,
          icon: markRaw(DBIcon),
          customSlot: "catalog-schema-node",
        }));
      } else {
        // Database doesn't support catalogs - load schemas as root level
        supportsCatalogs.value = false;
        const { children } = await getSchemaNodes(null);
        treeNodes.value = children;
      }

      loadingState.value = "loaded";
    } catch (error) {
      // eslint-disable-next-line no-console
      console.error("Failed to load metadata:", error);
    }
  }
  // else: already loaded or loading - do nothing
});

// ============================= USER INTERACTIONS =============================

// Drag and drop handler
const onNodeDragStart = (node: BaseTreeNode, event: DragEvent) => {
  if (!event.dataTransfer) {
    return;
  }

  // Get the insertion text from the node origin (works for both tables and columns)
  const nodeWithInsertionText = node.origin as TableNode | ColumnNode;
  event.dataTransfer.setData("text/plain", nodeWithInsertionText.insertionText);
  event.dataTransfer.effectAllowed = "copy";
};

// Double-click handler for column and table nodes
const onNodeDoubleClick = (node: BaseTreeNode) => {
  const nodeWithInsertionText = node.origin as TableNode | ColumnNode;
  emit("element-dblclick", {
    insertionText: nodeWithInsertionText.insertionText,
  });
};

// Single-click handler for table nodes
// Uses a timer to distinguish from double-click and handles them as well
let singleClickTimer: null | ReturnType<typeof setTimeout> = null;
const onTableNodeClick = (node: BaseTreeNode, event: MouseEvent) => {
  const count = event.detail; // 1 for first click, 2 for double click; 0 for keyboard "Enter/Space"
  if (singleClickTimer) {
    clearTimeout(singleClickTimer);
    singleClickTimer = null;
  }

  if (count === 2) {
    // Double-click: emit event
    onNodeDoubleClick(node);
    return;
  }

  // Treat keyboard activation (detail === 0) as single-click
  singleClickTimer = setTimeout(() => {
    // Single-click: expand/collapse the table to show/hide columns
    treeRef.value?.toggleExpand(node.key);
    singleClickTimer = null;
  }, TABLE_SINGLE_CLICK_DELAY);
};
</script>

<template>
  <Tree
    v-if="loadingState === 'loaded'"
    ref="treeRef"
    class="db-browser"
    :source="treeNodes"
    :load-data="loadData"
    :selectable="false"
  >
    <template #catalog-schema-node="{ treeNode }: { treeNode: BaseTreeNode }">
      <DBBrowserNode
        :node="treeNode"
        :timestamp="nodeTimestamps.get(treeNode.key as string)"
        @reload="reloadNode(treeNode)"
      />
    </template>
    <template #table-node="{ treeNode }: { treeNode: BaseTreeNode }">
      <DBBrowserNode
        :node="treeNode"
        :timestamp="nodeTimestamps.get(treeNode.key as string)"
        class="draggable"
        draggable="true"
        @click.stop="onTableNodeClick(treeNode, $event)"
        @dragstart="onNodeDragStart(treeNode, $event)"
        @reload="reloadNode(treeNode)"
      />
    </template>
    <template #column-node="{ treeNode }: { treeNode: BaseTreeNode }">
      <DBBrowserNode
        :node="treeNode"
        class="draggable"
        draggable="true"
        @dblclick="onNodeDoubleClick(treeNode)"
        @dragstart="onNodeDragStart(treeNode, $event)"
      />
    </template>
    <template #error-node="{ treeNode }: { treeNode: BaseTreeNode }">
      <DBBrowserErrorNode
        :error-message="treeNode.name"
        @retry="retryLoadChildren(treeNode.parentKey)"
      />
    </template>
  </Tree>
  <div v-else class="loading-skeleton-container">
    <SkeletonItem height="16px" variant="rounded-sm" />
    <SkeletonItem height="16px" variant="rounded-sm" />
    <SkeletonItem height="16px" variant="rounded-sm" />
  </div>
</template>

<style scoped lang="postcss">
@import url("@knime/styles/css/mixins.css");

/* Full tree */
.db-browser {
  padding: 8px;
}

/* Tree nodes */
.draggable {
  cursor: grab;

  &:active {
    cursor: grabbing;
  }
}

/* Skeleton loading state */
.loading-skeleton-container {
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
</style>
