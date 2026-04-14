<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from "vue";

import { SkeletonItem } from "@knime/components";
import {
  KdsEmptyState,
  KdsLoadingSpinner,
  KdsSearchInput,
} from "@knime/kds-components";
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
import type { DBBrowserTreeAPI, ErrorResult, Table } from "./backend";
import { useBrowserBackend } from "./composables/useBrowserBackend";
import { useSearch } from "./composables/useSearch";

// Time to wait before firing single-click event on table nodes
// to distinguish from double-click
const TABLE_SINGLE_CLICK_DELAY = 250; // ms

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

const treeRef = ref<InstanceType<typeof Tree>>();

const emitError = (errorResult: ErrorResult) =>
  emit("loading-error", {
    errorMessage: errorResult.errorMessage,
    errorDetail: errorResult.errorDetail,
  });

const treeNodes = ref<TreeNodeOptions[]>([]);

const {
  loadingState,
  getRootTimestamp,
  getTimestampForNode,
  getTreeNodes,
  getChildrenForNode,
  refreshAll,
  forceReloadOnNextFetch,
  clearStateForNode,
  handleFetchAll,
  stopFetchAll,
  allTablesAreLoaded,
  numberOfLoadedSchemas,
  numberOfSchemasToLoad,
  _internal,
} = useBrowserBackend({ backend, allowViews, emitError });

const searchingSchemasHeadline = computed(() => {
  if (numberOfSchemasToLoad.value === null) {
    return "Searching schemas";
  } else {
    const nextLoadedSchemaNumber = Math.min(
      numberOfLoadedSchemas.value + 1,
      numberOfSchemasToLoad.value,
    );
    return `Searching ${nextLoadedSchemaNumber} of ${numberOfSchemasToLoad.value} schemas`;
  }
});

// ================================== TREE EXPAND HELPERS ==================================

const expandNodeIfSearchableChildrenExist = async (node: DBTreeNodeOptions) => {
  if (
    node.hasChildren &&
    node.children &&
    node.children.length > 0 &&
    node.continueSearchForChildren
  ) {
    treeRef.value?.toggleExpand(node.nodeKey, true);
    for (const child of node.children) {
      await nextTick();
      await expandNodeIfSearchableChildrenExist(child as DBTreeNodeOptions);
    }
  } else if (node.hasChildren) {
    treeRef.value?.toggleExpand(node.nodeKey, false);
  }
};
/**
 * Used to force re-render the tree.
 * Otherwise, we might have race conditions with ongoing child fetches when a node is
 * being expanded while the search query changes.
 */
const refreshKey = ref(0);

const refreshTree = () => {
  refreshKey.value++;
  return nextTick();
};

const expandNextNodeInPath = async (
  currentLevel: TreeNodeOptions[],
  nodeKeys: NodeKey[],
) => {
  const node = currentLevel.find((n) => n.nodeKey === nodeKeys[0]);
  if (node) {
    treeRef.value?.toggleExpand(node.nodeKey, true);
    await nextTick();
    await expandNextNodeInPath(node.children ?? [], nodeKeys.slice(1));
  }
};

const expandTree = async (nodeKeys?: NodeKey[]) => {
  if (nodeKeys) {
    await expandNextNodeInPath(treeNodes.value, nodeKeys);
  } else {
    for (const node of treeNodes.value) {
      await expandNodeIfSearchableChildrenExist(node);
    }
  }
};

const setNewTreeNodes = (newNodes: TreeNodeOptions[]) => {
  treeNodes.value = newNodes;
  return refreshTree();
};

// ================================== SEARCH ==================================

const { searchQuery, clearQuery, onExpandChange, refreshSearch } = useSearch({
  handleFetchAll,
  stopFetchAll,
  getAllTreeNodes: getTreeNodes,
  setNewTreeNodes,
  expandTree,
});

// ================================== DYNAMIC LOADING ==================================

/** Called by the tree when a node is expanded to load its children. */
const loadData: LoadDataFunc = async (node, callback) =>
  callback(await getChildrenForNode(node));

onMounted(async () => {
  treeNodes.value = await getTreeNodes();
});

// ================================== RELOADING ==================================

const clearNodesAndTimestamps = (node: BaseTreeNode) => {
  node.children.forEach((child) => {
    clearNodesAndTimestamps(child);
    treeRef.value?.toggleExpand(child.key, false);
  });

  clearStateForNode(node.key as string);
  treeRef.value?.clearChildren(node.key);
};

const reloadRoot = async () => {
  allTablesAreLoaded.value = false;
  treeNodes.value = await refreshAll();
  if (searchQuery.value) {
    await refreshSearch();
  }
};

