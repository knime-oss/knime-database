import { type InitMockData } from "@knime/scripting-editor";
import { createScriptingServiceMock } from "@knime/scripting-editor/scripting-service-browser-mock";
import { createSettingsServiceMock } from "@knime/scripting-editor/settings-service-browser-mock";

import type { PreviewState } from "@/shared/preview/preview-state";

import { INITIAL_DATA } from "./initial-data";
import { INITIAL_SETTINGS } from "./initial-settings";
import metadataBrowserBackend from "./mock-metadata-browser-backend";
import DB_METADATA_SUGGESTIONS from "./mock-metadata-suggestions";

const DELAY_FOR_AUTO_COMPLETION = 50; // ms
const TIMEOUT_BEFORE_SHOWING_ERROR = 2000;

const scriptingService = createScriptingServiceMock({
  sendToServiceMockResponses: {
    getLanguageServerConfig: () => Promise.resolve(JSON.stringify({})),
    evaluatePreview: () => {
      consola.log("evaluatePreview called");

      setTimeout(() => {
        consola.log("Updating preview to error");
        const eventHandler =
          scriptingService.eventHandlers.get("updatePreviewState");
        eventHandler?.({
          state: "error",
          error: "Error text",
          limitQuery: "SELECT * FROM table LIMIT 100",
        } as PreviewState);
      }, TIMEOUT_BEFORE_SHOWING_ERROR);

      return Promise.resolve();
    },
    getAutoCompletionSuggestions: () =>
      new Promise((resolve) =>
        setTimeout(resolve, DELAY_FOR_AUTO_COMPLETION),
      ).then(() => DB_METADATA_SUGGESTIONS),
  },
  callRpcMethodMockResponses: {
    "DBBrowserTree.getCatalogs": metadataBrowserBackend.getCatalogs,
    "DBBrowserTree.getSchemas": metadataBrowserBackend.getSchemas,
    "DBBrowserTree.getTables": metadataBrowserBackend.getTables,
    "DBBrowserTree.getColumns": metadataBrowserBackend.getColumns,
    "DBBrowserTree.startFetchAllTables":
      metadataBrowserBackend.startFetchAllTables,
    "DBBrowserTree.pollFetchAllTables":
      metadataBrowserBackend.pollFetchAllTables,
    "DBBrowserTree.stopFetchAllTables":
      metadataBrowserBackend.stopFetchAllTables,
  },
});

export default {
  scriptingService,
  settingsService: createSettingsServiceMock({
    settingsInitialData: INITIAL_SETTINGS[INITIAL_DATA.nodeId],
  }),
  initialData: INITIAL_DATA,
  displayMode: "large",
} satisfies InitMockData;
