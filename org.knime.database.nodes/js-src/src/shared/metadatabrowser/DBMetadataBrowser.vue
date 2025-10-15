<script setup lang="ts">
import { type Component, markRaw, onMounted } from "vue";

import { SkeletonItem } from "@knime/components";
import { DataType } from "@knime/kds-components";
import DBSchemaIcon from "@knime/styles/img/icons/db-schema.svg";
import DBTableViewIcon from "@knime/styles/img/icons/db-table-view.svg";
import DBTableIcon from "@knime/styles/img/icons/db-table.svg";
import FolderIcon from "@knime/styles/img/icons/folder.svg";
import {
  type BaseTreeNode,
  type LoadDataFunc,
  Tree,
  type TreeNodeOptions,
} from "@knime/virtual-tree";

import type { ColumnType, Table } from "./backend";
import backend from "./mock-backed";
import { loadingState, treeNodes } from "./store";

type ColumnNode = TreeNodeOptions & {
  columnType: ColumnType;
  insertionText: string;
};

type TableNode = TreeNodeOptions & {
  insertionText: string;
};

/** Called when a schema node is expanded to load its tables. Returns the table nodes.  */
const getTableNodes = async (schema: string): Promise<TreeNodeOptions[]> => {
  const tablesAndViews = await backend.getTables(schema);

  // Separate tables and views
  const tables = tablesAndViews.filter((t) => t.type === "TABLE");
  const views = tablesAndViews.filter((t) => t.type === "VIEW");

  // A function to map the individual tables to tree nodes
  const childNode =
    (icon: Component) =>
    (table: Table): TableNode => ({
      nodeKey: `${schema}_table_${table.name}`,
      name: table.name,
      icon,
      hasChildren: true,
      customSlot: "table-node",
      insertionText: table.insertionText,
    });

  // A node with all tables as children
  const tablesNode = {
    nodeKey: `${schema}_tables`,
    name: "Table",
    hasChildren: true,
    icon: markRaw(FolderIcon),
    children: tables.map(childNode(markRaw(DBTableIcon))),
  };

  // A node with all views as children
  const viewsNode = {
    nodeKey: `${schema}_views`,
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
  schema: string,
  table: string,
): Promise<ColumnNode[]> => {
  const columns = await backend.getColumns(schema, table);
  return columns.map((col) => ({
    nodeKey: `${schema}_${table}_${col.name}`,
    name: col.name,
    hasChildren: false,
    customSlot: "column-node",
    columnType: col.type,
    insertionText: col.insertionText,
  }));
};

const loadData: LoadDataFunc = async (node, callback) => {
  // TODO support catalogs

  if (node.level === 0) {
    // ================= SCHEMA LEVEL -> LOAD TABLES =================
    // The node is a schema, load its tables/views
    const schemaName = node.key as string; // key is a string for schema nodes
    callback(await getTableNodes(schemaName));
  } else if (node.level === 2) {
    // ================= TABLE LEVEL -> LOAD COLUMNS =================
    const schemaName = node.parentKeys[0] as string; // parentKeys[0] is the schema name and a string
    const tableName = node.name;
    callback(await getColumnNodes(schemaName, tableName));
  } else {
    // ================= OTHER LEVELS -> NO CHILDREN =================
    // TODO should this be handled gracefully? (it should not happen if there is no bug)
    throw new Error(`Unexpected node level: ${node.level}`);
  }
};

onMounted(() => {
  if (loadingState.value === "not loaded") {
    // First open of the metadata browser - load the schemas
    loadingState.value = "loading";

    backend
      .getSchemas()
      .then((schemas) => {
        treeNodes.value = schemas.map((schema) => ({
          nodeKey: schema,
          name: schema,
          hasChildren: true,
          type: "schema",
          icon: markRaw(DBSchemaIcon),
        }));
        loadingState.value = "loaded";
      })
      .catch((error) => {
        // TODO handle error state
        console.error("Failed to load schemas:", error);
      });
  }
  // else: already loaded or loading - do nothing
});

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

const onTableNodeDoubleClick = (node: BaseTreeNode, event: MouseEvent) => {
  event.stopPropagation(); // Prevent the event from bubbling up to the tree
  event.preventDefault(); // Prevent default double-click behavior

  // TODO prevent the collapsing and expanding of the node on double-click (need to figure out how)
  // event.stopPropagation() or event.preventDefault() do not help

  console.log("Node double-clicked:", node);

  // TODO emit event for double-click handling
};

const onColumnNodeDoubleClick = (node: BaseTreeNode) => {
  console.log("Column node double-clicked:", node);

  // TODO emit event for double-click handling
};
</script>

<template>
  <Tree
    v-if="loadingState === 'loaded'"
    class="metadata-tree"
    :source="treeNodes"
    :load-data="loadData"
  >
    <template #table-node="{ treeNode }: { treeNode: BaseTreeNode }">
      <span
        class="tree-node draggable"
        draggable="true"
        @dblclick="onTableNodeDoubleClick(treeNode, $event)"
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
        @dblclick="onColumnNodeDoubleClick(treeNode)"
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
