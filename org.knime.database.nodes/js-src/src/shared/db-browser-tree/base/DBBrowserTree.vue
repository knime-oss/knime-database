<script setup lang="ts">
import { type Component, markRaw, onMounted, onUnmounted, ref } from "vue";

import { SkeletonItem } from "@knime/components";
import { KdsButton } from "@knime/kds-components";
import DBSchemaIcon from "@knime/styles/img/icons/db-schema.svg";
import DBTableViewIcon from "@knime/styles/img/icons/db-table-view.svg";
import DBTableIcon from "@knime/styles/img/icons/db-table.svg";
import DBIcon from "@knime/styles/img/icons/db.svg";
import FolderIcon from "@knime/styles/img/icons/folder.svg";
import {
  type BaseTreeNode,
  type KeydownEvent,
  type LoadDataFunc,
  type NodeKey,
  Tree,
  type TreeNodeOptions,
} from "@knime/virtual-tree";

import DBBrowserEmptyNode from "./DBBrowserEmptyNode.vue";
import DBBrowserErrorNode from "./DBBrowserErrorNode.vue";
import DBBrowserNode, { type DBTreeNodeOptions } from "./DBBrowserNode.vue";
import ReloadButton from "./ReloadButton.vue";
import type { DBBrowserTreeAPI, ErrorResult, Result, Table } from "./backend";
import { useFetchAll } from "./composables/useFetchAll";
import { useTimestampsAndTreeState } from "./composables/useTimestampsAndTreeState";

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
  /** The name of the catalog node or null */
  catalogName: string | null;
  /**
   * The name of parent schema node.
   * Note that this might be different from source.schemaName if the DB has no real schemas.
   */
  schemaName: string;
  /**
   * The original table object as received from the backend.
   */
  source: Table;
};

type ColumnNode = DBTreeNodeOptions & {
  insertionText: string;
};

const {
  backend,
  interactionMode,
  allowViews = true,
} = defineProps<{
  backend: DBBrowserTreeAPI;
  /**
   * Defines how the user can interact with the tree nodes.
   * - "table-selection": Single-click selects a table node. The selected table is
   *   exposed via the selectedTable v-model prop.
   * - "drag-drop": Table and column nodes can be dragged and dropped to other
   *   components. No selection is possible and the selectedTable prop stays undefined.
   */
  interactionMode: "table-selection" | "drag-drop";
  allowViews?: boolean;
}>();

// Table selection state
export type DBTableSelection = {
  catalogName: string | null;
  /**
   * The name of the containing schema. Might be different from the name of the parent
   * node if the DB has no real schemas.
   */
  schemaName: string;
  tableName: string;
};
const selectedTable = defineModel<DBTableSelection>("selectedTable");

const emit = defineEmits<{
  (e: "element-dblclick", args: { insertionText: string }): void;
  (
    e: "loading-error",
    args: { errorMessage: string; errorDetail: string | null },
  ): void;
  (e: "table-selection-confirmed", args: DBTableSelection): void;
}>();

// Tree state
const treeNodes = ref<TreeNodeOptions[]>([]);
const loadingState = ref<"loading" | "loaded">("loading");
const supportsCatalogs = ref<boolean>(false);
const rootIsError = ref<boolean>(false);

// Expose some internal state for testing purposes
defineExpose({ treeNodes, loadingState, supportsCatalogs });

const treeRef = ref<InstanceType<typeof Tree>>();

// Timestamp for the root nodes
const rootTimestamp = ref<number | null>(null);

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

let nextEmptyKey = 0;
const createEmptyNode = (label: string): DBTreeNodeOptions => ({
  nodeKey: `empty_${nextEmptyKey++}`,
  name: label,
  hasChildren: false,
  customSlot: "empty-node",
});

/**
 * Helper to transform results into tree node children and timestamps.
 * Handles backend errors by showing an error node and emitting the error event.
 * If there are no children, shows an empty node with the given label.
 */