/** Trigger a forceReload of the given catalog or schema node */
const reloadCatalogOrSchemaNode = async (node: BaseTreeNode) => {
  allTablesAreLoaded.value = false;
  clearNodesAndTimestamps(node);
  forceReloadOnNextFetch(node.key as string);
  if (searchQuery.value) {
    // load children forcing reload
    await getChildrenForNode(node);
    await refreshSearch();
  } else {
    treeRef.value?.loadChildren(node.key);
  }
};

/** Trigger a forceReload of the given table node */
const reloadTableNode = (node: BaseTreeNode) => {
  clearNodesAndTimestamps(node);
  forceReloadOnNextFetch(node.key as string);
  treeRef.value?.loadChildren(node.key);
};

/**
 * Retry loading the children of a node after an initial load has failed
 * and is currently showing the error node
 */
const retryLoadChildren = (key: NodeKey | undefined) => {
  if (typeof key === "undefined") {
    reloadRoot();
  } else {
    treeRef.value?.clearChildren(key);
    treeRef.value?.loadChildren(key);
  }
};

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

// ================================== HIGHLIGHT ==================================

const highlight: Highlight = new Highlight();

watch(searchQuery, (query) => {
  highlight.clear();
  if (query && "highlights" in CSS) {
    CSS.highlights.set("dbtreesearch", highlight);
  }
});

const setHighlightRange = (range: Range) => {
  highlight.add(range);
};

// Expose some internal state for testing purposes
defineExpose({ treeNodes, loadingState, ..._internal });
</script>

<template>
  <div class="db-browser-tree-wrapper">
    <div class="search-bar">
      <KdsSearchInput
        v-model="searchQuery"
        ariaLabel="Search database objects"
        class="search-input"
      />
      <ReloadButton
        v-if="loadingState === 'loaded' && getRootTimestamp() !== undefined"
        icon="db-fetch"
        :timestamp="getRootTimestamp()!"
        @click="reloadRoot"
      />
    </div>
    <div v-if="loadingState === 'loaded'" class="db-browser">
      <Tree
        v-show="!searchQuery || allTablesAreLoaded"
        :key="refreshKey"
        ref="treeRef"
        :source="treeNodes"
        :load-data="loadData"
        :selectable="false"
        @keydown="onTreeNodeKeydown"
        @expand-change="onExpandChange"
      >
        <template
          #catalog-schema-node="{ treeNode }: { treeNode: BaseTreeNode }"
        >
          <DBBrowserNode
            :node="treeNode"
            :search-query
            :timestamp="getTimestampForNode(treeNode.key as string)"
            @reload="reloadCatalogOrSchemaNode(treeNode)"
            @highlight-range="setHighlightRange"
          />
        </template>
        <template #table-node="{ treeNode }: { treeNode: BaseTreeNode }">
          <DBBrowserNode
            :node="treeNode"
            :search-query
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
            @reload="reloadTableNode(treeNode)"
            @highlight-range="setHighlightRange"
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
      <div
        v-if="searchQuery && !allTablesAreLoaded"
        class="empty-state-container"
      >
        <div class="loading-all-tables-message">
          <KdsLoadingSpinner />
          <KdsEmptyState
            :headline="searchingSchemasHeadline"
            :button="{ label: 'Cancel', variant: 'outlined' }"
            @button-click="clearQuery"
          />
        </div>
      </div>
      <div
        v-else-if="searchQuery && treeNodes.length === 0"
        class="empty-state-container"
      >
        <KdsEmptyState headline="No results found" />
      </div>
    </div>
    <div v-else class="loading-skeleton-container">
      <SkeletonItem height="16px" variant="rounded-sm" />
      <SkeletonItem height="16px" variant="rounded-sm" />
      <SkeletonItem height="16px" variant="rounded-sm" />
    </div>
  </div>
</template>

<style lang="postcss">
::highlight(dbtreesearch) {
  background-color: var(--kds-color-text-highlight-background-default);
}
</style>

<style scoped lang="postcss">
@import url("@knime/styles/css/mixins.css");

.db-browser-tree-wrapper {
  display: flex;
  flex: 1;
  flex-direction: column;
  height: 100%;
  min-height: 0;

  & .search-bar {
    display: flex;
    gap: var(--space-4);
    align-items: center;
    padding: var(--space-8);

    & .search-input {
      flex: 1;
      min-width: 0;
    }
  }

  /* Full tree */
  & .db-browser {
    display: flex;
    flex: 1;
    flex-direction: column;
    padding: 0 var(--space-8);
  }

  & .empty-state-container {
    display: flex;
    flex: 1;
    align-items: center;
    justify-content: center;

    .loading-all-tables-message {
      display: flex;
      flex-direction: column;
      gap: var(--space-8);
      align-items: center;
    }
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
  gap: var(--space-8);
  padding: var(--space-8);
}
</style>
