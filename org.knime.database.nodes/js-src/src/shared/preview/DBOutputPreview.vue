<script lang="ts">
/**
 * DBOutputPreview - Displays SQL query execution results and error states
 *
 * This component manages three different states:
 * - Error state: Shows error message with option to view parsed SQL query
 * - Running state: Displays loading indicator while query executes
 * - Okay state: Shows the output table with query results or just the idle state
 *
 * The component listens for preview state updates from the backend and
 * emits events when the preview updates.
 */
export default {};
</script>

<script setup lang="ts">
import { ref } from "vue";

import { LoadingIcon } from "@knime/components";
import { KdsButton } from "@knime/kds-components";
import {
  OutputTablePreview,
  getScriptingService,
} from "@knime/scripting-editor";
import CircleCloseIcon from "@knime/styles/img/icons/circle-close.svg";
import CircleCloseInfoIcon from "@knime/styles/img/icons/circle-info.svg";

import DBLimitQuery from "./DBLimitQuery.vue";
import { type PreviewState, previewState } from "./preview-state";

const emit = defineEmits<{
  /** Fired when preview state changes (table data updated or error occurred) */
  "output-preview-updated": [];
}>();

/**
 * Controls visibility of the parsed/limited SQL query
 * Toggled by "View/Hide parsed statement" button
 */
const showLimitedQuery = ref(false);

const toggleLimitedQuery = () => {
  showLimitedQuery.value = !showLimitedQuery.value;
};

/**
 * Registers handler for preview state updates from backend
 */
getScriptingService().registerEventHandler(
  "updatePreviewState",
  (newState: PreviewState) => {
    previewState.value = newState;
    emit("output-preview-updated");
  },
);
</script>

<template>
  <template v-if="previewState.state === 'error'">
    <div class="error-container">
      <!-- Main error message -->
      <div class="message-row">
        <CircleCloseIcon class="error-icon" />
        <div class="error-text">{{ previewState.error }}</div>
      </div>

      <!-- Info message -->
      <div class="message-row">
        <CircleCloseInfoIcon class="info-icon" />
        <div class="info-text">
          The parsed statement adds a limit to the original SQL query to preview
          a extract of the data without changing the query logic.
        </div>
      </div>

      <div>
        <KdsButton
          variant="outlined"
          size="small"
          :label="
            showLimitedQuery ? 'Hide parsed statement' : 'View parsed statement'
          "
          @click="toggleLimitedQuery"
        />
      </div>

      <!-- Limited Query Display using DBLimitQuery Component -->
      <div v-if="showLimitedQuery && previewState.limitQuery">
        <DBLimitQuery />
      </div>
    </div>
  </template>

  <!-- Overlay loading indicator when running -->
  <div v-else-if="previewState.state === 'running'" class="loading-overlay">
    <div class="loading-info-row">
      <LoadingIcon class="loading-icon" />
      <span style="margin-left: 8px">Fetching data from database.</span>
    </div>
  </div>

  <!-- Keep OutputTablePreview mounted at all times -->
  <div v-show="previewState.state === 'okay'" class="output-table-preview">
    <OutputTablePreview
      no-data-text="To see the preview evaluate the query"
      @output-table-updated="emit('output-preview-updated')"
    />
  </div>
</template>

<style lang="postcss" scoped>
@import url("@knime/styles/css/mixins.css");

.error-container {
  display: table-column;
  max-width: 100%;
  overflow: hidden auto;

  /* No horizontal scroll */

  /* Vertical scroll when needed */
  overflow-wrap: break-word;
  background-color: var(--knime-white);

  .message-row {
    display: flex;
    gap: var(--space-8);
    justify-content: center;
    padding: var(--space-4) 0;
  }

  .error-icon {
    @mixin svg-icon-size 20;

    color: var(--knime-coral-dark);
    stroke: var(--knime-coral-dark);
  }

  .error-text {
    /* flex: 1 allows text to take remaining space after icon, enabling proper wrapping */
    flex: 1;
    font-family: "Roboto Mono", monospace, sans-serif;
    font-size: var(--space-12);
    line-height: 1.5;
    color: var(--knime-black);
  }

  .info-icon {
    @mixin svg-icon-size 16;

    color: var(--knime-cornflower);
    stroke: var(--knime-cornflower);
  }

  .info-text {
    /* flex: 1 allows text to take remaining space after icon, enabling proper wrapping */
    flex: 1;
    font-family: Roboto, sans-serif;
    font-size: var(--space-12);
    line-height: 1.5;

    /* Align text with icon */
    color: var(--knime-black);
  }
}

.loading-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  justify-content: center;
  background-color: var(--knime-white);

  .loading-info-row {
    display: flex;
    align-items: center;
    justify-content: center;
    font-family: Roboto, sans-serif;
    color: var(--knime-masala);
  }

  .loading-icon {
    @mixin svg-icon-size 24;

    margin: auto;
    stroke: var(--knime-masala);
  }
}

.output-table-preview {
  position: relative;
  height: 100%;
  overflow: auto;
}
</style>
