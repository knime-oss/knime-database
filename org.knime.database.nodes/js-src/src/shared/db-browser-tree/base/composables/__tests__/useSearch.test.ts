import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises } from "@vue/test-utils";

import type { TreeNodeOptions } from "@knime/virtual-tree";

import { useSearch } from "../useSearch";

const makeNode = (
  name: string,
  {
    matchableBySearch = true,
    continueSearchForChildren = true,
    children,
  }: {
    matchableBySearch?: boolean;
    continueSearchForChildren?: boolean;
    children?: TreeNodeOptions[];
  } = {},
): TreeNodeOptions =>
  ({
    nodeKey: name,
    name,
    hasChildren: Boolean(children?.length),
    matchableBySearch,
    continueSearchForChildren,
    ...(children ? { children } : {}),
  }) as TreeNodeOptions;

const TREE: TreeNodeOptions[] = [
  makeNode("schema1", {
    children: [
      makeNode("Tables", {
        matchableBySearch: false,
        children: [
          makeNode("customers", { continueSearchForChildren: false }),
          makeNode("orders", { continueSearchForChildren: false }),
        ],
      }),
      makeNode("Views", {
        matchableBySearch: false,
        children: [
          makeNode("customer_summary", { continueSearchForChildren: false }),
        ],
      }),
    ],
  }),
  makeNode("schema2", {
    children: [
      makeNode("Tables", {
        matchableBySearch: false,
        children: [makeNode("products", { continueSearchForChildren: false })],
      }),
    ],
  }),
];

