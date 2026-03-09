import "vitest-canvas-mock";
import { vi } from "vitest";
import { LogLevels, createConsola } from "consola";

import { initMocked } from "@knime/scripting-editor";

import { INITIAL_DATA } from "@/__mocks__/initial-data";
import { INITIAL_SETTINGS } from "@/__mocks__/initial-settings";

window.consola = createConsola({
  level: LogLevels.log,
});

Object.defineProperty(globalThis, "Highlight", {
  configurable: true,
  writable: true,
  value: vi.fn(() => ({
    add: vi.fn(),
    clear: vi.fn(),
  })),
});

Object.defineProperty(globalThis, "CSS", {
  configurable: true,
  writable: true,
  value: {
    ...(globalThis.CSS ?? {}),
    highlights: {
      ...(globalThis.CSS?.highlights ?? {}),
      set: vi.fn(),
    },
  },
});

// TODO AP-24858 adapt the mock or remove it
// NB: We do not use importActual here, because we want to ensure that no original code of
// @knime/ui-extension-service is used. The original code could cause unexpected timeouts on
// `getConfig`.
vi.mock("@knime/ui-extension-service", () => ({
  JsonDataService: {
    getInstance: vi.fn(() =>
      Promise.resolve({
        // We only need to mock the baseService used by the embedded UI Extensions
        baseService: {
          getConfig: vi.fn(() =>
            Promise.resolve({
              nodeId: "nodeId",
              projectId: "projectId",
              workflowId: "workflowId",
              resourceInfo: {
                baseUrl: "http://localhost/",
                path: "something/something/someFile.html",
              },
            }),
          ),
          getResourceLocation: vi.fn(() => "someResourceLocation"),
        },
      }),
    ),
  },
  DefaultSettingComparator: class DefaultSettingComparator {},
}));

// Initialize @knime/scripting-editor with mock data
initMocked({
  scriptingService: {
    sendToService: vi.fn(),
    callRpcMethod: vi.fn(),
    getOutputPreviewTableInitialData: vi.fn(() => Promise.resolve(undefined)),
    registerEventHandler: vi.fn(),
    connectToLanguageServer: vi.fn(),
    isKaiEnabled: vi.fn(),
    isLoggedIntoHub: vi.fn(),
    getAiDisclaimer: vi.fn(),
    getAiUsage: vi.fn(),
    isCallKnimeUiApiAvailable: vi.fn(() => Promise.resolve(false)),
    sendAlert: vi.fn(),
  },
  settingsService: {
    getSettings: vi.fn(),
    getSettingsInitialData: vi.fn(() => INITIAL_SETTINGS["db-query"]),
    registerSettingsGetterForApply: vi.fn(),
    registerSettings: vi.fn(() => vi.fn()),
  },
  initialData: INITIAL_DATA,
  displayMode: "small",
});
