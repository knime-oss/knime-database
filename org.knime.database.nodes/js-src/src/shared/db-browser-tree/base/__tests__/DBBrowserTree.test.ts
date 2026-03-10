/* eslint-disable max-lines */
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { VueWrapper, flushPromises, mount } from "@vue/test-utils";

import {
  KdsEmptyState,
  KdsLoadingSpinner,
  KdsSearchInput,
} from "@knime/kds-components";
import {
  type BaseTreeNode,
  type LoadDataFunc,
  Tree,
  type TreeNodeOptions,
} from "@knime/virtual-tree";

import DBBrowserErrorNode from "../DBBrowserErrorNode.vue";
import DBBrowserNode from "../DBBrowserNode.vue";
import DBBrowserTree from "../DBBrowserTree.vue";
import ReloadButton from "../ReloadButton.vue";
import type { Column, DBBrowserTreeAPI, Table } from "../backend";

const NO_RELOAD_TIMESTAMP = new Date(2000, 0, 1).getTime();
const RELOAD_TIMESTAMP = NO_RELOAD_TIMESTAMP + 1000 * 60; // +1 min

const DEFAULT_CATALOGS = ["catalog1", "catalog2"];
const DEFAULT_SCHEMAS = ["schema1", "schema2"];
const DEFAULT_TABLES: Table[] = [
  {
    name: "table1",
    type: "TABLE",
    insertionText: "table1",
    containingSchema: "",
    containingCatalog: "",
  },
  {
    name: "view1",
    type: "VIEW",
    insertionText: "view1",
    containingSchema: "",
    containingCatalog: "",
  },
];
const DEFAULT_COLUMNS: Column[] = [
  {
    name: "column1",
    alias: null,
    type: { knimeTypeId: "string", sqlType: "VARCHAR" },
    insertionText: "column1",
  },
  {
    name: "column2",
    alias: null,
    type: { knimeTypeId: "integer", sqlType: "INT" },
    insertionText: "column2",
  },
];

const highlightAddMock = vi.fn();
const highlightClearMock = vi.fn();
const highlightConstructorMock = vi.fn(() => ({
  add: highlightAddMock,
  clear: highlightClearMock,
}));
global.Highlight = highlightConstructorMock as unknown as typeof Highlight;
const cssHighlightSetMock = vi.fn();
global.CSS = {
  // @ts-expect-error - Need to mock the constructor function for CSS.HighlightSet
  highlights: {
    set: cssHighlightSetMock,
  },
};