describe("useSearch", () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  const setup = (treeNodes: TreeNodeOptions[] = TREE) => {
    const handleFetchAll = vi.fn(() => Promise.resolve());
    const stopFetchAll = vi.fn();
    const getAllTreeNodes = vi.fn(() => Promise.resolve(treeNodes));
    const setNewTreeNodes = vi.fn();
    const expandTree = vi.fn(() => Promise.resolve());

    const { searchQuery } = useSearch({
      handleFetchAll,
      stopFetchAll,
      getAllTreeNodes,
      setNewTreeNodes,
      expandTree,
    });

    return {
      searchQuery,
      handleFetchAll,
      stopFetchAll,
      getAllTreeNodes,
      setNewTreeNodes,
      expandTree,
    };
  };

  it("returns a searchQuery ref initialized to empty string", () => {
    const { searchQuery } = setup();
    expect(searchQuery.value).toBe("");
  });

  describe("when search query becomes non-empty", () => {
    it("calls handleFetchAll", async () => {
      const { searchQuery, handleFetchAll } = setup();

      searchQuery.value = "cust";
      await flushPromises();

      expect(handleFetchAll).toHaveBeenCalledOnce();
    });

    it("filters and updates the tree after debounce", async () => {
      const { searchQuery, setNewTreeNodes, expandTree } = setup();

      searchQuery.value = "orders";
      await flushPromises();
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      expect(setNewTreeNodes).toHaveBeenCalledOnce();
      const filtered = setNewTreeNodes.mock.calls[0][0] as TreeNodeOptions[];
      expect(filtered).toHaveLength(1);
      expect(filtered[0].name).toBe("schema1");
      const tablesFolder = filtered[0].children![0];
      expect(tablesFolder.name).toBe("Tables");
      expect(tablesFolder.children).toHaveLength(1);
      expect(tablesFolder.children![0].name).toBe("orders");

      expect(expandTree).toHaveBeenCalledOnce();
    });

    it("throttles the filter — fires immediately and once more after the interval", async () => {
      const { searchQuery, setNewTreeNodes } = setup();

      searchQuery.value = "c";
      await flushPromises();
      searchQuery.value = "cu";
      await flushPromises();
      searchQuery.value = "cus";
      await flushPromises();

      expect(setNewTreeNodes).toHaveBeenCalledTimes(1);
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();
      // Leading fires on "c", trailing fires with final value "cus"
      expect(setNewTreeNodes).toHaveBeenCalledTimes(2);
      const filtered = setNewTreeNodes.mock.calls[1][0] as TreeNodeOptions[];
      // "cus" matches "customers" and "customer_summary"
      expect(filtered).toHaveLength(1);
      expect(filtered[0].name).toBe("schema1");
    });
  });

  describe("filtering logic", () => {
    it("matches nodes case-insensitively", async () => {
      const { searchQuery, setNewTreeNodes } = setup();

      searchQuery.value = "ORDERS";
      await flushPromises();
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      const filtered = setNewTreeNodes.mock.calls[0][0] as TreeNodeOptions[];
      expect(filtered).toHaveLength(1);
      const tables = filtered[0].children![0];
      expect(tables.children).toHaveLength(1);
      expect(tables.children![0].name).toBe("orders");
    });

    it("does not match nodes with matchableBySearch=false", async () => {
      const { searchQuery, setNewTreeNodes } = setup();

      // "Tables" and "Views" are folder nodes with matchableBySearch=false
      searchQuery.value = "Tables";
      await flushPromises();
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      const filtered = setNewTreeNodes.mock.calls[0][0] as TreeNodeOptions[];
      expect(filtered).toHaveLength(0);
    });

    it("does not recurse into nodes with continueSearchForChildren=false", async () => {
      const tree: TreeNodeOptions[] = [
        makeNode("schema", {
          children: [
            makeNode("Tables", {
              matchableBySearch: false,
              children: [
                makeNode("users", {
                  continueSearchForChildren: false,
                  children: [
                    makeNode("username", {
                      matchableBySearch: false,
                      continueSearchForChildren: false,
                    }),
                  ],
                }),
              ],
            }),
          ],
        }),
      ];

      const { searchQuery, setNewTreeNodes } = setup(tree);

      // "username" is a child of a node with continueSearchForChildren=false
      searchQuery.value = "username";
      await flushPromises();
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      const filtered = setNewTreeNodes.mock.calls[0][0] as TreeNodeOptions[];
      expect(filtered).toHaveLength(0);
    });

    it("includes ancestor path for matching descendants", async () => {
      const { searchQuery, setNewTreeNodes } = setup();

      searchQuery.value = "products";
      await flushPromises();
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      const filtered = setNewTreeNodes.mock.calls[0][0] as TreeNodeOptions[];
      expect(filtered).toHaveLength(1);
      expect(filtered[0].name).toBe("schema2");
      expect(filtered[0].children![0].name).toBe("Tables");
      expect(filtered[0].children![0].children![0].name).toBe("products");
    });

    it("shows matching node with only filtered children", async () => {
      const { searchQuery, setNewTreeNodes } = setup();

      // "schema1" matches directly — but should only show filtered children
      searchQuery.value = "schema1";
      await flushPromises();
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      const filtered = setNewTreeNodes.mock.calls[0][0] as TreeNodeOptions[];
      expect(filtered).toHaveLength(1);
      expect(filtered[0].name).toBe("schema1");
      // No children match "schema1", so children should be empty
      expect(filtered[0].children).toHaveLength(0);
    });

    it("returns empty array when nothing matches", async () => {
      const { searchQuery, setNewTreeNodes } = setup();

      searchQuery.value = "nonexistent";
      await flushPromises();
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      const filtered = setNewTreeNodes.mock.calls[0][0] as TreeNodeOptions[];
      expect(filtered).toHaveLength(0);
    });
  });

  describe("when search query is cleared", () => {
    it("calls stopFetchAll and restores the full tree", async () => {
      const { searchQuery, stopFetchAll, setNewTreeNodes, expandTree } =
        setup();

      // First set a search query
      searchQuery.value = "orders";
      await flushPromises();
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      setNewTreeNodes.mockClear();
      expandTree.mockClear();

      // Clear the search
      searchQuery.value = "";
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      expect(stopFetchAll).toHaveBeenCalledOnce();
      expect(setNewTreeNodes).toHaveBeenCalledOnce();
      // Full unfiltered tree should be restored
      const restored = setNewTreeNodes.mock.calls[0][0] as TreeNodeOptions[];
      expect(restored).toHaveLength(2);
      // expandTree should NOT be called when clearing
      expect(expandTree).not.toHaveBeenCalled();
    });
  });
});
