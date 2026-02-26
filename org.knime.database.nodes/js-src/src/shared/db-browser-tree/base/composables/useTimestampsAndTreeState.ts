import { type Ref, nextTick, reactive } from "vue";

import type { NodeKey, Tree, TreeNodeOptions } from "@knime/virtual-tree";

import type { DBTreeNodeOptions } from "../DBBrowserNode.vue";
import type { Result } from "../backend";

type ResolvedChildren = {
  children: DBTreeNodeOptions[];
  timestamp: number | null;
};

export const useTimestampsAndTreeState = (
  treeNodes: Ref<TreeNodeOptions[]>,
  treeRef: Ref<InstanceType<typeof Tree> | undefined>,
  resultToChildrenAndTimestamp: <T>(
    result: Result<T>,
    dataToNodes: (data: T) => DBTreeNodeOptions[],
    emptyLabel: string,
  ) => ResolvedChildren,
) => {
  const nodeTimestamps = reactive(new Map<string, number>());
  const childrenByNodeKey = new Map<string, TreeNodeOptions[]>();

  const getTimestampForNode = (key: string): number | undefined =>
    nodeTimestamps.get(key);

  const nodeIsLoaded = (key: string): boolean => nodeTimestamps.has(key);

  const clearAllState = () => {
    nodeTimestamps.clear();
    childrenByNodeKey.clear();
  };

  const clearStateForNode = (key: string) => {
    nodeTimestamps.delete(key);
    childrenByNodeKey.delete(key);
  };

  const setStateForNode = (
    nodeKey: NodeKey,
    { children, timestamp }: ResolvedChildren,
  ) => {
    if (timestamp) {
      nodeTimestamps.set(nodeKey as string, timestamp);
    }
    childrenByNodeKey.set(nodeKey as string, children);
    for (const child of children) {
      if (child.hasChildren && child.children) {
        childrenByNodeKey.set(child.nodeKey as string, child.children);
      }
    }
  };

  const resolveResultToChildren = <T, R extends TreeNodeOptions>(
    result: Result<T>,
    dataToNodes: (data: T) => R[],
    emptyLabel: string,
  ) => {
    const resolvedResult = resultToChildrenAndTimestamp(
      result,
      dataToNodes as (data: T) => DBTreeNodeOptions[],
      emptyLabel,
    );
    return {
      ...resolvedResult,
      setForNodeKey: (nodeKey: NodeKey) =>
        setStateForNode(nodeKey, resolvedResult),
    };
  };

  const addDescendants = (node: TreeNodeOptions) => {
    if (childrenByNodeKey.has(node.nodeKey as string)) {
      if (node.children) {
        return; // Children are already set, do nothing
      }
      const existingChildren = childrenByNodeKey.get(node.nodeKey as string)!;
      node.children = existingChildren;
      for (const child of existingChildren) {
        addDescendants(child);
      }
    }
  };

  const refreshTree = () => {
    const base = treeNodes.value;
    for (const node of base) {
      addDescendants(node);
    }
    treeNodes.value = [...base];
  };

  const expandNodeIfChildrenExist = async (node: TreeNodeOptions) => {
    if (childrenByNodeKey.has(node.nodeKey as string)) {
      treeRef.value?.toggleExpand(node.nodeKey, true);
      for (const child of childrenByNodeKey.get(node.nodeKey as string)!) {
        await expandNodeIfChildrenExist(child);
        await nextTick();
      }
    }
  };

  const expandTreeForAllFetchedLevels = async () => {
    for (const node of treeNodes.value) {
      await expandNodeIfChildrenExist(node);
    }
  };

  return {
    getTimestampForNode,
    nodeIsLoaded,
    clearAllState,
    clearStateForNode,
    resolveResultToChildren,
    refreshTree,
    expandTreeForAllFetchedLevels,
  };
};
