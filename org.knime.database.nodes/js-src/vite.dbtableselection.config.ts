// eslint-disable-next-line spaced-comment
/// <reference types="vitest" />
import { URL, fileURLToPath } from "node:url";

import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";
import externalGlobals from "vite-plugin-external-globals";
import svgLoader from "vite-svg-loader";

import { svgoConfig } from "@knime/styles/config/svgo.config";

// https://vitejs.dev/config/
export default defineConfig(() => ({
  define: {
    "process.env": { NODE_ENV: process.env.NODE_ENV }, // needed by v-calendar
  },
  plugins: [
    vue(),
    svgLoader({ svgoConfig }),
    externalGlobals({
      entry: [
        {
          name: "vue",
          var: "Vue",
        },
        {
          name: "@knime/jsonforms",
          var: "knimeJsonforms",
        },
      ],
    }),
  ],
  resolve: {
    alias: { "@": fileURLToPath(new URL("./src", import.meta.url)) },
  },
  build: {
    lib: {
      entry: fileURLToPath(
        new URL("./src/nodes/db-table-selection/index.ts", import.meta.url),
      ),
      name: "DBTableSelectionWidget",
      fileName: "db-table-selection-widget",
      formats: ["es"],
    },
    outDir: "dist-widget",
    cssCodeSplit: false,
    rollupOptions: {
      output: {
        inlineDynamicImports: true,
      },
      plugins: [
        // The same workaround to inject manually CSS as in knime-core-ui. Reason is that the common plugin
        // cssInjectedByJsPlugin is unable to inject CSS within shadow DOM.
        {
          apply: "build",
          enforce: "post",
          name: "macro-replace-css",
          generateBundle(opts, bundle) {
            // we only support this for ES format, umd uses the head injection
            if (opts.format !== "es") {
              return;
            }
            const bundleKeys = Object.keys(bundle);
            const bundleFilename = bundleKeys.filter((name) =>
              name.endsWith(".js"),
            );
            const cssFilename = bundleKeys.find((name) =>
              name.endsWith(".css"),
            );

            if (!bundleFilename || !cssFilename) {
              // eslint-disable-next-line no-console
              console.log("Do not call macro-replace-css");
              return;
            }

            bundleFilename.forEach((file) => {
              const {
                // @ts-expect-error - will exist if css file exists
                [cssFilename]: { source: rawCss },
                [file]: component,
              } = bundle;

              // @ts-expect-error - will exist if css file exists
              component.code = component.code.replace(
                "__INLINE_CSS_CODE__",
                JSON.stringify(rawCss),
              );
            });
            // remove css file from final bundle
            delete bundle[cssFilename];
          },
        },
      ],
    },
  },
}));
