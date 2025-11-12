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

import { editor } from "@knime/scripting-editor";

import { previewState } from "./preview-state";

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
    wordWrap: "on",
    automaticLayout: true,

    // Make sure there is no scrollbar
    scrollBeyondLastLine: false,
    scrollbar: {
      horizontal: "hidden",
      vertical: "hidden",
      alwaysConsumeMouseWheel: false,
    },

    // Remove minimap and overview ruler on the right side
    minimap: { enabled: false },
    overviewRulerBorder: false,
    overviewRulerLanes: 0,

    // Disable highlighting stuff based on the cursor and selection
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
  if (
    typeof limitedQueryRef.value !== "undefined" &&
    typeof editorState.editor.value !== "undefined"
  ) {
    const contentHeight = editorState.editor.value.getContentHeight();
    limitedQueryRef.value.style.height = `${contentHeight}px`;
  } else {
    consola.error(
      "Tried to update editor height before fully mounted. This is an implementation error.",
    );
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
  background-color: var(--knime-white);
}
</style>
