import { ref } from "vue";

import type { NodeKey, TreeNodeOptions } from "@knime/virtual-tree";

import type { DBBrowserTreeAPI, ErrorResult, Result, Table } from "../backend";

import {
  catalogsToChildren,
  columnsToChildren,
  getSchemaKey,
  schemasToChildren,
  tablesToChildren,
} from "./treeNodes";
import { useErrors } from "./useErrors";
import { useFetchAll } from "./useFetchAll";
import { useTreeState } from "./useTreeState";

const ROOT_KEY = Symbol("__root__");

/**
 * Composable used in the DB Browser Tree that exposes no backend-specific internals.
 * Owns all backend-related state and data-fetching logic but no tree component references.
 */
export const useBrowserBackend = ({
  backend,
  allowViews,
  emitError,
}: {
  backend: DBBrowserTreeAPI;
  allowViews: boolean;
  emitError: (errorResult: ErrorResult) => void;
}) => {
  // ========================= STATE =========================

  const loadingState = ref<"loading" | "loaded">("loading");
  const supportsCatalogs = ref(false);

  const forceReloadKeys = new Set<string | symbol>();

  const consumeForceReload = (nodeKey: string | symbol) => {
    const shouldForce = forceReloadKeys.has(nodeKey);
    forceReloadKeys.delete(nodeKey);
    return shouldForce;
  };

  // ========================= ERRORS =========================

  const { isError, createErrorNode, resultToChildrenAndTimestamp } =
    useErrors(emitError);

  // ========================= NODE STATE =========================

  const {
    getTimestampForNode,
    getChildrenForNode: getExistingChildrenForNode,
    nodeIsLoaded,
    clearStateForNode,
    setStateForNode,
    refreshAllState,
  } = useTreeState();

  const getSchemaNodes = async (
    catalog: string | null,
    forceReload: boolean,
    nodeKey: string | symbol,
  ) => {
    const { children, timestamp } = resultToChildrenAndTimestamp(
      await backend.getSchemas(catalog, forceReload),
      (schemas) => schemasToChildren(catalog, schemas),
      "No schemas",
    );
    setStateForNode(nodeKey, children, timestamp);
    return children;
  };

  const resolveTableResult = (
    catalog: string | null,
    schema: string,
    result: Result<Table[]>,
    nodeKey: string | symbol,
  ) => {
    const { children, timestamp } = resultToChildrenAndTimestamp(
      result,
      (tablesAndViews) => tablesToChildren(catalog, schema, tablesAndViews),
      "No tables or views",
    );
    setStateForNode(nodeKey, children, timestamp);
    return children;
  };

  const getTableNodes = async (
    catalog: string | null,
    schema: string,
    allowViews: boolean,
    forceReload: boolean,
    nodeKey: string | symbol,
  ) =>
    resolveTableResult(
      catalog,
      schema,
      await backend.getTables(catalog, schema, allowViews, forceReload),
      nodeKey,
    );

  const getColumnNodes = async (
    catalog: string | null,
    schema: string,
    table: string,
    forceReload: boolean,
    nodeKey: string | symbol,
  ) => {
    const { children, timestamp } = resultToChildrenAndTimestamp(
      await backend.getColumns(catalog, schema, table, forceReload),
      (columns) => columnsToChildren(catalog, schema, table, columns),
      "No columns",
    );
    setStateForNode(nodeKey, children, timestamp);
    return children;
  };

  const getChildrenForNode = (node: {
    level: number;
    name: string;
    origin: Record<string, unknown>;
    nodeKey?: NodeKey;
  }) => {
    const levelsForCatalog = supportsCatalogs.value ? 1 : 0;
    const nodeKey = node.nodeKey ? (node.nodeKey as string) : ROOT_KEY;
    const force = consumeForceReload(nodeKey);

    if (supportsCatalogs.value && node.level === 0) {
      return getSchemaNodes(node.name, force, nodeKey);
    } else if (node.level === 0 + levelsForCatalog) {
      return getTableNodes(
        node.origin.catalogName as string | null,
        node.name,
        allowViews,
        force,
        nodeKey,
      );
    } else if (node.level === 2 + levelsForCatalog) {
      return getColumnNodes(
        node.origin.catalogName as string | null,
        node.origin.schemaName as string,
        node.name,
        force,
        nodeKey,
      );
    }
    throw new Error(`Unexpected node level: ${node.level}`);
  };

  // ========================= ROOT LOADING =========================

  const fetchRootNodes = async () => {
    const force = consumeForceReload(ROOT_KEY);
    loadingState.value = "loading";

    const result = await backend.getCatalogs(force);

    if (isError(result)) {
      emitError(result);
      setStateForNode(ROOT_KEY, [createErrorNode()], null);
    } else if (result.data !== null && result.data.length > 0) {
      supportsCatalogs.value = true;
      setStateForNode(
        ROOT_KEY,
        catalogsToChildren(result.data),
        result.fetchedAt,
      );
    } else {
      supportsCatalogs.value = false;
      await getSchemaNodes(null, force, ROOT_KEY);
    }

    loadingState.value = "loaded";
  };

  // ========================= BUILD TREE =========================

  const buildNodeWithDescendants = (node: TreeNodeOptions): TreeNodeOptions => {
    const storedChildren = getExistingChildrenForNode(node.nodeKey as string);
    if (!storedChildren) {
      return { ...node };
    }
    return {
      ...node,
      children: storedChildren.map(buildNodeWithDescendants),
    };
  };

  /**
   * Returns the current tree. Fetches root nodes from the backend if not yet loaded.
   * Includes all children that have been populated so far (e.g. via fetchAll).
   */
  const getTreeNodes = async () => {
    const existingRoots = getExistingChildrenForNode(ROOT_KEY);
    if (!existingRoots) {
      await fetchRootNodes();
    }
    return getExistingChildrenForNode(ROOT_KEY)!.map(buildNodeWithDescendants);
  };

  // ========================= REFRESH ALL =========================

  const refreshAll = () => {
    refreshAllState();
    forceReloadKeys.add(ROOT_KEY);
    return getTreeNodes();
  };

  // ========================= FETCH ALL =========================

  const {
    handleFetchAll,
    stopFetchAll,
    allTablesAreLoaded,
    numberOfLoadedSchemas,
    numberOfSchemasToLoad,
  } = useFetchAll({
    getRootNodes: () => getExistingChildrenForNode(ROOT_KEY) || [],
    getRootIsError: () => getTimestampForNode(ROOT_KEY) === null,
    nodeIsLoaded,
    backend,
    allowViews,
    supportsCatalogs,
    getSchemaNodes,
    resolveTableResult,
    getSchemaKey,
    isError,
    emitError,
  });

  return {
    // Tree data
    loadingState,
    // Timestamps
    getRootTimestamp: () => getTimestampForNode(ROOT_KEY),
    getTimestampForNode,
    // Loading
    getTreeNodes,
    getChildrenForNode,
    refreshAll,
    // Node state
    forceReloadOnNextFetch: (nodeKey: string) => {
      forceReloadKeys.add(nodeKey);
    },
    clearStateForNode,
    // Fetch all
    handleFetchAll,
    stopFetchAll,
    allTablesAreLoaded,
    numberOfLoadedSchemas,
    numberOfSchemasToLoad,
    // For testing
    _internal: {
      supportsCatalogs,
    },
  };
};
