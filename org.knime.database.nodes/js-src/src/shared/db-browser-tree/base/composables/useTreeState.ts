import { reactive } from "vue";

import type { NodeKey, TreeNodeOptions } from "@knime/virtual-tree";

export const useTreeState = () => {
  const nodeTimestamps = reactive(new Map<string | symbol, number>());
  const childrenByNodeKey = new Map<string | symbol, TreeNodeOptions[]>();

  const getTimestampForNode = (key: string | symbol) => nodeTimestamps.get(key);

  const getChildrenForNode = (nodeKey: string | symbol) =>
    childrenByNodeKey.get(nodeKey);

  const nodeIsLoaded = (key: string): boolean => nodeTimestamps.has(key);

  const refreshAllState = () => {
    nodeTimestamps.clear();
    childrenByNodeKey.clear();
  };

  const clearStateForNode = (key: string | symbol) => {
    nodeTimestamps.delete(key);
    if (childrenByNodeKey.has(key)) {
      const children = childrenByNodeKey.get(key);
      childrenByNodeKey.delete(key);
      if (children) {
        for (const child of children) {
          clearStateForNode(child.nodeKey as string | symbol);
        }
      }
    }
  };

  const setStateForNode = (
    nodeKey: NodeKey | symbol,
    children: TreeNodeOptions[],
    timestamp: number | null,
  ) => {
    if (timestamp !== null) {
      nodeTimestamps.set(nodeKey as string, timestamp);
    }
    childrenByNodeKey.set(nodeKey as string, children);
    for (const child of children) {
      if (child.hasChildren && child.children) {
        childrenByNodeKey.set(child.nodeKey as string, child.children);
      }
    }
  };

  return {
    getTimestampForNode,
    getChildrenForNode,
    nodeIsLoaded,
    clearStateForNode,
    setStateForNode,
    refreshAllState,
  };
};
