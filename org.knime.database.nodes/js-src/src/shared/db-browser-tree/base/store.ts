// Store for the metadata browser component to prevent reloading data on every mount
import { ref } from "vue";

import type { TreeNodeOptions } from "@knime/virtual-tree";

export const treeNodes = ref<TreeNodeOptions[]>([]);
export const loadingState = ref<"not loaded" | "loading" | "loaded">(
  "not loaded",
);
export const supportsCatalogs = ref<boolean>(false);
