import { beforeEach, describe, expect, it, vi } from "vitest";
import { nextTick } from "vue";
import { mount } from "@vue/test-utils";

import type {
  BaseTreeNode,
  LoadDataFunc,
  TreeNodeOptions,
} from "@knime/virtual-tree";

import DBMetadataBrowser from "../DBMetadataBrowser.vue";
import type { Column, MetadataBrowserAPI, Table } from "../backend";
import { loadingState, supportsCatalogs, treeNodes } from "../store";

const DEFAULT_CATALOGS = ["catalog1", "catalog2"];
const DEFAULT_SCHEMAS = ["schema1", "schema2"];
const DEFAULT_TABLES = [
  { name: "table1", type: "TABLE", insertionText: "table1" },
  { name: "view1", type: "VIEW", insertionText: "view1" },
];
const DEFAULT_COLUMNS = [
  {
    name: "column1",
    type: { knimeTypeId: "string", sqlType: "VARCHAR" },
    insertionText: "column1",
  },
  {
    name: "column2",
    type: { knimeTypeId: "integer", sqlType: "INT" },
    insertionText: "column2",
  },
];

describe("DBMetadataBrowser", () => {
  beforeEach(() => {
    // Reset store state - let component set supportsCatalogs itself
    treeNodes.value = [];
    loadingState.value = "not loaded";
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
  }): MetadataBrowserAPI => ({
    getCatalogs: vi.fn(() =>
      Promise.resolve(catalogs === undefined ? DEFAULT_CATALOGS : catalogs),
    ),
    getSchemas: vi.fn().mockResolvedValue(schemas ?? DEFAULT_SCHEMAS),
    getTables: vi.fn().mockResolvedValue(tables ?? DEFAULT_TABLES),
    getColumns: vi.fn().mockResolvedValue(columns ?? DEFAULT_COLUMNS),
  });

  /** Mounts the component and waits for loading to complete */
  const doMount = async (backend: MetadataBrowserAPI) => {
    const wrapper = mount(DBMetadataBrowser, { props: { backend } });
    // Wait for onMounted async operations to complete
    await vi.waitFor(() => {
      expect(loadingState.value).toBe("loaded");
    });
    return wrapper;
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
    }) as BaseTreeNode;

  describe("lazy loading of tree nodes", () => {
    it("should load correct level data without catalogs", async () => {
      const backend = setupBackend({ catalogs: null });
      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Component should detect no catalogs and set supportsCatalogs=false
      expect(supportsCatalogs.value).toBe(false);

      // Level 0: Schema → getTables (no catalogs)
      const schemaNode = baseTreeNodeFromOptions(treeNodes.value[0], []);
      const schemaCallback = vi.fn();
      await loadData(schemaNode, schemaCallback);
      expect(backend.getTables).toHaveBeenCalledWith(null, schemaNode.name);

      // Use actual returned table data for next level
      const returnedTableNodes = schemaCallback.mock
        .calls[0][0] as TreeNodeOptions[];
      const tablesContainer = returnedTableNodes.find(
        (node) => node.name === "Table",
      );
      expect(tablesContainer?.children).toBeDefined();

      const firstTableNode = tablesContainer!.children![0] as TreeNodeOptions;
      const tableNode = baseTreeNodeFromOptions(firstTableNode, [
        schemaNode.name,
        "tables",
      ]);

      const tableCallback = vi.fn();
      await loadData(tableNode, tableCallback);
      expect(backend.getColumns).toHaveBeenCalledWith(
        null,
        schemaNode.name,
        tableNode.name,
      );
    });

    it("should load correct level data with catalogs", async () => {
      const backend = setupBackend({});
      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Component should detect catalogs and set supportsCatalogs=true
      expect(supportsCatalogs.value).toBe(true);

      // Level 0: Catalog → getSchemas
      const catalogNode = baseTreeNodeFromOptions(treeNodes.value[0], []);
      const catalogCallback = vi.fn();
      await loadData(catalogNode, catalogCallback);
      expect(backend.getSchemas).toHaveBeenCalledWith(catalogNode.name);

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
      );

      // Use actual returned table data for next level
      const returnedTableNodes = schemaCallback.mock
        .calls[0][0] as TreeNodeOptions[];
      const tablesContainer = returnedTableNodes.find(
        (node) => node.name === "Table",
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
      );
    });

    it("should throw error for unexpected node levels", async () => {
      const backend = setupBackend({});
      const wrapper = await doMount(backend);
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

      await doMount(backend);

      // Component should detect catalogs and configure accordingly
      expect(backend.getCatalogs).toHaveBeenCalledOnce();
      expect(supportsCatalogs.value).toBe(true);
      expect(treeNodes.value).toHaveLength(2);
      expect(treeNodes.value[0].name).toBe("prod_db");
      expect(treeNodes.value[1].name).toBe("test_db");
    });

    it("should initialize without catalog support when getCatalogs returns null", async () => {
      const backend = setupBackend({ catalogs: null });

      await doMount(backend);

      // Component should detect no catalogs and load schemas directly
      expect(backend.getCatalogs).toHaveBeenCalledOnce();
      expect(backend.getSchemas).toHaveBeenCalledWith(null);
      expect(supportsCatalogs.value).toBe(false);
      expect(treeNodes.value).toHaveLength(2);
      expect(treeNodes.value[0].name).toBe("schema1");
      expect(treeNodes.value[1].name).toBe("schema2");
    });

    it("should only load once and respect existing loadingState", async () => {
      const backend = setupBackend({});

      // Set loading state to already loaded
      loadingState.value = "loaded";
      treeNodes.value = [
        { nodeKey: "existing", name: "existing", hasChildren: true },
      ] as TreeNodeOptions[];

      mount(DBMetadataBrowser, { props: { backend } });
      await nextTick();

      // Should not call backend methods since already loaded
      expect(backend.getCatalogs).not.toHaveBeenCalled();
      expect(treeNodes.value).toHaveLength(1);
      expect(treeNodes.value[0].name).toBe("existing");
    });
  });

  describe("data transformation logic", () => {
    it("should separate tables and views into correct folder structures", async () => {
      const mixedTables = [
        { name: "users", type: "TABLE" as const, insertionText: "users" },
        { name: "orders", type: "TABLE" as const, insertionText: "orders" },
        {
          name: "user_summary",
          type: "VIEW" as const,
          insertionText: "user_summary",
        },
        {
          name: "sales_view",
          type: "VIEW" as const,
          insertionText: "sales_view",
        },
      ];

      const backend = setupBackend({
        catalogs: null,
        tables: mixedTables,
      });

      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Load tables for a schema
      const schemaNode = baseTreeNodeFromOptions(treeNodes.value[0], []);
      const callback = vi.fn();
      await loadData(schemaNode, callback);

      const returnedNodes = callback.mock.calls[0][0] as TreeNodeOptions[];

      // Should create both Table and View folders
      expect(returnedNodes).toHaveLength(2);

      const tablesFolder = returnedNodes.find((node) => node.name === "Table");
      const viewsFolder = returnedNodes.find((node) => node.name === "View");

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
        { name: "users", type: "TABLE" as const, insertionText: "users" },
      ];

      const backend = setupBackend({
        catalogs: null,
        tables: tablesOnly,
      });

      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      const schemaNode = baseTreeNodeFromOptions(treeNodes.value[0], []);
      const callback = vi.fn();
      await loadData(schemaNode, callback);

      const returnedNodes = callback.mock.calls[0][0] as TreeNodeOptions[];

      // Should only create Table folder, no empty View folder
      expect(returnedNodes).toHaveLength(1);
      expect(returnedNodes[0].name).toBe("Table");
      expect(returnedNodes[0].children).toHaveLength(1);
    });

    it("should preserve insertionText for drag and drop", async () => {
      const backend = setupBackend({});
      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Load down to column level to check insertionText preservation
      const catalogNode = baseTreeNodeFromOptions(treeNodes.value[0], []);
      const schemaCallback = vi.fn();
      await loadData(catalogNode, schemaCallback);

      const schemaNodes = schemaCallback.mock.calls[0][0] as TreeNodeOptions[];
      const schemaNode = baseTreeNodeFromOptions(schemaNodes[0], [
        catalogNode.name,
      ]);

      const tableCallback = vi.fn();
      await loadData(schemaNode, tableCallback);

      const tableNodes = tableCallback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Table");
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
    it("should handle empty schemas gracefully", async () => {
      const backend = setupBackend({
        catalogs: null,
        schemas: [],
      });

      await doMount(backend);

      // Should load successfully with empty tree
      expect(backend.getCatalogs).toHaveBeenCalledOnce();
      expect(backend.getSchemas).toHaveBeenCalledWith(null);
      expect(supportsCatalogs.value).toBe(false);
      expect(treeNodes.value).toEqual([]);
    });

    it("should handle empty tables gracefully", async () => {
      const backend = setupBackend({
        catalogs: null,
        tables: [],
      });

      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Try to load tables for a schema
      const schemaNode = baseTreeNodeFromOptions(treeNodes.value[0], []);
      const callback = vi.fn();
      await loadData(schemaNode, callback);

      // Should return empty array, no folders created
      expect(backend.getTables).toHaveBeenCalledWith(null, "schema1");
      expect(callback.mock.calls[0][0]).toEqual([]);
    });

    it("should handle empty columns gracefully", async () => {
      const backend = setupBackend({
        catalogs: null,
        columns: [],
      });

      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Load to table level first
      const schemaNode = baseTreeNodeFromOptions(treeNodes.value[0], []);
      const tableCallback = vi.fn();
      await loadData(schemaNode, tableCallback);

      const tableNodes = tableCallback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Table");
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
      );
      expect(columnCallback.mock.calls[0][0]).toEqual([]);
    });

    it("should handle empty catalog list by falling back to schemas", async () => {
      const backend = setupBackend({
        catalogs: [],
      });

      await doMount(backend);

      // Should treat empty catalog array same as null - no catalog support
      expect(backend.getCatalogs).toHaveBeenCalledOnce();
      expect(backend.getSchemas).toHaveBeenCalledWith(null);
      expect(supportsCatalogs.value).toBe(false);
      expect(treeNodes.value).toHaveLength(2); // Should load schemas directly
    });
  });

  describe("node key generation edge cases", () => {
    it("should generate correct keys with null catalog", async () => {
      const backend = setupBackend({ catalogs: null });
      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Check schema node key format without catalog
      const schemaNode = treeNodes.value[0];
      expect(schemaNode.nodeKey).toBe("_schema1");

      // Check table node key format
      const callback = vi.fn();
      await loadData(baseTreeNodeFromOptions(schemaNode, []), callback);

      const tableNodes = callback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Table");
      const tableNode = tablesFolder!.children![0] as TreeNodeOptions;

      expect(tableNode.nodeKey).toBe("_schema1_table_table1");
    });

    it("should generate correct keys with catalog", async () => {
      const backend = setupBackend({});
      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Check catalog node key format
      const catalogNode = treeNodes.value[0];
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
      const tablesFolder = tableNodes.find((node) => node.name === "Table");
      const tableNode = tablesFolder!.children![0] as TreeNodeOptions;

      expect(tableNode.nodeKey).toBe("catalog1_schema1_table_table1");
    });

    it("should generate correct column keys", async () => {
      const backend = setupBackend({ catalogs: null });
      const wrapper = await doMount(backend);
      const loadData = getLoadDataFunction(wrapper);

      // Load to column level
      const schemaNode = baseTreeNodeFromOptions(treeNodes.value[0], []);
      const tableCallback = vi.fn();
      await loadData(schemaNode, tableCallback);

      const tableNodes = tableCallback.mock.calls[0][0] as TreeNodeOptions[];
      const tablesFolder = tableNodes.find((node) => node.name === "Table");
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
        "schema.with.dots",
        "schema with spaces",
      ];
      const backend = setupBackend({
        catalogs: null,
        schemas: specialSchemas,
      });

      await doMount(backend);

      // Should generate keys correctly even with special characters
      expect(treeNodes.value).toHaveLength(3);
      expect(treeNodes.value[0].nodeKey).toBe("_schema-with-dashes");
      expect(treeNodes.value[1].nodeKey).toBe("_schema.with.dots");
      expect(treeNodes.value[2].nodeKey).toBe("_schema with spaces");
    });
  });
});
