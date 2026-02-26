<script setup lang="ts">
import { editor, getScriptingService } from "@knime/scripting-editor";

import { getDBInitialData } from "../db-initial-data";

import { DBBrowserTree, type DBBrowserTreeAPI, type ErrorResult } from "./base";
import type { FetchAllTablesStatus, Result } from "./base/backend";

const showDBBrowser = getDBInitialData().isSessionActive;

const scriptingService = getScriptingService();

const wrapServiceMethod = <T,>(method: string) => {
  return async (...options: unknown[]) => {
    const result = await scriptingService.callRpcMethod({
      method: `DBBrowserTree.${method}`,
      options,
    });

    // NOTE: Backend exceptions cause resolved promises with undefined result
    // The BDBrowserTree expects an ErrorResult in this case
    if (result === undefined) {
      return {
        data: null,
        fetchedAt: null,
        errorMessage: "An unexpected error occurred.",
        errorDetail: "Check the KNIME log for details.",
      } satisfies ErrorResult;
    }
    return result as Result<T>;
  };
};

const backend: DBBrowserTreeAPI = {
  getCatalogs: wrapServiceMethod("getCatalogs"),
  getSchemas: wrapServiceMethod("getSchemas"),
  getTables: wrapServiceMethod("getTables"),
  getColumns: wrapServiceMethod("getColumns"),
  startFetchAllTables: wrapServiceMethod("startFetchAllTables"),
  pollFetchAllTables: async (): Promise<FetchAllTablesStatus> => {
    const result = await scriptingService.callRpcMethod({
      method: "DBBrowserTree.pollFetchAllTables",
      options: [],
    });
    if (result === undefined) {
      return { processedSchemaCount: 0, schemas: null };
    }
    return result as FetchAllTablesStatus;
  },
  stopFetchAllTables: async (): Promise<void> => {
    await scriptingService.callRpcMethod({
      method: "DBBrowserTree.stopFetchAllTables",
      options: [],
    });
  },
};

const mainEditorState = editor.useMainCodeEditorStore();

const onElementDblClick = ({ insertionText }: { insertionText: string }) => {
  mainEditorState.value?.insertText(insertionText);
};

const showLoadingError = ({
  errorMessage,
  errorDetail,
}: {
  errorMessage: string;
  errorDetail: string | null;
}) => {
  scriptingService.sendAlert({
    type: "error",
    message: errorMessage,
    ...(errorDetail === null ? {} : { details: errorDetail }),
  });
};
</script>

<template>
  <DBBrowserTree
    v-if="showDBBrowser"
    :backend="backend"
    interaction-mode="drag-drop"
    @element-dblclick="onElementDblClick"
    @loading-error="showLoadingError"
  />
  <div v-else class="empty-state">No database connected</div>
</template>

<style scoped lang="postcss">
.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: 12px;
  font-weight: 500;
  color: var(--knime-dove-gray);
}
</style>
