import { describe, expect, it, vi } from "vitest";
import { ref } from "vue";

import type { Tree, TreeNodeOptions } from "@knime/virtual-tree";

import type { DBTreeNodeOptions } from "../../DBBrowserNode.vue";
import type { Result } from "../../backend";
import { useTimestampsAndTreeState } from "../useTimestampsAndTreeState";

// Minimal resultToChildrenAndTimestamp that passes data through
const resultToChildrenAndTimestamp = <T>(
  result: Result<T>,
  dataToNodes: (data: T) => DBTreeNodeOptions[],
  _emptyLabel: string,
) => ({
  children: result.errorMessage ? [] : dataToNodes(result.data!),
  timestamp: result.fetchedAt,
});

const makeNode = (nodeKey: string): TreeNodeOptions =>
  ({ nodeKey, name: nodeKey, hasChildren: true }) as TreeNodeOptions;

const successResult = <T>(data: T): Result<T> => ({
  data,
  fetchedAt: 100,
  errorMessage: null,
  errorDetail: null,
});

describe("useTimestampsAndTreeState", () => {
  it("stores children when setForNodeKey is called and refreshTree applies them to treeNodes", () => {
    const treeNodes = ref<TreeNodeOptions[]>([makeNode("schema1")]);
    const treeRef = ref<InstanceType<typeof Tree>>();

    const { resolveResultToChildren, refreshTree } = useTimestampsAndTreeState(
      treeNodes,
      treeRef,
      resultToChildrenAndTimestamp,
    );

    const childNode = makeNode("table1");
    const { setForNodeKey } = resolveResultToChildren(
      successResult([childNode]),
      (nodes) => nodes as unknown as DBTreeNodeOptions[],
      "No items",
    );

    expect(treeNodes.value[0].children).toBeUndefined();

    setForNodeKey("schema1");
    refreshTree();

    expect(treeNodes.value[0].children).toEqual([childNode]);
  });

  it("expands all nodes for which data has been stored when expandTreeForAllFetchedLevels is called", async () => {
    const treeNodes = ref<TreeNodeOptions[]>([makeNode("schema1")]);
    const toggleExpand = vi.fn();
    const treeRef = ref({ toggleExpand } as unknown as InstanceType<
      typeof Tree
    >);

    const {
      resolveResultToChildren,
      refreshTree,
      expandTreeForAllFetchedLevels,
    } = useTimestampsAndTreeState(
      treeNodes,
      treeRef,
      resultToChildrenAndTimestamp,
    );

    const childNode = { ...makeNode("table1"), hasChildren: false };
    const { setForNodeKey } = resolveResultToChildren(
      successResult([childNode]),
      (nodes) => nodes as unknown as DBTreeNodeOptions[],
      "No items",
    );

    setForNodeKey("schema1");
    refreshTree();

    await expandTreeForAllFetchedLevels();

    expect(toggleExpand).toHaveBeenCalledWith("schema1", true);
  });
});
