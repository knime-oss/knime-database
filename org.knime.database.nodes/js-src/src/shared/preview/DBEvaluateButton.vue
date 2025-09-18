<script setup lang="ts">
import { Button } from "@knime/components";
import { editor, getScriptingService } from "@knime/scripting-editor";
import PlayIcon from "@knime/styles/img/icons/play.svg";

import { setRunningState } from "@/shared/preview/preview-state";

const { showButtonText } = defineProps<{ showButtonText: boolean }>();

const mainEditorState = editor.useMainCodeEditorStore();

const evaluatePreview = () => {
  // Set the preview state to running
  setRunningState();
  // Call the backend service to execute SQL query for preview
  getScriptingService().sendToService("evaluatePreview", [
    mainEditorState.value?.text.value,
  ]);
};
</script>

<template>
  <!-- TODO UIEXT-2980 cancel button when running -->
  <Button primary compact @click="evaluatePreview">
    <span
      :class="{
        'hide-button-text': !showButtonText,
      }"
    >
      <PlayIcon />
    </span>
    {{ showButtonText ? "Evaluate" : "" }}
  </Button>
</template>
