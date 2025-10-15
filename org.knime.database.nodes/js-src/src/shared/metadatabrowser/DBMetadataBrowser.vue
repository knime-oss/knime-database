<script setup lang="ts">
import { type Component, markRaw, onMounted, ref } from "vue";

import { SkeletonItem } from "@knime/components";
import { DataType } from "@knime/kds-components";
import DBSchemaIcon from "@knime/styles/img/icons/db-schema.svg";
import DBTableViewIcon from "@knime/styles/img/icons/db-table-view.svg";
import DBTableIcon from "@knime/styles/img/icons/db-table.svg";
import DBIcon from "@knime/styles/img/icons/db.svg";
import FolderIcon from "@knime/styles/img/icons/folder.svg";
import {
  type BaseTreeNode,
  type LoadDataFunc,
  Tree,
  type TreeNodeOptions,
} from "@knime/virtual-tree";

import type { ColumnType, MetadataBrowserAPI, Table } from "./backend";
import { loadingState, supportsCatalogs, treeNodes } from "./store";

// Time to wait before firing single-click event on table nodes
// to distinguish from double-click
const TABLE_SINGLE_CLICK_DELAY = 250; // ms

type ColumnNode = TreeNodeOptions & {
  columnType: ColumnType;
  insertionText: string;
};

type TableNode = TreeNodeOptions & {
  insertionText: string;
};

const { backend } = defineProps<{
  backend: MetadataBrowserAPI;
}>();

const emit = defineEmits<{
  (e: "element-dblclick", { insertionText }: { insertionText: string }): void;
}>();

const treeRef = ref<InstanceType<typeof Tree>>();

// ================================== DYNAMIC LOADING ==================================

/**
 * Called when a catalog node is expanded to load its schemas or initially if there
 * are no catalogs. Returns the schema nodes.
 */
const getSchemaNodes = async (
  catalog: string | null,
): Promise<TreeNodeOptions[]> => {
  const schemas = await backend.getSchemas(catalog);
  return schemas.map((schema) => ({
    nodeKey: `${catalog ?? ""}_${schema}`,
    name: schema,
    hasChildren: true,
    icon: markRaw(DBSchemaIcon),
  }));
};

/** Called when a schema node is expanded to load its tables. Returns the table nodes.  */
const getTableNodes = async (
  catalog: string | null,
  schema: string,
): Promise<TreeNodeOptions[]> => {
  const tablesAndViews = await backend.getTables(catalog, schema);

  // Separate tables and views
  const tables = tablesAndViews.filter((t) => t.type === "TABLE");
  const views = tablesAndViews.filter((t) => t.type === "VIEW");

  // A function to map the individual tables to tree nodes
  const childNode =
    (icon: Component) =>
    (table: Table): TableNode => ({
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
};

/** Called when a table node is expanded to load its columns. Returns the column nodes. */
const getColumnNodes = async (
  catalog: string | null,
  schema: string,
  table: string,
): Promise<ColumnNode[]> => {
  const columns = await backend.getColumns(catalog, schema, table);
  return columns.map((col) => ({
    nodeKey: `${catalog ?? ""}_${schema}_${table}_${col.name}`,
    name: col.name,
    hasChildren: false,
    customSlot: "column-node",
    columnType: col.type,
    insertionText: col.insertionText,
  }));
};

/**
 * Called by the tree when a node is expanded to load its children.
 * Delegates to the appropriate data loading function based on the node's level.
 */
const loadData: LoadDataFunc = async (node, callback) => {
  const levelsForCatalog = supportsCatalogs.value ? 1 : 0;
  const catalogName = supportsCatalogs.value
    ? ((node.parentKeys[0] as string) ?? (node.key as string))
    : null;

  if (supportsCatalogs.value && node.level === 0) {
    // ================= CATALOG LEVEL -> LOAD SCHEMAS (only when catalogs supported) =================
    callback(await getSchemaNodes(catalogName));
  } else if (node.level === 0 + levelsForCatalog) {
    // ================= SCHEMA LEVEL -> LOAD TABLES =================
    const schemaName = node.name;
    callback(await getTableNodes(catalogName, schemaName));
  } else if (node.level === 2 + levelsForCatalog) {
    // ================= TABLE LEVEL -> LOAD COLUMNS =================
    const schemaName = node.parentKeys[levelsForCatalog] as string;
    const tableName = node.name;
    callback(await getColumnNodes(catalogName, schemaName, tableName));
  } else {
    throw new Error(`Unexpected node level: ${node.level}`);
  }
};

// ================================== INITIAL LOAD ==================================

onMounted(async () => {
  if (loadingState.value === "not loaded") {
    loadingState.value = "loading";

    try {
      // First check if the database supports catalogs
      const catalogs: string[] | null = await backend.getCatalogs();

      if (catalogs !== null && catalogs.length > 0) {
        // Database supports catalogs - load catalogs as root level
        supportsCatalogs.value = true;
        treeNodes.value = catalogs.map((catalog: string) => ({
          nodeKey: catalog,
          name: catalog,
          hasChildren: true,
          icon: markRaw(DBIcon),
        }));
      } else {
        // Database doesn't support catalogs - load schemas as root level
        supportsCatalogs.value = false;
        treeNodes.value = await getSchemaNodes(null);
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
    class="metadata-tree"
    :source="treeNodes"
    :load-data="loadData"
  >
    <template #table-node="{ treeNode }: { treeNode: BaseTreeNode }">
      <span
        class="tree-node draggable"
        draggable="true"
        @click.stop="onTableNodeClick(treeNode, $event)"
        @dragstart="onNodeDragStart(treeNode, $event)"
      >
        <Component :is="treeNode.icon" v-if="treeNode.icon" />
        {{ treeNode.name }}
      </span>
    </template>
    <template #column-node="{ treeNode }: { treeNode: BaseTreeNode }">
      <span
        class="tree-node draggable"
        draggable="true"
        @dblclick="onNodeDoubleClick(treeNode)"
        @dragstart="onNodeDragStart(treeNode, $event)"
      >
        <DataType
          :icon-name="(treeNode.origin as ColumnNode).columnType.knimeTypeId"
          :icon-title="(treeNode.origin as ColumnNode).columnType.sqlType"
        />
        {{ treeNode.name }}
      </span>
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
.metadata-tree {
  padding: 8px;
}

/* Tree nodes */
.tree-node {
  display: flex;
  gap: var(--space-4);
  align-items: center;
  width: 100%;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  & svg {
    stroke: var(--knime-masala);

    @mixin svg-icon-size 16;
  }

  &.draggable {
    cursor: grab;

    &:active {
      cursor: grabbing;
    }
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