describe("DBBrowserTree", () => {
  const successResult = <T>(data: T, forceReload: boolean = false) =>
    Promise.resolve({
      data,
      fetchedAt: forceReload ? RELOAD_TIMESTAMP : NO_RELOAD_TIMESTAMP,
      errorMessage: null,
      errorDetail: null,
    });

  /** Sets up a mock backend with the given data. */
  const setupBackend = ({
    catalogs,
    schemas,
    tables,
    columns,
  }: {
    catalogs?: string[] | null;
    schemas?: string[];
    tables?: Table[];
    columns?: Column[];
  }): DBBrowserTreeAPI => ({
    getCatalogs: vi.fn((forceReload) =>
      successResult(
        catalogs === undefined ? DEFAULT_CATALOGS : catalogs,
        forceReload,
      ),
    ),
    getSchemas: vi.fn((_, forceReload) =>
      successResult(schemas ?? DEFAULT_SCHEMAS, forceReload),
    ),
    getTables: vi.fn((_, __, ___, forceReload) =>
      successResult(tables ?? DEFAULT_TABLES, forceReload),
    ),
    getColumns: vi.fn((_, __, ___, forceReload) =>
      successResult(columns ?? DEFAULT_COLUMNS, forceReload),
    ),
    startFetchAllTables: vi.fn(() =>
      Promise.resolve({
        data: 0,
        fetchedAt: NO_RELOAD_TIMESTAMP,
        errorMessage: null,
        errorDetail: null,
      }),
    ),
    pollFetchAllTables: vi.fn(() =>
      Promise.resolve({ processedSchemaCount: 0, schemas: null }),
    ),
    stopFetchAllTables: vi.fn(() => Promise.resolve()),
  });

  /** Mounts the component and waits for loading to complete */
  const doMount = async (
    backend: DBBrowserTreeAPI,
    interactionMode: "table-selection" | "drag-drop" = "drag-drop",
    allowViews: boolean = true,
  ) => {
    const wrapper = mount(DBBrowserTree, {
      props: { backend, interactionMode, allowViews },
    });
    // Wait for onMounted async operations to complete
    await flushPromises();

    // Helper for expanding tree nodes
    const treeComponent = wrapper.findComponent(Tree);
    const expandTreeNode = async (
      keyOrNode: string | VueWrapper<InstanceType<typeof DBBrowserNode>>,
    ) => {
      const key =
        typeof keyOrNode === "string" ? keyOrNode : keyOrNode.props().node.key;
      treeComponent.vm.toggleExpand(key, true);
      await flushPromises();
    };

    return { wrapper, treeComponent, expandTreeNode };
  };

  const getLoadDataFunction = (wrapper: ReturnType<typeof mount>) => {
    const treeComponent = wrapper.findComponent({ name: "Tree" });
    return treeComponent.props("loadData") as (
      ...args: Parameters<LoadDataFunc>
    ) => Promise<void>;
  };

  /*
   * Create a base tree node from the given options to reproduce
   * the inputs of the loadData function.
   * Properties that are not relevant for the tests are omitted.
   */
  const baseTreeNodeFromOptions = (
    options: TreeNodeOptions,
    parentKeys: string[],
  ): BaseTreeNode =>
    ({
      key: options.nodeKey,
      name: options.name,
      level: parentKeys.length,
      parentKeys,
      origin: options,
    }) as BaseTreeNode;

  describe("lazy loading of tree nodes", () => {
    it("should load correct level data without catalogs", async () => {
      const backend = setupBackend({ catalogs: null });
      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Component should detect no catalogs and set supportsCatalogs=false
      expect(wrapper.vm.supportsCatalogs).toBe(false);

      // Level 0: Schema → getTables (no catalogs)
      const schemaNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const schemaCallback = vi.fn();
      await loadData(schemaNode, schemaCallback);
      expect(backend.getTables).toHaveBeenCalledWith(
        null,
        schemaNode.name,
        true,
        false,
      );

      // Use actual returned table data for next level
      const returnedTableNodes = schemaCallback.mock
        .calls[0][0] as TreeNodeOptions[];
      const tablesContainer = returnedTableNodes.find(
        (node) => node.name === "Tables",
      );
      expect(tablesContainer?.children).toBeDefined();

      const firstTableNode = tablesContainer!.children![0] as TreeNodeOptions;
      const tableNode = baseTreeNodeFromOptions(firstTableNode, [
        schemaNode.key as string,
        tablesContainer!.nodeKey as string,
      ]);

      const tableCallback = vi.fn();
      await loadData(tableNode, tableCallback);
      expect(backend.getColumns).toHaveBeenCalledWith(
        null,
        schemaNode.name,
        tableNode.name,
        false,
      );
    });

    it("should load correct level data with catalogs", async () => {
      const backend = setupBackend({});
      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Component should detect catalogs and set supportsCatalogs=true
      expect(wrapper.vm.supportsCatalogs).toBe(true);

      // Level 0: Catalog → getSchemas
      const catalogNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const catalogCallback = vi.fn();
      await loadData(catalogNode, catalogCallback);
      expect(backend.getSchemas).toHaveBeenCalledWith(catalogNode.name, false);

      // Use actual returned schema data for next level
      const returnedSchemaNodes = catalogCallback.mock
        .calls[0][0] as TreeNodeOptions[];
      const firstSchemaNode = returnedSchemaNodes[0];
      const schemaNode = baseTreeNodeFromOptions(firstSchemaNode, [
        catalogNode.name,
      ]);

      const schemaCallback = vi.fn();
      await loadData(schemaNode, schemaCallback);
      expect(backend.getTables).toHaveBeenCalledWith(
        catalogNode.name,
        schemaNode.name,
        true,
        false,
      );

      // Use actual returned table data for next level
      const returnedTableNodes = schemaCallback.mock
        .calls[0][0] as TreeNodeOptions[];
      const tablesContainer = returnedTableNodes.find(
        (node) => node.name === "Tables",
      );
      const firstTableNode = tablesContainer!.children![0] as TreeNodeOptions;
      const tableNode = baseTreeNodeFromOptions(firstTableNode, [
        catalogNode.name,
        schemaNode.name,
        "tables",
      ]);

      const tableCallback = vi.fn();
      await loadData(tableNode, tableCallback);
      expect(backend.getColumns).toHaveBeenCalledWith(
        catalogNode.name,
        schemaNode.name,
        tableNode.name,
        false,
      );
    });

    it("should not load views if view selection is not allowed", async () => {
      const backend = setupBackend({});
      const { wrapper } = await doMount(backend, "table-selection", false);
      const loadData = getLoadDataFunction(wrapper);
      // Load tables for a schema
      const catalogNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const catalogCallback = vi.fn();
      await loadData(catalogNode, catalogCallback);
      const returnedSchemaNodes = catalogCallback.mock
        .calls[0][0] as TreeNodeOptions[];
      const firstSchemaNode = returnedSchemaNodes[0];
      const schemaNode = baseTreeNodeFromOptions(firstSchemaNode, [
        catalogNode.name,
      ]);
      const schemaCallback = vi.fn();
      await loadData(schemaNode, schemaCallback);
      expect(backend.getTables).toHaveBeenCalledWith(
        catalogNode.name,
        schemaNode.name,
        false, // includeViews = false
        false,
      );
    });

    it("should throw error for unexpected node levels", async () => {
      const backend = setupBackend({});
      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);
      const mockCallback = vi.fn();

      // Invalid level 5
      const invalidNode = baseTreeNodeFromOptions(
        { nodeKey: "invalid", name: "invalid" } as TreeNodeOptions,
        ["a", "b", "c", "d", "e"], // 5 parents = level 5
      );

      await expect(loadData(invalidNode, mockCallback)).rejects.toThrow(
        "Unexpected node level: 5",
      );
    });
  });

  describe("component initialization", () => {
    it("should initialize with catalog support when getCatalogs returns array", async () => {
      const backend = setupBackend({ catalogs: ["prod_db", "test_db"] });

      const { wrapper } = await doMount(backend);

      // Component should detect catalogs and configure accordingly
      expect(backend.getCatalogs).toHaveBeenCalledOnce();
      expect(wrapper.vm.supportsCatalogs).toBe(true);
      expect(wrapper.vm.treeNodes).toHaveLength(2);
      expect(wrapper.vm.treeNodes[0].name).toBe("prod_db");
      expect(wrapper.vm.treeNodes[1].name).toBe("test_db");
    });

    it("should initialize without catalog support when getCatalogs returns null", async () => {
      const backend = setupBackend({ catalogs: null });

      const { wrapper } = await doMount(backend);

      // Component should detect no catalogs and load schemas directly
      expect(backend.getCatalogs).toHaveBeenCalledOnce();
      expect(backend.getSchemas).toHaveBeenCalledWith(null, false);
      expect(wrapper.vm.supportsCatalogs).toBe(false);
      expect(wrapper.vm.treeNodes).toHaveLength(2);
      expect(wrapper.vm.treeNodes[0].name).toBe("schema1");
      expect(wrapper.vm.treeNodes[1].name).toBe("schema2");
    });
  });

  describe("data transformation logic", () => {
    it("should separate tables and views into correct folder structures", async () => {
      const mixedTables = [
        {
          name: "users",
          type: "TABLE" as const,
          insertionText: "users",
          containingSchema: "",
          containingCatalog: "",
        },
        {
          name: "orders",
          type: "TABLE" as const,
          insertionText: "orders",
          containingSchema: "",
          containingCatalog: "",
        },
        {
          name: "user_summary",
          type: "VIEW" as const,
          insertionText: "user_summary",
          containingSchema: "",
          containingCatalog: "",
        },
        {
          name: "sales_view",
          type: "VIEW" as const,
          insertionText: "sales_view",
          containingSchema: "",
          containingCatalog: "",
        },
      ] satisfies Table[];

      const backend = setupBackend({
        catalogs: null,
        tables: mixedTables,
      });

      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Load tables for a schema
      const schemaNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const callback = vi.fn();
      await loadData(schemaNode, callback);

      const returnedNodes = callback.mock.calls[0][0] as TreeNodeOptions[];

      // Should create both Table and View folders
      expect(returnedNodes).toHaveLength(2);

      const tablesFolder = returnedNodes.find((node) => node.name === "Tables");
      const viewsFolder = returnedNodes.find((node) => node.name === "Views");

      expect(tablesFolder?.children).toHaveLength(2);
      expect(viewsFolder?.children).toHaveLength(2);

      // Verify correct separation
      expect(tablesFolder?.children?.[0]).toMatchObject({ name: "users" });
      expect(tablesFolder?.children?.[1]).toMatchObject({ name: "orders" });
      expect(viewsFolder?.children?.[0]).toMatchObject({
        name: "user_summary",
      });
      expect(viewsFolder?.children?.[1]).toMatchObject({ name: "sales_view" });
    });

    it("should only create folders that have content", async () => {
      const tablesOnly = [
        {
          name: "users",
          type: "TABLE" as const,
          insertionText: "users",
          containingSchema: "",
          containingCatalog: "",
        },
      ] satisfies Table[];

      const backend = setupBackend({
        catalogs: null,
        tables: tablesOnly,
      });

      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      const schemaNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const callback = vi.fn();
      await loadData(schemaNode, callback);

      const returnedNodes = callback.mock.calls[0][0] as TreeNodeOptions[];

      // Should only create Table folder, no empty View folder
      expect(returnedNodes).toHaveLength(1);
      expect(returnedNodes[0].name).toBe("Tables");
      expect(returnedNodes[0].children).toHaveLength(1);
    });

    it("should preserve insertionText for drag and drop", async () => {
      const backend = setupBackend({});
      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Load down to column level to check insertionText preservation
      const catalogNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const schemaCallback = vi.fn();
      await loadData(catalogNode, schemaCallback);

      const schemaNodes = schemaCallback.mock.calls[0][0] as TreeNodeOptions[];
      const schemaNode = baseTreeNodeFromOptions(schemaNodes[0], [
        catalogNode.name,
      ]);

      const tableCallback = vi.fn();
      await loadData(schemaNode, tableCallback);

      const tableNodes = tableCallback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Tables");
      const tableNode = baseTreeNodeFromOptions(
        tablesFolder!.children![0] as TreeNodeOptions,
        [catalogNode.name, schemaNode.name, "tables"],
      );

      const columnCallback = vi.fn();
      await loadData(tableNode, columnCallback);

      const columnNodes = columnCallback.mock.calls[0][0] as TreeNodeOptions[];

      // Every column should have insertionText for drag/drop
      columnNodes.forEach((column) => {
        expect((column as any).insertionText).toBeDefined();
        expect(typeof (column as any).insertionText).toBe("string");
      });
    });
  });

  describe("empty data scenarios", () => {
    it("should show empty label there are no schemas", async () => {
      const backend = setupBackend({
        catalogs: null,
        schemas: [],
      });

      const { wrapper } = await doMount(backend);

      // Should load successfully and show empty placeholder node
      expect(backend.getCatalogs).toHaveBeenCalledOnce();
      expect(backend.getSchemas).toHaveBeenCalledWith(null, false);
      expect(wrapper.vm.supportsCatalogs).toBe(false);

      expect(wrapper.vm.treeNodes.length).toBe(1);
      expect(wrapper.vm.treeNodes[0]).toMatchObject({
        name: "No schemas",
        customSlot: "empty-node",
      });
    });

    it("should show empty label if there are no tables", async () => {
      const backend = setupBackend({
        catalogs: null,
        tables: [],
      });

      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Try to load tables for a schema
      const schemaNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const callback = vi.fn();
      await loadData(schemaNode, callback);

      // Should return empty array, no folders created
      expect(backend.getTables).toHaveBeenCalledWith(
        null,
        "schema1",
        true,
        false,
      );
      const returnedNodes = callback.mock.calls[0][0] as TreeNodeOptions[];
      expect(returnedNodes.length).toBe(1);
      expect(returnedNodes[0]).toMatchObject({
        name: "No tables or views",
        customSlot: "empty-node",
      });
    });

    it("should show empty label if there are no columns", async () => {
      const backend = setupBackend({
        catalogs: null,
        columns: [],
      });

      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Load to table level first
      const schemaNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const tableCallback = vi.fn();
      await loadData(schemaNode, tableCallback);

      const tableNodes = tableCallback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Tables");
      const tableNode = baseTreeNodeFromOptions(
        tablesFolder!.children![0] as TreeNodeOptions,
        [schemaNode.name, "tables"],
      );

      // Try to load columns for the table
      const columnCallback = vi.fn();
      await loadData(tableNode, columnCallback);

      // Should return empty array
      expect(backend.getColumns).toHaveBeenCalledWith(
        null,
        "schema1",
        "table1",
        false,
      );
      const returnedNodes = columnCallback.mock
        .calls[0][0] as TreeNodeOptions[];
      expect(returnedNodes.length).toBe(1);
      expect(returnedNodes[0]).toMatchObject({
        name: "No columns",
        customSlot: "empty-node",
      });
    });

    it("should handle empty catalog list by falling back to schemas", async () => {
      const backend = setupBackend({
        catalogs: [],
      });

      const { wrapper } = await doMount(backend);

      // Should treat empty catalog array same as null - no catalog support
      expect(backend.getCatalogs).toHaveBeenCalledOnce();
      expect(backend.getSchemas).toHaveBeenCalledWith(null, false);
      expect(wrapper.vm.supportsCatalogs).toBe(false);
      expect(wrapper.vm.treeNodes).toHaveLength(2); // Should load schemas directly
    });
  });

  describe("node key generation edge cases", () => {
    it("should generate correct keys with null catalog", async () => {
      const backend = setupBackend({ catalogs: null });
      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Check schema node key format without catalog
      const schemaNode = wrapper.vm.treeNodes[0];
      expect(schemaNode.nodeKey).toBe("_schema1");

      // Check table node key format
      const callback = vi.fn();
      await loadData(baseTreeNodeFromOptions(schemaNode, []), callback);

      const tableNodes = callback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Tables");
      const tableNode = tablesFolder!.children![0] as TreeNodeOptions;

      expect(tableNode.nodeKey).toBe("_schema1_table_table1");
    });

    it("should generate correct keys with catalog", async () => {
      const backend = setupBackend({});
      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Check catalog node key format
      const catalogNode = wrapper.vm.treeNodes[0];
      expect(catalogNode.nodeKey).toBe("catalog1");

      // Check schema node key format with catalog
      const schemaCallback = vi.fn();
      await loadData(baseTreeNodeFromOptions(catalogNode, []), schemaCallback);

      const schemaNodes = schemaCallback.mock.calls[0][0] as TreeNodeOptions[];
      const schemaNode = schemaNodes[0];
      expect(schemaNode.nodeKey).toBe("catalog1_schema1");

      // Check table node key format with catalog
      const tableCallback = vi.fn();
      await loadData(
        baseTreeNodeFromOptions(schemaNode, [catalogNode.name]),
        tableCallback,
      );

      const tableNodes = tableCallback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Tables");
      const tableNode = tablesFolder!.children![0] as TreeNodeOptions;

      expect(tableNode.nodeKey).toBe("catalog1_schema1_table_table1");
    });

    it("should generate correct column keys", async () => {
      const backend = setupBackend({ catalogs: null });
      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Load to column level
      const schemaNode = baseTreeNodeFromOptions(wrapper.vm.treeNodes[0], []);
      const tableCallback = vi.fn();
      await loadData(schemaNode, tableCallback);

      const tableNodes = tableCallback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Tables");
      const tableNode = baseTreeNodeFromOptions(
        tablesFolder!.children![0] as TreeNodeOptions,
        [schemaNode.name, "tables"],
      );

      const columnCallback = vi.fn();
      await loadData(tableNode, columnCallback);

      const columnNodes = columnCallback.mock.calls[0][0] as TreeNodeOptions[];

      // Check column key format
      expect(columnNodes[0].nodeKey).toBe("_schema1_table1_column1");
      expect(columnNodes[1].nodeKey).toBe("_schema1_table1_column2");
    });

    it("should handle special characters in names", async () => {
      const specialSchemas = [
        "schema-with-dashes",
        "schema_with_underscores",
        "schema.with.dots",
        "schema with spaces",
      ];
      const backend = setupBackend({
        catalogs: null,
        schemas: specialSchemas,
      });

      const { wrapper } = await doMount(backend);

      // Should generate keys correctly even with special characters
      expect(wrapper.vm.treeNodes).toHaveLength(4);
      expect(wrapper.vm.treeNodes[0].nodeKey).toBe("_schema-with-dashes");
      expect(wrapper.vm.treeNodes[1].nodeKey).toBe("_schema_with_underscores");
      expect(wrapper.vm.treeNodes[2].nodeKey).toBe("_schema.with.dots");
      expect(wrapper.vm.treeNodes[3].nodeKey).toBe("_schema with spaces");
    });
  });

  describe("re-loading nodes", () => {
    it("sets the timestamp retuned by the backend in catalog nodes", async () => {
      const backend = setupBackend({});
      const { wrapper, expandTreeNode } = await doMount(backend);
      const catalogNode = wrapper.findComponent(DBBrowserNode);

      // Did not load the tables yet
      expect(catalogNode.props().timestamp).toBeNull();

      // Expand schema to load tables and set timestamp
      await expandTreeNode(catalogNode);

      // Expect the backend getSchemas to have been called with forceReload=false
      expect(backend.getSchemas).toHaveBeenLastCalledWith(
        catalogNode.props().node.name,
        false, // forceReload
      );

      // After loading tables, the timestamp prop should be set (without force reload)
      expect(catalogNode.props().timestamp).toBe(NO_RELOAD_TIMESTAMP);

      // Trigger a re-load by emitting the event from the DBBrowserNode
      catalogNode.vm.$emit("reload");
      await flushPromises();

      // Expect the backend getSchemas to have been called with forceReload=true
      expect(backend.getSchemas).toHaveBeenLastCalledWith(
        catalogNode.props().node.name,
        true, // forceReload
      );

      // Now the timestamp prop should be updated to the re-load timestamp
      expect(catalogNode.props().timestamp).toBe(RELOAD_TIMESTAMP);
    });

    it("sets the timestamp retuned by the backend in shema nodes", async () => {
      const backend = setupBackend({ catalogs: null });
      const { wrapper, expandTreeNode } = await doMount(backend);
      const schemaNode = wrapper.findComponent(DBBrowserNode);

      // Did not load the tables yet
      expect(schemaNode.props().timestamp).toBeNull();

      // Expand schema to load tables and set timestamp
      await expandTreeNode(schemaNode);

      // Expect the backend getTables to have been called with forceReload=false
      expect(backend.getTables).toHaveBeenLastCalledWith(
        null,
        schemaNode.props().node.name,
        true, // includeViews
        false, // forceReload
      );

      // After loading tables, the timestamp prop should be set (without force reload)
      expect(schemaNode.props().timestamp).toBe(NO_RELOAD_TIMESTAMP);

      // Trigger a re-load by emitting the event from the DBBrowserNode
      schemaNode.vm.$emit("reload");
      await flushPromises();

      // Expect the backend getTables to have been called with forceReload=true
      expect(backend.getTables).toHaveBeenLastCalledWith(
        null,
        schemaNode.props().node.name,
        true, // includeViews
        true, // forceReload
      );

      // Now the timestamp prop should be updated to the re-load timestamp
      expect(schemaNode.props().timestamp).toBe(RELOAD_TIMESTAMP);
    });

    it("sets the timestamp returned by the backend in table nodes", async () => {
      const backend = setupBackend({ catalogs: null });
      const { wrapper, expandTreeNode } = await doMount(backend);

      // First load tables for the schema to populate the data
      const schemaNode = wrapper.findComponent(DBBrowserNode);
      await expandTreeNode(schemaNode);

      // Find the table node (needs to expand the "tables" folder)
      await expandTreeNode("_schema1_tables");
      const tableNode = wrapper
        .findAllComponents(DBBrowserNode)
        .find((comp) => comp.props().node.origin?.customSlot === "table-node");

      // Did not load the columns yet - timestamp should be null
      expect(tableNode?.props().timestamp).toBeNull();

      // Now load columns for this table to trigger timestamp update
      await expandTreeNode(tableNode!);
      expect(tableNode?.props().timestamp).toBe(NO_RELOAD_TIMESTAMP);

      // Trigger a re-load by emitting the event from the DBBrowserNode
      tableNode!.vm.$emit("reload");
      await flushPromises();

      // Expect the backend getColumns to have been called with forceReload=true
      expect(backend.getColumns).toHaveBeenLastCalledWith(
        null,
        schemaNode.props().node.name,
        tableNode!.props().node.name,
        true, // forceReload
      );

      // Now the timestamp prop should be updated to the re-load timestamp
      expect(tableNode?.props().timestamp).toBe(RELOAD_TIMESTAMP);
    });

    it("collapses the children of a node when re-loading is triggered", async () => {
      const backend = setupBackend({ catalogs: null });
      const { wrapper, treeComponent, expandTreeNode } = await doMount(backend);

      // First load tables for the schema to populate the data
      const schemaNode = wrapper.findComponent(DBBrowserNode);
      await expandTreeNode(schemaNode);

      // Find the table node (needs to expand the "tables" folder)
      await expandTreeNode("_schema1_tables");
      const tableNode = wrapper
        .findAllComponents(DBBrowserNode)
        .find((comp) => comp.props().node.origin?.customSlot === "table-node");

      // Expand the table to load columns
      await expandTreeNode(tableNode!);

      // Verify that schema, tables folder, and table are expanded
      expect(treeComponent.vm.getExpandedKeys()?.length).toBe(3);

      // Trigger a re-load by emitting the event from the DBBrowserNode
      schemaNode.vm.$emit("reload");
      await flushPromises();

      // Verify that only the schema node remains expanded, children are collapsed
      expect(treeComponent.vm.getExpandedKeys()).toEqual([
        schemaNode.props().node.key,
      ]);
    });

    it("clears timestamps of child nodes when re-loading a parent node", async () => {
      const backend = setupBackend({ catalogs: null });
      const { wrapper, expandTreeNode } = await doMount(backend);

      // First load tables for the schema to populate the data
      const schemaNode = wrapper.findComponent(DBBrowserNode);
      await expandTreeNode(schemaNode);

      // Find the table node (needs to expand the "tables" folder)
      await expandTreeNode("_schema1_tables");
      const tableNode = wrapper
        .findAllComponents(DBBrowserNode)
        .find((comp) => comp.props().node.origin?.customSlot === "table-node");

      // Now load columns for this table and set the initial timestamp
      await expandTreeNode(tableNode!);
      expect(tableNode?.props().timestamp).toBe(NO_RELOAD_TIMESTAMP);

      // Trigger a re-load of the schema
      schemaNode.vm.$emit("reload");
      await flushPromises();

      // Re-open the tables folder to find the table node again
      await expandTreeNode("_schema1_tables");
      const reloadedTableNode = wrapper
        .findAllComponents(DBBrowserNode)
        .find((comp) => comp.props().node.origin?.customSlot === "table-node");

      // The timestamp of the table node should be cleared (null)
      expect(reloadedTableNode?.props().timestamp).toBeNull();

      // Re-opening the table node should consider a new timestamp from the backend
      const NEW_RELOAD_TIMESTAMP = RELOAD_TIMESTAMP + 1000 * 60 * 2; // +2 min
      vi.mocked(backend.getColumns).mockResolvedValueOnce({
        data: DEFAULT_COLUMNS,
        fetchedAt: NEW_RELOAD_TIMESTAMP,
        errorMessage: null,
        errorDetail: null,
      });
      await expandTreeNode(reloadedTableNode!);
      expect(reloadedTableNode?.props().timestamp).toBe(NEW_RELOAD_TIMESTAMP);
    });
  });

  describe("error handling during data loading", () => {
    it("shows error when getCatalogs fails", async () => {
      const backend = setupBackend({});
      backend.getCatalogs = vi.fn(() =>
        Promise.resolve({
          data: null,
          fetchedAt: null,
          errorMessage: "Failed to fetch catalogs",
          errorDetail: "Network error",
        }),
      );

      const { wrapper } = await doMount(backend);

      // Shows error node
      const errorNode = wrapper.findComponent(DBBrowserErrorNode);
      expect(errorNode.exists()).toBe(true);

      // Error message and detail were emitted to be shown by the parent
      const loadingErrorEvents = wrapper.emitted("loading-error");
      expect(loadingErrorEvents).toEqual([
        [
          {
            errorMessage: "Failed to fetch catalogs",
            errorDetail: "Network error",
          },
        ],
      ]);
    });

    it("shows error when getSchemas fails at root", async () => {
      const backend = setupBackend({ catalogs: null });
      backend.getSchemas = vi.fn(() =>
        Promise.resolve({
          data: null,
          fetchedAt: null,
          errorMessage: "Failed to fetch schemas",
          errorDetail: "Server error",
        }),
      );

      const { wrapper } = await doMount(backend);

      // Shows error node
      const errorNode = wrapper.findComponent(DBBrowserErrorNode);
      expect(errorNode.exists()).toBe(true);

      // Error message and detail were emitted to be shown by the parent
      const loadingErrorEvents = wrapper.emitted("loading-error");
      expect(loadingErrorEvents).toEqual([
        [
          {
            errorMessage: "Failed to fetch schemas",
            errorDetail: "Server error",
          },
        ],
      ]);
    });

    it("shows error when getSchemas fails", async () => {
      const backend = setupBackend({});
      backend.getSchemas = vi.fn(() =>
        Promise.resolve({
          data: null,
          fetchedAt: null,
          errorMessage: "Failed to fetch schemas",
          errorDetail: "Timeout error",
        }),
      );

      const { wrapper, expandTreeNode } = await doMount(backend);
      // Expand first catalog to trigger schema loading
      const catalogNode = wrapper.findComponent(DBBrowserNode);
      await expandTreeNode(catalogNode);

      // Shows error node
      const errorNode = wrapper.findComponent(DBBrowserErrorNode);
      expect(errorNode.exists()).toBe(true);

      // Error message and detail were emitted to be shown by the parent
      const loadingErrorEvents = wrapper.emitted("loading-error");
      expect(loadingErrorEvents).toEqual([
        [
          {
            errorMessage: "Failed to fetch schemas",
            errorDetail: "Timeout error",
          },
        ],
      ]);
    });

    it("shows error when getTables fails", async () => {
      const backend = setupBackend({ catalogs: null });
      backend.getTables = vi.fn(() =>
        Promise.resolve({
          data: null,
          fetchedAt: null,
          errorMessage: "Failed to fetch tables",
          errorDetail: "Database error",
        }),
      );

      const { wrapper, expandTreeNode } = await doMount(backend);
      // Expand first schema to trigger table loading
      const schemaNode = wrapper.findComponent(DBBrowserNode);
      await expandTreeNode(schemaNode);

      // Shows error node
      const errorNode = wrapper.findComponent(DBBrowserErrorNode);
      expect(errorNode.exists()).toBe(true);

      // Error message and detail were emitted to be shown by the parent
      const loadingErrorEvents = wrapper.emitted("loading-error");
      expect(loadingErrorEvents).toEqual([
        [
          {
            errorMessage: "Failed to fetch tables",
            errorDetail: "Database error",
          },
        ],
      ]);
    });

    it("shows error when getColumns fails", async () => {
      const backend = setupBackend({ catalogs: null });
      backend.getColumns = vi.fn(() =>
        Promise.resolve({
          data: null,
          fetchedAt: null,
          errorMessage: "Failed to fetch columns",
          errorDetail: "Permission denied",
        }),
      );

      const { wrapper, expandTreeNode } = await doMount(backend);
      // Expand to table level to trigger column loading
      const schemaNode = wrapper.findComponent(DBBrowserNode);
      await expandTreeNode(schemaNode);
      await expandTreeNode("_schema1_tables");

      const tableNode = wrapper
        .findAllComponents(DBBrowserNode)
        .find((comp) => comp.props().node.origin?.customSlot === "table-node");
      await expandTreeNode(tableNode!);
      // Shows error node
      const errorNode = wrapper.findComponent(DBBrowserErrorNode);
      expect(errorNode.exists()).toBe(true);

      // Error message and detail were emitted to be shown by the parent
      const loadingErrorEvents = wrapper.emitted("loading-error");
      expect(loadingErrorEvents).toEqual([
        [
          {
            errorMessage: "Failed to fetch columns",
            errorDetail: "Permission denied",
          },
        ],
      ]);
    });

    it("reloads children on error node reload", async () => {
      const backend = setupBackend({});
      backend.getSchemas = vi.fn(() =>
        Promise.resolve({
          data: null,
          fetchedAt: null,
          errorMessage: "Failed to fetch schemas",
          errorDetail: "Simulated error",
        }),
      );

      const { wrapper, expandTreeNode } = await doMount(backend);
      // Expand first catalog to trigger schema loading and error
      const catalogNode = wrapper.findComponent(DBBrowserNode);
      await expandTreeNode(catalogNode);

      // Shows error node
      let errorNode = wrapper.findComponent(DBBrowserErrorNode);
      expect(errorNode.exists()).toBe(true);

      // Now mock successful schema loading on reload
      backend.getSchemas = vi.fn(() => successResult(DEFAULT_SCHEMAS, false));

      // Trigger reload from the error node
      errorNode.vm.$emit("retry");
      await flushPromises();

      // Error node should be replaced by actual schema nodes
      errorNode = wrapper.findComponent(DBBrowserErrorNode);
      expect(errorNode.exists()).toBe(false);

      const schemaNodes = wrapper
        .findAllComponents(DBBrowserNode)
        .filter((comp) =>
          DEFAULT_SCHEMAS.includes(comp.props().node.origin?.name),
        );
      expect(schemaNodes.length).toBe(DEFAULT_SCHEMAS.length);
    });
  });

  describe("search", () => {
    beforeEach(() => {
      vi.useFakeTimers();
    });

    afterEach(() => {
      vi.useRealTimers();
    });

    const setupFetchAllBackend = () => {
      const tables: Table[] = [
        {
          name: "customers",
          type: "TABLE",
          insertionText: "customers",
          containingSchema: "schema1",
          containingCatalog: "",
        },
        {
          name: "orders",
          type: "TABLE",
          insertionText: "orders",
          containingSchema: "schema1",
          containingCatalog: "",
        },
      ];

      const backend = setupBackend({ catalogs: null, tables });

      // Make pollFetchAllTables return completed results immediately
      backend.pollFetchAllTables = vi.fn().mockResolvedValue({
        processedSchemaCount: 2,
        schemas: {
          data: [
            {
              schema: "schema1",
              catalog: null,
              tables,
              fetchedAt: NO_RELOAD_TIMESTAMP,
            },
            {
              schema: "schema2",
              catalog: null,
              tables,
              fetchedAt: NO_RELOAD_TIMESTAMP,
            },
          ],
          errorMessage: null,
          errorDetail: null,
          fetchedAt: NO_RELOAD_TIMESTAMP,
        },
      });

      return backend;
    };

    it("filters the tree when typing in the search input", async () => {
      const backend = setupFetchAllBackend();
      const { wrapper } = await doMount(backend);

      // Type in the search input
      const searchInput = wrapper.findComponent(KdsSearchInput);
      await searchInput.setValue("orders");

      // Advance past handleFetchAll polling
      await vi.advanceTimersByTimeAsync(1000);
      await flushPromises();

      // Advance past debounce
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      // Tree should be filtered to only show "orders"
      const visibleNodes = wrapper.findAllComponents(DBBrowserNode);
      const nodeNames = visibleNodes.map((n) => n.props().node.name);
      expect(nodeNames).toHaveLength(4); // schema1, orders table, schema2, orders table
      expect(nodeNames).toContain("orders");
      expect(nodeNames).not.toContain("customers");
      const nodeArrows = wrapper.findAll(".node-arrow");
      expect(nodeArrows).toHaveLength(6);
      expect(nodeArrows[0].classes()).toContain("expanded"); // schema1
      expect(nodeArrows[2].classes()).not.toContain("expanded"); // orders table (leaf)
      expect(nodeArrows[3].classes()).toContain("expanded"); // schema2
      expect(nodeArrows[5].classes()).not.toContain("expanded"); // orders table (leaf)

      await searchInput.setValue("schema");
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      const nodeArrowsOnlySchema = wrapper.findAll(".node-arrow");
      expect(nodeArrowsOnlySchema).toHaveLength(2); // schema1 and schema2
      expect(nodeArrowsOnlySchema[0].classes()).not.toContain("expanded"); // schema1
      expect(nodeArrowsOnlySchema[1].classes()).not.toContain("expanded"); // schema2
    });

    it("shows loading spinner and empty state with cancel button while searching and fetching", async () => {
      const backend = setupFetchAllBackend();
      backend.pollFetchAllTables = vi.fn().mockResolvedValue({
        processedSchemaCount: 0,
        schemas: null,
      });

      const { wrapper } = await doMount(backend);

      const searchInput = wrapper.findComponent(KdsSearchInput);
      await searchInput.setValue("orders");

      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      expect(wrapper.findComponent(KdsLoadingSpinner).exists()).toBe(true);

      const emptyState = wrapper
        .findAllComponents(KdsEmptyState)
        .find((c) => c.props().button?.label === "Cancel");

      expect(emptyState).toBeDefined();
      expect(emptyState?.props("button")).toEqual({
        label: "Cancel",
        variant: "outlined",
      });

      await emptyState?.vm.$emit("button-click");
      await flushPromises();

      expect(searchInput.props("modelValue")).toBe("");
      expect(wrapper.findComponent(KdsLoadingSpinner).exists()).toBe(false);
    });

    it("updates the loading message with progress when schema count is known", async () => {
      const backend = setupFetchAllBackend();
      backend.startFetchAllTables = vi.fn().mockResolvedValue({
        data: 5,
        fetchedAt: NO_RELOAD_TIMESTAMP,
        errorMessage: null,
        errorDetail: null,
      });

      backend.pollFetchAllTables = vi
        .fn()
        .mockResolvedValueOnce({ processedSchemaCount: 1, schemas: null })
        .mockResolvedValueOnce({ processedSchemaCount: 3, schemas: null });

      const { wrapper } = await doMount(backend);
      const searchInput = wrapper.findComponent(KdsSearchInput);
      await searchInput.setValue("orders");

      await vi.advanceTimersByTimeAsync(200); // debounce
      await flushPromises();

      // Wait for startFetchAllTables to resolve and first poll to be scheduled
      await flushPromises();

      // First poll
      await vi.advanceTimersByTimeAsync(1000);
      await flushPromises();

      const emptyState = wrapper
        .findAllComponents(KdsEmptyState)
        .find((c) => c.props().headline?.startsWith("Searching"));

      expect(emptyState).toBeDefined();
      expect(emptyState?.props("headline")).toBe("Searching 2 of 5 schemas");

      // Second poll
      await vi.advanceTimersByTimeAsync(1000);
      await flushPromises();
      expect(emptyState?.props("headline")).toBe("Searching 4 of 5 schemas");
    });

    it("highlights search term in node labels", async () => {
      highlightAddMock.mockClear();
      highlightClearMock.mockClear();
      highlightConstructorMock.mockClear();
      cssHighlightSetMock.mockClear();

      const backend = setupFetchAllBackend();
      const { wrapper } = await doMount(backend);

      const searchInput = wrapper.findComponent(KdsSearchInput);
      await searchInput.setValue("orders");

      await vi.advanceTimersByTimeAsync(200); // debounce
      await flushPromises();

      expect(highlightConstructorMock).toHaveBeenCalled();
      expect(cssHighlightSetMock).toHaveBeenCalledWith(
        "dbtreesearch",
        expect.anything(),
      );
      expect(highlightClearMock).toHaveBeenCalledTimes(1);
    });

    it("collapses table nodes even when their columns are already loaded", async () => {
      const tables: Table[] = [
        {
          name: "customers",
          type: "TABLE",
          insertionText: "customers",
          containingSchema: "schema1",
          containingCatalog: "",
        },
      ];
      const backend = setupBackend({
        catalogs: null,
        schemas: ["schema1"],
        tables,
      });
      backend.pollFetchAllTables = vi.fn().mockResolvedValue({
        processedSchemaCount: 1,
        schemas: {
          data: [
            {
              schema: "schema1",
              catalog: null,
              tables,
              fetchedAt: NO_RELOAD_TIMESTAMP,
            },
          ],
          errorMessage: null,
          errorDetail: null,
          fetchedAt: NO_RELOAD_TIMESTAMP,
        },
      });

      const { wrapper } = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Pre-load schema1's children (tables) so the tree state has them stored
      const schemaNode = wrapper.vm.treeNodes[0];
      const tableCallback = vi.fn();
      await loadData(baseTreeNodeFromOptions(schemaNode, []), tableCallback);

      // Pre-load columns for "customers" so the table node has children in the tree state.
      // This simulates a table that was previously expanded before entering search mode.
      const tableNodes = tableCallback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((n) => n.name === "Tables")!;
      const customersNode = tablesFolder.children![0] as TreeNodeOptions;
      await loadData(
        baseTreeNodeFromOptions(customersNode, [
          schemaNode.nodeKey as string,
          tablesFolder.nodeKey as string,
        ]),
        vi.fn(),
      );

      // Trigger search — causes handleFetchAll (poll) + debounced filterAndUpdateTree
      const searchInput = wrapper.findComponent(KdsSearchInput);
      await searchInput.setValue("customers");

      // Advance through poll timeout (1000ms)
      await vi.advanceTimersByTimeAsync(1000);
      await flushPromises();

      // Advance through debounce (200ms)
      await vi.advanceTimersByTimeAsync(200);
      await flushPromises();

      // The tree should show: schema1 (expanded) → Tables folder (expanded) → customers (not expanded)
      // even though customers has columns loaded in the tree state.
      // This verifies the expansion is limited to table-level (continueSearchForChildren boundary).
      const nodeArrows = wrapper.findAll(".node-arrow");
      expect(nodeArrows).toHaveLength(3); // schema1, Tables folder, customers
      expect(nodeArrows[0].classes()).toContain("expanded"); // schema1
      expect(nodeArrows[1].classes()).toContain("expanded"); // Tables folder
      expect(nodeArrows[2].classes()).not.toContain("expanded"); // customers — NOT expanded despite having loaded columns
    });

    describe("onExpandChange", () => {
      it("does not clear search when a table node (continueSearchForChildren: false) is expanded in search mode", async () => {
        const backend = setupFetchAllBackend();
        const { wrapper } = await doMount(backend);

        const searchInput = wrapper.findComponent(KdsSearchInput);
        await searchInput.setValue("orders");
        await vi.advanceTimersByTimeAsync(1000); // poll
        await flushPromises();
        await vi.advanceTimersByTimeAsync(200); // debounce
        await flushPromises();

        // Simulate the VirtualTree emitting expand-change for a table node (leaf; continueSearchForChildren: false)
        const treeComponent = wrapper.findComponent(Tree);
        treeComponent.vm.$emit("expand-change", {
          state: true,
          source: "click",
          node: {
            key: "_schema1_table_orders",
            parentKeys: ["_schema1", "_schema1_tables"],
            origin: { continueSearchForChildren: false },
          },
        });
        await flushPromises();

        // Search should remain unchanged — table expansion never clears the query
        expect(searchInput.props("modelValue")).toBe("orders");
      });

      it("clears search and expands only the clicked schema when a schema node (continueSearchForChildren: true) is expanded in search mode", async () => {
        const backend = setupFetchAllBackend();
        const { wrapper } = await doMount(backend);

        const searchInput = wrapper.findComponent(KdsSearchInput);
        await searchInput.setValue("orders");
        await vi.advanceTimersByTimeAsync(1000); // poll
        await flushPromises();
        await vi.advanceTimersByTimeAsync(200); // debounce
        await flushPromises();

        // Simulate the VirtualTree emitting expand-change for a schema node (continueSearchForChildren: true)
        const treeComponent = wrapper.findComponent(Tree);
        treeComponent.vm.$emit("expand-change", {
          state: true,
          source: "click",
          node: {
            key: "_schema2",
            parentKeys: [],
            origin: { continueSearchForChildren: true },
          },
        });
        await flushPromises();
        // Advance through waitExpandDone() calls inside expandNextNodeInPath (setTimeout 0ms each)
        await vi.runAllTimersAsync();
        await flushPromises();

        // Search should be cleared
        expect(searchInput.props("modelValue")).toBe("");

        // The real expandTree expands only schema2 and collapses schema1
        const nodeArrows = wrapper.findAll(".node-arrow");
        expect(nodeArrows[0].classes()).not.toContain("expanded"); // schema1 — collapsed
        expect(nodeArrows[1].classes()).toContain("expanded"); // schema2 — expanded
      });
    });

    describe("refetching in search mode", () => {
      const mountInSearchMode = async () => {
        const backend = setupFetchAllBackend();
        const { wrapper } = await doMount(backend);
        const searchInput = wrapper.findComponent(KdsSearchInput);
        await searchInput.setValue("orders");
        await vi.advanceTimersByTimeAsync(1000); // poll
        await flushPromises();
        await vi.advanceTimersByTimeAsync(200); // debounce
        await flushPromises();
        return { wrapper, searchInput };
      };

      const assertRemainsInSearchModeExpandedToTableLevel = ({
        wrapper,
        searchInput,
      }: Awaited<ReturnType<typeof mountInSearchMode>>) => {
        expect(searchInput.props("modelValue")).toBe("orders");
        const nodeArrows = wrapper.findAll(".node-arrow");
        expect(nodeArrows).toHaveLength(6);
        expect(nodeArrows[0].classes()).toContain("expanded"); // schema1
        expect(nodeArrows[3].classes()).toContain("expanded"); // schema2
      };

      it("does not exit search mode when reloading top-level, and re-expands to table level", async () => {
        const ctx = await mountInSearchMode();
        await ctx.wrapper.findComponent(ReloadButton).trigger("click");
        await vi.advanceTimersByTimeAsync(1000); // re-poll triggered by handleSearchAll
        await flushPromises();
        assertRemainsInSearchModeExpandedToTableLevel(ctx);
      });

      it("does not exit search mode when reloading a schema, and re-expands to table level", async () => {
        const ctx = await mountInSearchMode();
        // schema1 is the first DBBrowserNode rendered (continueSearchForChildren: true)
        ctx.wrapper.findComponent(DBBrowserNode).vm.$emit("reload");
        await vi.advanceTimersByTimeAsync(1000); // re-poll triggered by handleSearchAll
        await flushPromises();
        assertRemainsInSearchModeExpandedToTableLevel(ctx);
      });

      it("does not exit search mode when reloading a table", async () => {
        const ctx = await mountInSearchMode();
        const tableNode = ctx.wrapper
          .findAllComponents(DBBrowserNode)
          .find(
            (comp) => comp.props().node.origin?.customSlot === "table-node",
          );
        tableNode!.vm.$emit("reload");
        await flushPromises();
        assertRemainsInSearchModeExpandedToTableLevel(ctx);
      });
    });
  });
});
