<script lang="ts">
/**
 * DBEvaluateButton - Button component for evaluating SQL queries
 *
 * Provides an evaluate button that triggers SQL query execution and allows
 * cancellation of running queries. The button displays different states and
 * icons based on whether a query is running and user hover interactions.
 */
export default {};
</script>

<script setup lang="ts">
import { computed } from "vue";

import { KdsButton } from "@knime/kds-components";
import { editor, getScriptingService } from "@knime/scripting-editor";

import {
  previewState,
  setOkayState,
  setRunningState,
} from "@/shared/preview/preview-state";

const { showButtonText } = defineProps<{
  /**
   * Controls whether button text is displayed alongside the icon
   */
  showButtonText: boolean;
}>();

const mainEditorState = editor.useMainCodeEditorStore();

// Compute if query is currently running
const isRunning = computed(() => previewState.value.state === "running");

// Compute button text based on running state
const buttonText = computed(() => {
  if (!showButtonText) {
    return "";
  }

  return isRunning.value ? "Cancel" : "Evaluate";
});

/**
 * Evaluates the SQL query for preview
 * Sends the current editor text to the backend service for execution.
 * Even if the database session is inactive, the backend reports a user-facing error.
 */
const evaluatePreview = () => {
  // Set the preview state to running
  setRunningState();
  // Call the backend service to execute SQL query for preview
  getScriptingService().sendToService("evaluatePreview", [
    mainEditorState.value?.text.value,
  ]);
};

const cancelEvaluation = () => {
  // Call the backend service to cancel the query execution
  getScriptingService().sendToService("cancelPreviewEvaluation");
  // Reset the preview state to okay/unconfigured
  setOkayState();
};

const handleButtonClick = () => {
  if (isRunning.value) {
    cancelEvaluation();
  } else {
    evaluatePreview();
  }
};
</script>

<template>
  <KdsButton
    :label="buttonText"
    :leading-icon="isRunning ? 'x-close' : 'execute'"
    size="medium"
    @click="handleButtonClick"
  />
</template>
