<script setup lang="ts">
import { ref } from "vue";
import { formatDistanceToNow } from "date-fns";

import { FunctionButton } from "@knime/components";
import { DataType } from "@knime/kds-components";
import ReloadIcon from "@knime/styles/img/icons/reload.svg";
import { type BaseTreeNode, type TreeNodeOptions } from "@knime/virtual-tree";

/**
 * Adds a KNIME data type to the TreeNodeOptions to be used with the DataType component
 * as an alternative to the icon
 */
export type DBTreeNodeOptions = TreeNodeOptions & {
  dataType?: {
    knimeTypeId: string;
    sqlType: string;
  };
};

export type DBMetadataTreeNode = BaseTreeNode & { origin: DBTreeNodeOptions };

const { node, timestamp = null } = defineProps<{
  node: DBMetadataTreeNode;
  timestamp?: number | null;
}>();

const emit = defineEmits<{
  (e: "reload"): void;
}>();

const reloadTooltip = ref<string>("");
const updateReloadTooltip = () => {
  // NOTE: this should never show up if timestamp is null because the button is hidden
  reloadTooltip.value = timestamp
    ? `Fetched ${formatDistanceToNow(new Date(timestamp), { addSuffix: true })}`
    : "Fetch data";
};
</script>

<template>
  <span class="tree-node">
    <span class="tree-node-title">
      <Component :is="node.icon" v-if="node.icon" />
      <DataType
        v-if="node.origin && node.origin.dataType"
        :icon-name="node.origin.dataType.knimeTypeId"
        :icon-title="node.origin.dataType.sqlType"
      />
      {{ node.name }}
    </span>
    <FunctionButton
      v-if="timestamp"
      compact
      class="reload-button"
      :title="reloadTooltip"
      @mouseover="updateReloadTooltip"
      @click.stop="emit('reload')"
    >
      <ReloadIcon />
    </FunctionButton>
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
  justify-content: space-between;
  align-items: center;
  width: 100%;

  /* Title: icon and name */
  .tree-node-title {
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
