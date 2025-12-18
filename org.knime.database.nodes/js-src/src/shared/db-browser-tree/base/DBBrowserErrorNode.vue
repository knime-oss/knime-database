<script setup lang="ts">
import { Pill } from "@knime/components";
import CloseIcon from "@knime/styles/img/icons/circle-close.svg";

import ReloadButton from "./ReloadButton.vue";

const { errorMessage } = defineProps<{
  errorMessage: string;
}>();

const emit = defineEmits<{
  (e: "retry"): void;
}>();
</script>

<template>
  <span class="tree-node">
    <Pill class="error-text" variant="error" :title="errorMessage">
      <CloseIcon />
      {{ errorMessage }}
    </Pill>
    <ReloadButton @click.stop="emit('retry')" />
  </span>
</template>

<style scoped lang="postcss">
.tree-node {
  display: flex;
  gap: var(--space-4);
  align-items: center;
  justify-content: space-between;
  width: 100%;

  .error-text {
    flex-shrink: 1;
    min-width: 0;
    overflow: hidden;
  }
}
</style>
