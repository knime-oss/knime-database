import { type Ref, ref } from "vue";

import type { TreeNodeOptions } from "@knime/virtual-tree";

import type {
  DBBrowserTreeAPI,
  ErrorResult,
  FetchAllTablesStatus,
  Result,
  Table,
} from "../backend";

export const useFetchAll = ({
  getRootNodes,
  nodeIsLoaded,
  backend,
  allowViews,
  supportsCatalogs,
  getRootIsError,
  getSchemaNodes,
  resolveTableResult,
  getSchemaKey,
  isError,
  emitError,
}: {
  getRootNodes: () => TreeNodeOptions[];
  getRootIsError: () => boolean;
  nodeIsLoaded: (key: string) => boolean;
  backend: DBBrowserTreeAPI;
  allowViews: boolean;
  supportsCatalogs: Ref<boolean>;
  getSchemaNodes: (
    catalog: string | null,
    forceReload: boolean,
    nodeKey: string | symbol,
  ) => unknown;
  resolveTableResult: (
    catalog: string | null,
    schema: string,
    result: Result<Table[]>,
    nodeKey: string | symbol,
  ) => unknown;
  getSchemaKey: (catalog: string | null, schema: string) => string;
  isError: <T>(result: Result<T>) => result is ErrorResult;
  emitError: (errorResult: ErrorResult) => void;
}) => {
  let pollTimeoutId: ReturnType<typeof setTimeout> | null = null;
  const isFetchInProgress = ref(false);
  const allTablesAreLoaded = ref(false);

  const nodeAndRelevantChildrenAreLoaded = (node: TreeNodeOptions): boolean => {
    if (!nodeIsLoaded(node.nodeKey as string)) {
      return false;
    }
    if (node.hasChildren && node.continueSearchForChildren) {
      if (!node.children) {
        return false;
      }
      return node.children.every(nodeAndRelevantChildrenAreLoaded);
    }
    return true;
  };

  const updateAllNodesLoaded = () => {
    const rootNodes = getRootNodes();
    allTablesAreLoaded.value = rootNodes.every(
      nodeAndRelevantChildrenAreLoaded,
    );
  };

  const handleFetchAllSchemas = async () => {
    for (const catalogNode of getRootNodes()) {
      if (nodeIsLoaded(catalogNode.nodeKey as string)) {
        continue;
      }
      await getSchemaNodes(
        catalogNode.name,
        false,
        catalogNode.nodeKey as string,
      );
    }
  };

  const numberOfSchemasToLoad = ref<number | null>(null);
  const numberOfLoadedSchemas = ref(0);

  const stopFetchAll = () => {
    if (pollTimeoutId !== null) {
      clearTimeout(pollTimeoutId);
      backend.stopFetchAllTables();
      pollTimeoutId = null;
      isFetchInProgress.value = false;
    }
    numberOfSchemasToLoad.value = null;
    numberOfLoadedSchemas.value = 0;
  };

  const schedulePoll = (resolveFetchAll: () => void) => {
    pollTimeoutId = setTimeout(async () => {
      const status: FetchAllTablesStatus = await backend.pollFetchAllTables();
      if (status.schemas !== null) {
        stopFetchAll();
        if (isError(status.schemas)) {
          emitError(status.schemas);
        } else {
          status.schemas.data.forEach((schema) => {
            const catalog = schema.catalog;
            const schemaName = schema.schema;
            resolveTableResult(
              catalog,
              schemaName,
              {
                data: schema.tables,
                errorMessage: null,
                errorDetail: null,
                fetchedAt: schema.fetchedAt,
              },
              getSchemaKey(catalog, schemaName),
            );
          });
          allTablesAreLoaded.value = true;
          resolveFetchAll();
        }
      } else if (pollTimeoutId !== null) {
        numberOfLoadedSchemas.value = status.processedSchemaCount;
        schedulePoll(resolveFetchAll);
      }
    }, 1000);
  };

  const handleFetchAllTables = async () => {
    if (pollTimeoutId !== null) {
      return; // Fetch all is already in progress
    }
    const startResult = await backend.startFetchAllTables(allowViews);
    if (isError(startResult)) {
      emitError(startResult);
      return;
    } else {
      numberOfSchemasToLoad.value = startResult.data;
    }
    await new Promise<void>((resolve) => schedulePoll(resolve));
  };

  const handleFetchAll = async (
    { checkAllNodesLoaded }: { checkAllNodesLoaded?: boolean } = {
      checkAllNodesLoaded: false,
    },
  ) => {
    if (checkAllNodesLoaded) {
      updateAllNodesLoaded();
    }
    if (allTablesAreLoaded.value) {
      return;
    }
    if (getRootIsError()) {
      return;
    }
    isFetchInProgress.value = true;
    if (supportsCatalogs.value) {
      await handleFetchAllSchemas();
    }
    await handleFetchAllTables();
  };

  return {
    handleFetchAll,
    stopFetchAll,
    allTablesAreLoaded,
    numberOfLoadedSchemas,
    numberOfSchemasToLoad,
  };
};