const resultToChildrenAndTimestamp = <T, R>(
  result: Result<T>,
  dataToNodes: (data: T) => R[],
  emptyLabel: string,
) => {
  if (isError(result)) {
    emitError(result);
    return { children: [createErrorNode()], timestamp: null };
  }
  const children = dataToNodes(result.data);
  if (children.length === 0) {
    // No children -> show empty node
    return {
      children: [createEmptyNode(emptyLabel)],
      timestamp: result.fetchedAt,
    };
  }
  return { children, timestamp: result.fetchedAt };
};

const {
  getTimestampForNode,
  nodeIsLoaded,
  clearAllState,
  clearStateForNode,
  resolveResultToChildren,
  refreshTree,
  expandTreeForAllFetchedLevels,
} = useTimestampsAndTreeState(treeNodes, treeRef, resultToChildrenAndTimestamp);

const getSchemaKey = (catalog: string | null, schema: string) =>
  `${catalog ?? ""}_${schema}`;

/**
 * Called when a catalog node is expanded to load its schemas or initially if there
 * are no catalogs. Returns the schema nodes.
 */
const getSchemaNodes = async (catalog: string | null, forceReload?: boolean) =>
  resolveResultToChildren(
    await backend.getSchemas(
      catalog,
      typeof forceReload === "undefined"
        ? getAndResetForceReload()
        : forceReload,
    ),
    (schemas) =>
      schemas.map(
        (schema): SchemaNode => ({
          catalogName: catalog,
          nodeKey: getSchemaKey(catalog, schema),
          name: schema,
          hasChildren: true,
          icon: markRaw(DBSchemaIcon),
          customSlot: "catalog-schema-node",
        }),
      ),
    "No schemas",
  );

const getTableNodeKey = (
  catalog: string | null,
  schema: string,
  table: string,
) => `${catalog ?? ""}_${schema}_table_${table}`;

const resolveTableResult = (
  catalog: string | null,
  schema: string,
  result: Result<Table[]>,
) =>
  resolveResultToChildren(
    result,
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
          source: table,
          nodeKey: getTableNodeKey(catalog, schema, table.name),
          name: table.name,
          icon,
          hasChildren: true,
          customSlot: "table-node",
          insertionText: table.insertionText,
        });

      // A node with all tables as children
      const tablesNode: TreeNodeOptions = {
        nodeKey: `${getSchemaKey(catalog, schema)}_tables`,
        name: "Tables",
        hasChildren: true,
        icon: markRaw(FolderIcon),
        children: tables.map(childNode(markRaw(DBTableIcon))),
      };

      // A node with all views as children
      const viewsNode: TreeNodeOptions = {
        nodeKey: `${getSchemaKey(catalog, schema)}_views`,
        name: "Views",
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
    "No tables or views",
  );

/** Called when a schema node is expanded to load its tables. Returns the table nodes.  */
const getTableNodes = async (catalog: string | null, schema: string) =>
  resolveTableResult(
    catalog,
    schema,
    await backend.getTables(
      catalog,
      schema,
      allowViews,
      getAndResetForceReload(),
    ),
  );

/** Called when a table node is expanded to load its columns. Returns the column nodes. */
const getColumnNodes = async (
  catalog: string | null,
  schema: string,
  table: string,
) =>
  resolveResultToChildren(
    await backend.getColumns(catalog, schema, table, getAndResetForceReload()),
    (columns) =>
      columns.map(
        (col) =>
          ({
            nodeKey: `${catalog ?? ""}_${schema}_${table}_${col.name}`,
            name: col.name,
            alias: col.alias,
            hasChildren: false,
            customSlot: "column-node",
            dataType: col.type,
            insertionText: col.insertionText,
          }) as ColumnNode,
      ),
    "No columns",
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
  const { children, setForNodeKey } = await getChildrenNodes(node);
  setForNodeKey(node.key);
  // Return the loaded children to the tree
  callback(children);
};

