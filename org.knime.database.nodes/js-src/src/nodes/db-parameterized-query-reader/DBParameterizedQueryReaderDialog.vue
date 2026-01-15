<script lang="ts">
/**
 * DBParameterizedQueryReader - Main dialog component for the DB Parameterized Query Reader node
 *
 * Provides a SQL scripting editor with:
 * - SQL code editor with syntax highlighting
 * - Database browser to select database objects
 * - Input/Output pane for displaying inputs
 * - Node parameters panel for configuring additional node settings
 */
export default {};
</script>

<script setup lang="ts">
import { ref } from "vue";

import {
  InputOutputPane,
  ScriptingEditor,
  joinSettings,
  useStaticCompletionProvider,
} from "@knime/scripting-editor";
import { NodeParametersPanel } from "@knime/scripting-editor/parameters";

import LeftPaneWithTabs from "@/shared/LeftPaneWithTabs.vue";
import DBSQLEditorTreeBrowser from "@/shared/db-browser-tree/DBSQLEditorTreeBrowser.vue";
import { getDBInitialData } from "@/shared/db-initial-data";

const initialData = getDBInitialData();
const inputOutputItems = [
  ...initialData.inputObjects,
  initialData.flowVariables,
];

const nodeParametersPanel = ref<InstanceType<
  typeof NodeParametersPanel
> | null>(null);

const toSettings = (commonSettings: { script: string }) =>
  joinSettings(
    commonSettings,
    nodeParametersPanel.value?.getDataAndFlowVariableSettings(),
  );

useStaticCompletionProvider("sql", initialData.staticCompletionItems);
</script>

<template>
  <main>
    <ScriptingEditor
      language="sql"
      file-name="main.sql"
      :initial-pane-sizes="{
        left: 260,
        right: 360,
        bottom: 300,
      }"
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
      <template #right-pane>
        <NodeParametersPanel ref="nodeParametersPanel" />
      </template>
    </ScriptingEditor>
  </main>
</template>

<style>
@import url("@knime/styles/css");
@import url("@knime/kds-styles/kds-variables.css");
@import url("@knime/kds-styles/kds-legacy-theme.css");
</style>
