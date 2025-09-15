import { createApp } from "vue";
import { LogLevels, createConsola } from "consola";

import { init, initMocked } from "@knime/scripting-editor";
import { LoadingApp } from "@knime/scripting-editor/loading";

import { DB_NODES_CONFIG } from "@/nodes-config";
import { getDBInitialData } from "@/shared/db-initial-data";

// Setup global consola instance
window.consola = createConsola({
  level: import.meta.env.DEV ? LogLevels.trace : LogLevels.error,
});

// Show loading app while initializing
const loadingApp = createApp(LoadingApp);
loadingApp.mount("#app");

// Initialize application (e.g., load initial data, set up services)
if (import.meta.env.MODE === "development.browser") {
  // Mock the initial data and services
  initMocked((await import("@/__mocks__/browser-mock-services")).default);
} else {
  await init();
}

// Get the app component for the current node
const nodeId = getDBInitialData().nodeId;
if (!nodeId) {
  throw new Error("Unable to load app: nodeId is missing from initial data");
}
const nodeImporter = DB_NODES_CONFIG[nodeId];
if (!nodeImporter) {
  throw new Error(
    `Unknown node type: ${nodeId}. Available nodes: ${Object.keys(DB_NODES_CONFIG).join(", ")}`,
  );
}
const App = (await nodeImporter()).default;

// Unmount loading app and mount the main app
loadingApp.unmount();
createApp(App).mount("#app");
