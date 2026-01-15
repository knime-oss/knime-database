<script lang="ts">
/**
 * DBQueryDialog - Main dialog component for the DB Query node
 *
 * Provides a SQL scripting editor with:
 * - SQL code editor with syntax highlighting
 * - Output preview pane for viewing query results
 * - Evaluate button for executing queries
 */
export default {};
</script>

<script setup lang="ts">
import {
  InputOutputPane,
  ScriptingEditor,
  joinSettings,
  useStaticCompletionProvider,
} from "@knime/scripting-editor";

import LeftPaneWithTabs from "@/shared/LeftPaneWithTabs.vue";
import DBSQLEditorTreeBrowser from "@/shared/db-browser-tree/DBSQLEditorTreeBrowser.vue";
import { getDBInitialData } from "@/shared/db-initial-data";
import DBEvaluateButton from "@/shared/preview/DBEvaluateButton.vue";
import DBOutputPreview from "@/shared/preview/DBOutputPreview.vue";

const initialData = getDBInitialData();
const inputOutputItems = [
  ...initialData.inputObjects,
  initialData.flowVariables,
];

const toSettings = (commonSettings: { script: string }) =>
  joinSettings(commonSettings, undefined);

useStaticCompletionProvider("sql", initialData.staticCompletionItems);
</script>

<template>
  <main>
    <ScriptingEditor
      title="DB Query"
      language="sql"
      file-name="main.sql"
      :initial-pane-sizes="{
        left: 260,
        right: 0,
        bottom: 300,
      }"
      :additional-bottom-pane-tab-content="[
        {
          label: 'Output preview',
          slotName: 'bottomPaneTabSlot:outputPreview',
        },
      ]"
      :to-settings="toSettings"
    >
      <template #left-pane>
        <LeftPaneWithTabs
          :tabs="[
            { value: 'input', label: 'Input' },
            { value: 'db-browser', label: 'Database Browser' },
          ]"
          initial-active-tab="input"
        >
          <template #input>
            <InputOutputPane :input-output-items="inputOutputItems" />
          </template>
          <template #db-browser>
            <DBSQLEditorTreeBrowser />
          </template>
        </LeftPaneWithTabs>
      </template>
      <template #bottomPaneTabSlot:outputPreview="{ grabFocus }">
        <DBOutputPreview @output-preview-updated="grabFocus()" />
      </template>

      <template #code-editor-controls="{ showButtonText }">
        <DBEvaluateButton :show-button-text="showButtonText" />
      </template>
    </ScriptingEditor>
  </main>
</template>

<style>
@import url("@knime/styles/css");
@import url("@knime/kds-styles/kds-variables.css");
@import url("@knime/kds-styles/kds-legacy-theme.css");
</style>
