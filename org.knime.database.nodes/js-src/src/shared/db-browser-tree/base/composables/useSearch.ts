import { nextTick, ref, watch } from "vue";
import { useDebounceFn } from "@vueuse/core";

import type {
  BaseTreeNode,
  NodeKey,
  TreeNodeOptions,
} from "@knime/virtual-tree";

import type { DBTreeNodeOptions } from "../DBBrowserNode.vue";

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
  handleFetchAll: ({
    checkAllNodesLoaded,
  }?: {
    checkAllNodesLoaded?: boolean;
  }) => Promise<void>;
  stopFetchAll: () => void;
  getAllTreeNodes: () => Promise<TreeNodeOptions[]>;
  /**
   * @returns a promise which resolves when the tree has been refreshed (i.e. one tick).
   */
  setNewTreeNodes: (newNodes: TreeNodeOptions[]) => Promise<void>;
  expandTree: (nodeKeys?: NodeKey[]) => Promise<void>;
}) => {
  const searchQuery = ref("");

  const isProgrammaticExpand = ref(false);

  const expandTreeProgrammatically = async (nodeKeys?: NodeKey[]) => {
    isProgrammaticExpand.value = true;
    await expandTree(nodeKeys);
    isProgrammaticExpand.value = false;
  };

  const filterAndUpdateTree = async () => {
    const allNodes = await getAllTreeNodes();
    const filtered = searchQuery.value
      ? filterTreeNodes(allNodes, searchQuery.value)
      : allNodes;
    await setNewTreeNodes(filtered);
    if (searchQuery.value) {
      await expandTreeProgrammatically();
    }
  };

  const debouncedFilterAndUpdateTree = useDebounceFn(
    filterAndUpdateTree,
    SEARCH_DEBOUNCE_MS,
  );

  const handleSearchAll = async () => {
    await handleFetchAll({ checkAllNodesLoaded: true });
    await filterAndUpdateTree();
  };

  watch(searchQuery, async (newQuery, oldQuery) => {
    if (newQuery) {
      await handleFetchAll();
      debouncedFilterAndUpdateTree();
    } else if (oldQuery) {
      stopFetchAll();
      filterAndUpdateTree();
    }
  });

  const clearQuery = () => {
    searchQuery.value = "";
  };

  const onExpandChange = async ({
    state,
    node,
  }: {
    state: boolean;
    node: BaseTreeNode;
  }) => {
    if (!searchQuery.value || isProgrammaticExpand.value || !state) {
      return;
    }
    if ((node.origin as DBTreeNodeOptions)?.continueSearchForChildren) {
      clearQuery();
      await nextTick(); // wait until the watched searchQuery change has been applied
      await nextTick(); // wait until the tree has been re-rendered with the cleared search query
      expandTreeProgrammatically([...(node.parentKeys ?? []), node.key]);
    }
  };

  return { searchQuery, clearQuery, onExpandChange, handleSearchAll };
};
