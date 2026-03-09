<script setup lang="ts">
import { computed, onMounted, useTemplateRef, watch } from "vue";

import { KdsDataType } from "@knime/kds-components";
import { type BaseTreeNode, type TreeNodeOptions } from "@knime/virtual-tree";

import ReloadButton from "./ReloadButton.vue";

/**
 * Adds a KNIME data type to the TreeNodeOptions to be used with the KdsDataType component
 * as an alternative to the icon
 */
export type DBTreeNodeOptions = TreeNodeOptions & {
  dataType?: {
    knimeTypeId: string;
    sqlType: string;
  };
  alias?: string;
  /**
   * Whether this node should be searched for
   */
  matchableBySearch?: boolean;
  /**
   * Whether children of this node can be searched for
   */
  continueSearchForChildren?: boolean;
};

export type DBBrowserBaseTreeNode = BaseTreeNode & {
  origin: DBTreeNodeOptions;
};

const {
  node,
  searchQuery = "",
  timestamp = null,
} = defineProps<{
  node: DBBrowserBaseTreeNode;
  searchQuery?: string;
  timestamp?: number | null;
}>();

const title = computed(() =>
  node.origin.alias ? `original name: ${node.name}` : undefined,
);

const emit = defineEmits<{
  (e: "reload"): void;
  (e: "highlight-range", range: Range): void;
}>();

// ================================== HIGHLIGHT ==================================

const treeNodeTitleRef = "treeNodeTitleRef";
const titleElement = useTemplateRef<HTMLDivElement>(treeNodeTitleRef);

const findTextChild = (element: Node): Node | null => {
  for (const child of element.childNodes) {
    if (child.nodeType === Node.TEXT_NODE) {
      return child;
    }
  }
  return null;
};

const applyHighlights = (query: string) => {
  /**
   * Called after mounted, so the title element should be available.
   */
  if (!("highlights" in CSS) || !titleElement.value) {
    return;
  }
  const regex = new RegExp(query, "gi");
  let match;
  while ((match = regex.exec(titleElement.value.textContent || "")) !== null) {
    const range = new Range();
    const textChild = findTextChild(titleElement.value);
    if (textChild) {
      range.setStart(textChild, match.index);
      range.setEnd(textChild, match.index + query.length);
      emit("highlight-range", range);
    }
  }
};
watch(
  () => searchQuery,
  (newQuery) => newQuery && applyHighlights(newQuery),
);
onMounted(() => {
  if (searchQuery) {
    applyHighlights(searchQuery);
  }
});
</script>

<template>
  <span class="tree-node">
    <span :ref="treeNodeTitleRef" class="tree-node-title" :title="title">
      <Component :is="node.icon" v-if="node.icon" />
      <KdsDataType
        v-if="node.origin && node.origin.dataType"
        :icon-name="node.origin.dataType.knimeTypeId"
        :icon-title="node.origin.dataType.sqlType"
      />
      {{ node.origin.alias ?? node.name }}
    </span>
    <ReloadButton
      v-if="timestamp"
      class="reload-button"
      :timestamp="timestamp"
      @click.stop="emit('reload')"
    />
  </span>
</template>

<style scoped lang="postcss">
@import url("@knime/styles/css/mixins.css");

/* Tree node with
 * - icon and name on the left
 * - reload button on the right
 */
.tree-node {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;

  /* Title: icon and name */
  .tree-node-title {
    display: flex;
    gap: var(--space-4);
    align-items: center;
    width: 100%;
    max-width: 100%;

    & svg {
      flex-shrink: 0;
      stroke: var(--knime-masala);

      @mixin svg-icon-size 16;
    }
  }

  /* Hide reload button by default */
  .reload-button {
    opacity: 0;
    transition: opacity 0.2s ease;
  }

  /* Show reload button on hover */
  &:hover .reload-button {
    opacity: 1;
  }
}
</style>