// ================================== INITIAL LOAD ==================================

const loadRootNodes = async () => {
  // If force reload is set, use it for both catalogs and schemas
  const forceReload = getAndResetForceReload();

  // Show the loading state
  loadingState.value = "loading";

  // First check if the database supports catalogs
  const result = await backend.getCatalogs(forceReload);

  if (isError(result)) {
    // Error fetching catalogs - show error node
    emitError(result);
    treeNodes.value = [createErrorNode()];
    rootIsError.value = true;
  } else if (result.data !== null && result.data.length > 0) {
    // Database supports catalogs - set catalogs as root level
    supportsCatalogs.value = true;
    rootIsError.value = false;
    treeNodes.value = result.data.map((catalog: string) => ({
      nodeKey: catalog,
      name: catalog,
      hasChildren: true,
      icon: markRaw(DBIcon),
      customSlot: "catalog-schema-node",
    }));
    rootTimestamp.value = result.fetchedAt;
  } else {
    // Database doesn't support catalogs - set schemas as root level
    supportsCatalogs.value = false;
    rootIsError.value = false;
    const { children, timestamp } = await getSchemaNodes(null, forceReload);
    treeNodes.value = children;
    rootTimestamp.value = timestamp;
  }

  // Loading finished -> show the tree
  loadingState.value = "loaded";
};

// Load the root nodes when the component is mounted
onMounted(() => loadRootNodes());

// ================================== RELOADING CHILDREN ==================================

const clearNodesAndTimestamps = (node: BaseTreeNode) => {
  // Note: we do not clear the expanded state of the node itself,
  // only its children to not collapse the node that was just reloaded
  node.children.forEach((child) => {
    // Recursively clear child's children
    clearNodesAndTimestamps(child);

    // Collapse child if expanded
    treeRef.value?.toggleExpand(child.key, false);
  });

  clearStateForNode(node.key as string);
  treeRef.value?.clearChildren(node.key);
};

/** Trigger a forceReload of the given node */
const reloadNode = (node: BaseTreeNode) => {
  clearNodesAndTimestamps(node);
  forceReload.value = true;
  treeRef.value?.loadChildren(node.key);
};

/** Trigger a forceReload of the root node */
const reloadRoot = () => {
  clearAllState();
  rootTimestamp.value = null;

  // Cause the next reload to use forceReload
  forceReload.value = true;

  // Reload the root nodes
  loadRootNodes();
};

/**
 * Retry loading the children of a node after an initial load has failed
 * and is currently showing the error node
 */
const retryLoadChildren = (key: NodeKey | undefined) => {
  if (typeof key === "undefined") {
    loadRootNodes();
  } else {
    // Clear error node and try loading children again
    treeRef.value?.clearChildren(key);
    treeRef.value?.loadChildren(key);
  }
};

// ============================= FETCH ALL =============================

const { handleFetchAll, stopFetchAll } = useFetchAll({
  treeNodes,
  nodeIsLoaded,
  backend,
  allowViews,
  supportsCatalogs,
  rootIsError,
  getSchemaNodes,
  resolveTableResult,
  getSchemaKey,
  isError,
  emitError,
  refreshTree,
});

onUnmounted(stopFetchAll);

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
const onNodeDoubleClickForInsert = (node: BaseTreeNode) => {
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

  if (interactionMode === "drag-drop") {
    if (singleClickTimer) {
      clearTimeout(singleClickTimer);
      singleClickTimer = null;
    }

    if (count === 2) {
      // Double-click: emit event
      onNodeDoubleClickForInsert(node);
      return;
    }

    // Treat keyboard activation (detail === 0) as single-click
    // Note: we use a timer to only trigger single-click action if no double-click follows
    singleClickTimer = setTimeout(() => {
      // Single-click: expand/collapse the table to show/hide columns
      treeRef.value?.toggleExpand(node.key);
      singleClickTimer = null;
    }, TABLE_SINGLE_CLICK_DELAY);
  } else /* (interactionMode === "table-selection") */ {
    // Single-click: select the table
    // We do not use the timer because selection should also happen for a double-click
    const tableOptions = node.origin as TableNode;
    selectedTable.value = {
      catalogName: tableOptions.source.containingCatalog,
      schemaName: tableOptions.source.containingSchema,
      tableName: node.name,
    };

    // Double-click: confirm the selection
    if (count === 2) {
      emit("table-selection-confirmed", selectedTable.value);
    }
  }
};

