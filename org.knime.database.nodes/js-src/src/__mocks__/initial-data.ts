import {
  DEFAULT_FLOW_VARIABLE_INPUTS,
  DEFAULT_INPUT_OBJECTS,
  DEFAULT_OUTPUT_OBJECTS,
  DEFAULT_PORT_INFORMATION,
} from "@knime/scripting-editor/initial-data-service-browser-mock";

import type { DBInitialData } from "@/shared/db-initial-data";

export const INITIAL_DATA = {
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
