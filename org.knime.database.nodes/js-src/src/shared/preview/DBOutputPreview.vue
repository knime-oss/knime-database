<script setup lang="ts">
import {
  OutputTablePreview,
  getScriptingService,
} from "@knime/scripting-editor";

import { type PreviewState, previewState } from "./preview-state";

getScriptingService().registerEventHandler(
  "updatePreviewState",
  (newState: PreviewState) => {
    previewState.value = newState;
  },
);

const emit = defineEmits(["output-preview-updated"]);
</script>

<template>
  <!-- TODO UIEXT-2980 show a loading state -->
  <template v-if="previewState.state === 'error'">
    <p>{{ previewState.error }}</p>
  </template>
  <template v-else>
    <OutputTablePreview
    no-data-text="To see the preview evaluate the query"
      @output-table-updated="emit('output-preview-updated')"
    />
  </template>
</template>
