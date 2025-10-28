<script lang="ts">
/**
 * DBLimitQuery - Displays the parsed/limited SQL query with syntax highlighting
 *
 * Shows the SQL query that was modified by KNIME to include a LIMIT clause
 * for preview purposes. The query is displayed in a read-only Monaco editor.
 */
export default {};
</script>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { editor as monaco } from "monaco-editor";

import { editor } from "@knime/scripting-editor";

import { previewState } from "./preview-state";

import EditorOption = monaco.EditorOption;

const limitedQueryRef = ref<HTMLDivElement | undefined>();

/**
 * Creates a read-only SQL editor for displaying the limited query
 */
const editorState = editor.useCodeEditor({
  container: limitedQueryRef,
  fileName: "limitedQuery.sql",
  language: "sql",
  extraEditorOptions: {
    readOnly: true,
    scrollbar: {
      horizontal: "hidden",
      vertical: "hidden",
    },
    wordWrap: "on",
    scrollBeyondLastLine: false,
    automaticLayout: true,
    minimap: { enabled: false },
    selectionHighlight: false,
    occurrencesHighlight: "off",
    renderLineHighlight: "none",
    matchBrackets: "never",
    guides: {
      bracketPairs: false,
    },
  },
});

const updateEditorHeight = () => {
  const contentHeight = Math.max(
    editorState.editor.value?.getContentHeight() ?? 0,
    editorState.editor.value?.getOptions().get(EditorOption.lineHeight) ?? 0,
  );
  if (limitedQueryRef.value && editor) {
    limitedQueryRef.value.style.height = `${contentHeight}px`;
  }
};

/**
 * Sets the initial text in the editor when component mounts
 * Displays the limited query from previewState or a fallback message if unavailable
 */
onMounted(() => {
  editorState.setInitialText(
    // the limit query can never be null or undefined
    previewState.value.limitQuery || "No limited query available.",
  );
  updateEditorHeight();
});
</script>

<template>
  <div ref="limitedQueryRef" class="limited-query-container" />
</template>

<style lang="postcss" scoped>
.limited-query-container {
  word-wrap: break-word;
  background-color: var(--knime-white);
}
</style>
