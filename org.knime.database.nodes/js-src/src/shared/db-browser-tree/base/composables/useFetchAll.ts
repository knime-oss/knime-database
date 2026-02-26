import { type Ref, ref } from "vue";

import type { NodeKey, TreeNodeOptions } from "@knime/virtual-tree";

import type {
  DBBrowserTreeAPI,
  ErrorResult,
  FetchAllTablesStatus,
  Result,
  Table,
} from "../backend";

type WithSetForNodeKey = {
  setForNodeKey: (nodeKey: NodeKey) => void;
};

export const useFetchAll = ({
  treeNodes,
  nodeIsLoaded,
  backend,
  allowViews,
  supportsCatalogs,
  rootIsError,
  getSchemaNodes,
  resolveTableResult,
  getSchemaKey,
  isError,
  emitError,
  refreshTree,
}: {
  treeNodes: Ref<TreeNodeOptions[]>;
  nodeIsLoaded: (key: string) => boolean;
  backend: DBBrowserTreeAPI;
  allowViews: boolean;
  supportsCatalogs: Ref<boolean>;
  rootIsError: Ref<boolean>;
  getSchemaNodes: (
    catalog: string | null,
    forceReload?: boolean,
  ) => Promise<WithSetForNodeKey>;
  resolveTableResult: (
    catalog: string | null,
    schema: string,
    result: Result<Table[]>,
  ) => WithSetForNodeKey;
  getSchemaKey: (catalog: string | null, schema: string) => string;
  isError: <T>(result: Result<T>) => result is ErrorResult;
  emitError: (errorResult: ErrorResult) => void;
  refreshTree: () => void;
}) => {
  let pollTimeoutId: ReturnType<typeof setTimeout> | null = null;
  const isFetchInProgress = ref(false);

  const handleFetchAllSchemas = async () => {
    for (const catalogNode of treeNodes.value) {
      if (nodeIsLoaded(catalogNode.key as string)) {
        continue;
      }
      const schema = await getSchemaNodes(catalogNode.name, false);
      schema.setForNodeKey(catalogNode.nodeKey);
    }
  };

  const stopFetchAll = () => {
    if (pollTimeoutId !== null) {
      clearTimeout(pollTimeoutId);
      backend.stopFetchAllTables();
      pollTimeoutId = null;
      isFetchInProgress.value = false;
    }
  };

  const schedulePoll = () => {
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
            const { setForNodeKey } = resolveTableResult(catalog, schemaName, {
              data: schema.tables,
              errorMessage: null,
              errorDetail: null,
              fetchedAt: schema.fetchedAt,
            });
            const nodeKey = getSchemaKey(catalog, schemaName);
            setForNodeKey(nodeKey);
          });
          refreshTree();
        }
      } else if (pollTimeoutId !== null) {
        schedulePoll();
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
    }
    schedulePoll();
  };

  const handleFetchAll = async () => {
    if (rootIsError.value) {
      return;
    }
    isFetchInProgress.value = true;
    if (supportsCatalogs.value) {
      await handleFetchAllSchemas();
    }
    await handleFetchAllTables();
  };

  return { handleFetchAll, stopFetchAll };
};