/** Select a table using the keyboard */
const onTreeNodeKeydown = ({ event, node }: KeydownEvent) => {
  if (
    interactionMode === "table-selection" &&
    (event.key === "Enter" || event.key === " ") &&
    "source" in node.origin
  ) {
    const tableSource = (node.origin as TableNode).source;
    selectedTable.value = {
      catalogName: tableSource.containingCatalog,
      schemaName: tableSource.containingSchema,
      tableName: node.name,
    };
  }
};

const isTableNodeSelected = (node: TableNode) => {
  return (
    selectedTable.value?.tableName === node.source.name &&
    selectedTable.value?.schemaName === node.source.containingSchema &&
    selectedTable.value?.catalogName === node.source.containingCatalog
  );
};
</script>

<template>
  <KdsButton label="Fetch All Tables" @click="handleFetchAll" />
  <KdsButton
    label="Expand all nodes which are loaded in the tree"
    @click="expandTreeForAllFetchedLevels"
  />
  <div v-if="loadingState === 'loaded'" class="db-browser">
    <ReloadButton
      v-if="rootTimestamp !== null"
      :timestamp="rootTimestamp"
      class="reload-button"
      @click="reloadRoot"
    />
    <Tree
      ref="treeRef"
      :source="treeNodes"
      :load-data="loadData"
      :selectable="false"
      @keydown="onTreeNodeKeydown"
    >
      <template #catalog-schema-node="{ treeNode }: { treeNode: BaseTreeNode }">
        <DBBrowserNode
          :node="treeNode"
          :timestamp="getTimestampForNode(treeNode.key as string)"
          @reload="reloadNode(treeNode)"
        />
      </template>
      <template #table-node="{ treeNode }: { treeNode: BaseTreeNode }">
        <DBBrowserNode
          :node="treeNode"
          :timestamp="getTimestampForNode(treeNode.key as string)"
          :class="{
            draggable: interactionMode === 'drag-drop',
            // NOTE: the selected class is styled by the Tree component
            selected:
              interactionMode === 'table-selection' &&
              isTableNodeSelected(treeNode.origin as TableNode),
          }"
          :draggable="interactionMode === 'drag-drop'"
          @click.stop="onTableNodeClick(treeNode, $event)"
          @dragstart="onNodeDragStart(treeNode, $event)"
          @reload="reloadNode(treeNode)"
        />
      </template>
      <template #column-node="{ treeNode }: { treeNode: BaseTreeNode }">
        <DBBrowserNode
          :node="treeNode"
          :class="{ draggable: interactionMode === 'drag-drop' }"
          :draggable="interactionMode === 'drag-drop'"
          @click.stop
          @dblclick="
            interactionMode === 'drag-drop'
              ? onNodeDoubleClickForInsert(treeNode)
              : null
          "
          @dragstart="onNodeDragStart(treeNode, $event)"
        />
      </template>
      <template #error-node="{ treeNode }: { treeNode: BaseTreeNode }">
        <DBBrowserErrorNode
          :error-message="treeNode.name"
          @retry="retryLoadChildren(treeNode.parentKey)"
        />
      </template>
      <template #empty-node="{ treeNode }: { treeNode: BaseTreeNode }">
        <DBBrowserEmptyNode :label="treeNode.name" />
      </template>
    </Tree>
  </div>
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
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  padding: 0 8px;

  .reload-button {
    align-self: flex-end;
  }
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
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 8px;
}
</style>
