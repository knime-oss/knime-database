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
import { computed, ref } from "vue";

import { Button, LoadingIcon, Tooltip } from "@knime/components";
import { editor, getScriptingService } from "@knime/scripting-editor";
import CancelIcon from "@knime/styles/img/icons/circle-close.svg";
import PlayIcon from "@knime/styles/img/icons/play.svg";

import {
  previewState,
  setOkayState,
  setRunningState,
} from "@/shared/preview/preview-state";
import { getDBInitialData } from "../db-initial-data";

const { showButtonText } = defineProps<{
  /**
   * Controls whether button text is displayed alongside the icon
   */
  showButtonText: boolean;
}>();

const mainEditorState = editor.useMainCodeEditorStore();
const initialData = getDBInitialData();
const mouseOverEvaluate = ref(false);

// Compute if query is currently running
const isRunning = computed(() => previewState.value.state === "running");

// Compute error message for disabled state
const disabledErrorReason = initialData.isSessionActive
  ? ""
  : "Database connection not available. Execute the DB connector node again.";

// Compute button text with hover-to-cancel logic
const buttonText = computed(() => {
  if (!showButtonText) {
    return "";
  }

  if (isRunning.value) {
    return mouseOverEvaluate.value ? "Cancel" : "Running ...";
  } else {
    return "Evaluate";
  }
});

const onHoverEvaluateButton = (type: "mouseover" | "mouseleave") => {
  mouseOverEvaluate.value = type === "mouseover";
};

/**
 * Evaluates the SQL query for preview
 * Sends the current editor text to the backend service for execution
 * Only executes if database session is active
 */
const evaluatePreview = () => {
  if (!initialData.isSessionActive) {
    return;
  }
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
  <Tooltip class="tp-message" :text="disabledErrorReason">
    <Button
      primary
      compact
      :disabled="!initialData.isSessionActive"
      @click="handleButtonClick"
      @mouseover="onHoverEvaluateButton('mouseover')"
      @mouseleave="onHoverEvaluateButton('mouseleave')"
    >
      <div class="evaluate-button">
        <PlayIcon v-if="!isRunning" />
        <LoadingIcon v-else-if="!mouseOverEvaluate" />
        <CancelIcon v-else />
      </div>
      {{ buttonText }}
    </Button>
  </Tooltip>
</template>

<style lang="postcss" scoped>
/* css to display button in line with the play icon */
.evaluate-button {
  display: inline;
}

.tp-message :deep(.text) {
  /**
   * TODO (AP-21073): :deep() to override Tooltip's nowrap and prevent long error messages from being truncated
   */
  white-space: normal;
}
</style>
