<script lang="ts">
/**
 * DBQueryReader - Main dialog component for the DB Query Reader node
 *
 * Provides a SQL scripting editor with:
 * - SQL code editor with syntax highlighting
 * - Database browser to select database objects
 * - Input/output pane to manage flow variables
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
import DBEvaluateButton from "@/shared/preview/DBEvaluateButton.vue";
import DBOutputPreview from "@/shared/preview/DBOutputPreview.vue";

const initialData = getDBInitialData();
const inputOutputItems = [initialData.flowVariables];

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
            { value: 'db-browser', label: 'Database Browser' },
            { value: 'flow-variables', label: 'Flow variables' },
          ]"
          initial-active-tab="db-browser"
        >
          <template #db-browser>
            <DBSQLEditorTreeBrowser />
          </template>
          <template #flow-variables>
            <InputOutputPane :input-output-items="inputOutputItems" />
          </template>
        </LeftPaneWithTabs>
      </template>
      <template #right-pane>
        <NodeParametersPanel ref="nodeParametersPanel" />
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
