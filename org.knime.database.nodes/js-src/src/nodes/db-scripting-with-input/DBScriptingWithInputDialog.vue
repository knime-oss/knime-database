<script lang="ts">
/**
 * DBScriptingWithInputDialog - Shared dialog component for DB nodes that provide
 * a SQL scripting editor with an input pane, database browser, and node parameters panel.
 *
 * Used by: DB Looper, DB Row Manipulator, DB Parameterized Query Reader
 */
export default {};
</script>

<script setup lang="ts">
import { ref } from "vue";

import {
  InputOutputPane,
  ScriptingEditor,
  joinSettings,
} from "@knime/scripting-editor";
import { NodeParametersPanel } from "@knime/scripting-editor/parameters";

import LeftPaneWithTabs from "@/shared/LeftPaneWithTabs.vue";
import DBSQLEditorTreeBrowser from "@/shared/db-browser-tree/DBSQLEditorTreeBrowser.vue";
import { getDBInitialData } from "@/shared/db-initial-data";
import { leftPaneTabsWithInput } from "@/shared/tabsConfigsWithInput";
import { useAutoCompletion } from "@/shared/useAutoCompletion";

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

useAutoCompletion();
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
      :show-control-bar="false"
    >
      <template #left-pane>
        <LeftPaneWithTabs
          :tabs="leftPaneTabsWithInput"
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
