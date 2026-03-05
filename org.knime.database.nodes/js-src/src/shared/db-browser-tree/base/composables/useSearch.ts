import { nextTick, ref, watch } from "vue";
import { useDebounceFn } from "@vueuse/core";

import type { TreeNodeOptions } from "@knime/virtual-tree";

const filterTreeNodes = (
  nodes: TreeNodeOptions[],
  query: string,
): TreeNodeOptions[] => {
  const lowerQuery = query.toLowerCase();

  const filterNode = (node: TreeNodeOptions): TreeNodeOptions | null => {
    const nameMatches =
      node.matchableBySearch && node.name.toLowerCase().includes(lowerQuery);

    if (!node.continueSearchForChildren) {
      return nameMatches ? { ...node } : null;
    }

    const filteredChildren = (node.children ?? [])
      .map(filterNode)
      .filter((n): n is TreeNodeOptions => n !== null);

    if (nameMatches) {
      return { ...node, children: filteredChildren };
    }

    return filteredChildren.length > 0
      ? { ...node, children: filteredChildren }
      : null;
  };

  return nodes.map(filterNode).filter((n): n is TreeNodeOptions => n !== null);
};

const SEARCH_DEBOUNCE_MS = 200;

export const useSearch = ({
  handleFetchAll,
  stopFetchAll,
  getAllTreeNodes,
  setNewTreeNodes,
  expandTree,
}: {
  handleFetchAll: () => Promise<void>;
  stopFetchAll: () => void;
  getAllTreeNodes: () => Promise<TreeNodeOptions[]>;
  setNewTreeNodes: (newNodes: TreeNodeOptions[]) => void;
  expandTree: () => Promise<void>;
}) => {
  const searchQuery = ref("");

  const filterAndUpdateTree = async () => {
    const allNodes = await getAllTreeNodes();
    const filtered = searchQuery.value
      ? filterTreeNodes(allNodes, searchQuery.value)
      : allNodes;
    setNewTreeNodes(filtered);
    if (searchQuery.value) {
      await nextTick();
      await expandTree();
    }
  };

  const debouncedFilterAndUpdateTree = useDebounceFn(
    filterAndUpdateTree,
    SEARCH_DEBOUNCE_MS,
  );

  watch(searchQuery, async (newQuery, oldQuery) => {
    if (newQuery) {
      await handleFetchAll();
      debouncedFilterAndUpdateTree();
    } else if (oldQuery) {
      stopFetchAll();
      filterAndUpdateTree();
    }
  });

  return { searchQuery, clearQuery: () => (searchQuery.value = "") };
};
