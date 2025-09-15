import { type InitMockData } from "@knime/scripting-editor";
import { createScriptingServiceMock } from "@knime/scripting-editor/scripting-service-browser-mock";
import { createSettingsServiceMock } from "@knime/scripting-editor/settings-service-browser-mock";

import { INITIAL_DATA } from "./initial-data";
import { INITIAL_SETTINGS } from "./initial-settings";

export default {
  scriptingService: createScriptingServiceMock({
    sendToServiceMockResponses: {
      getLanguageServerConfig: () => Promise.resolve(JSON.stringify({})),
    },
  }),
  settingsService: createSettingsServiceMock(INITIAL_SETTINGS),
  initialData: INITIAL_DATA,
  displayMode: "large",
} satisfies InitMockData;
