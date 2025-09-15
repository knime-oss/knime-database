import { type InitMockData } from "@knime/scripting-editor";
import {
  DEFAULT_FLOW_VARIABLE_INPUTS,
  DEFAULT_INPUT_OBJECTS,
  DEFAULT_OUTPUT_OBJECTS,
  DEFAULT_PORT_INFORMATION,
} from "@knime/scripting-editor/initial-data-service-browser-mock";
import { createScriptingServiceMock } from "@knime/scripting-editor/scripting-service-browser-mock";
import { createSettingsServiceMock } from "@knime/scripting-editor/settings-service-browser-mock";

import type { DBInitialData } from "@/shared/db-initial-data";

const INITIAL_DATA = {
  nodeId: "db-query",

  inputPortConfigs: { inputPorts: [] },
  inputObjects: DEFAULT_INPUT_OBJECTS,
  outputObjects: DEFAULT_OUTPUT_OBJECTS,
  flowVariables: DEFAULT_FLOW_VARIABLE_INPUTS,
  kAiConfig: {
    hubId: "My Mocked KNIME Hub",
    isKaiEnabled: true,
  },
  inputConnectionInfo: DEFAULT_PORT_INFORMATION,
} satisfies DBInitialData;

const INITIAL_SETTINGS = {
  script: "SELECT * FROM table;",
};

export default {
  scriptingService: createScriptingServiceMock({
    sendToServiceMockResponses: {
      getLanguageServerConfig: () => Promise.resolve(JSON.stringify({})),
    },
  }),
  settingsService: createSettingsServiceMock(INITIAL_SETTINGS),
  initialData: INITIAL_DATA,
  displayMode: "large",
  serviceCapabilities: { isUiApiAvailable: false },
} satisfies InitMockData;
