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
import { ScriptingEditor } from "@knime/scripting-editor";

import DBMetadataBrowser from "@/shared/metadatabrowser/DBMetadataBrowser.vue";
import DBEvaluateButton from "@/shared/preview/DBEvaluateButton.vue";
import DBOutputPreview from "@/shared/preview/DBOutputPreview.vue";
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
    >
      <template #left-pane>
        <DBMetadataBrowser />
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
</style>
