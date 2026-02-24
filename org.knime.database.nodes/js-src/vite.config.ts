// eslint-disable-next-line spaced-comment
/// <reference types="vitest" />
import { URL, fileURLToPath } from "node:url";

import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";
import monacoEditorPlugin from "vite-plugin-monaco-editor-esm";
import svgLoader from "vite-svg-loader";

import { svgoConfig } from "@knime/styles/config/svgo.config";

import { DB_NODES_CONFIG } from "./src/nodes-config";

const warningPrefixesToSuppress = ["[Vue warn]", "<Suspense>"];
const suppressWarnings =
  process.env.CI === "true" || process.env.SUPPRESS_WARNINGS === "true";

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    monacoEditorPlugin({ languageWorkers: ["editorWorkerService"] }),
    svgLoader({ svgoConfig }),
  ],
  resolve: {
    alias: { "@": fileURLToPath(new URL("./src", import.meta.url)) },
  },
  optimizeDeps: { exclude: ["@knime/scripting-editor"] },
  base: "./",
  build: {
    target: "esnext",
    minify: "esbuild",
    reportCompressedSize: false,
    rollupOptions: {
      output: {
        // Disable preload for our specific modules
        manualChunks: (id) => {
          for (const nodeId of Object.keys(DB_NODES_CONFIG)) {
            if (id.includes(`nodes/${nodeId}/`)) {
              return nodeId;
            }
          }
          return undefined;
        },
      },
    },
  },
  server: {
    headers: {
      // Disable the cache
      "Cache-Control": "no-cache, no-store, must-revalidate",
      Pragma: "no-cache",
      Expires: "0",

      // Satisfy KNIME's strict iframe policies so the connection is actually allowed
      "Cross-Origin-Embedder-Policy": "credentialless",
      "Cross-Origin-Resource-Policy": "cross-origin",
    },
  },
  test: {
    setupFiles: [
      fileURLToPath(new URL("./src/test-setup/setup.ts", import.meta.url)),
    ],
    include: ["src/**/__tests__/**/*.test.{js,mjs,cjs,ts,mts,cts,jsx,tsx}"],
    exclude: ["**/node_modules/**", "**/dist/**"],
    environment: "jsdom",
    reporters: ["default"],
    root: fileURLToPath(new URL("./", import.meta.url)),
    server: {
      deps: { inline: ["@knime/scripting-editor", "@knime/kds-components"] },
    },
    pool: "threads",
    alias: {
      "monaco-editor": fileURLToPath(
        new URL("./src/__mocks__/monaco-editor", import.meta.url),
      ),
    },
    coverage: {
      provider: "v8",
      all: true,
      exclude: [
        "coverage/**",
        "dist/**",
        "lib/**",
        "**/*.d.ts",
        "**/__tests__/**",
        "**/__mocks__/**",
        "test-setup/**",
        "**/{vite,vitest,postcss,lint-staged}.config.{js,cjs,mjs,ts}",
        "**/.{eslint,prettier,stylelint}rc.{js,cjs,yml}",
      ],
      reporter: ["html", "text", "lcov"],
    },
    // Suppress noisy warnings in CI/pipeline environments
    //   Automatically enabled when CI=true (set by most CI systems)
    //   Can also be manually enabled with: SUPPRESS_WARNINGS=true pnpm run test:integration
    onConsoleLog: (l) => {
      return !(
        suppressWarnings &&
        warningPrefixesToSuppress.some((p) => l.startsWith(p))
      );
    },
  },
});
