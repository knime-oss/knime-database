<script setup lang="ts">
import { Pill } from "@knime/components";
import { Button } from "@knime/kds-components";
import CloseIcon from "@knime/styles/img/icons/circle-close.svg";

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
    <Button
      variant="transparent"
      icon="reload"
      size="small"
      @click.stop="emit('retry')"
    />
  </span>
</template>

<style scoped lang="postcss">
.tree-node {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  gap: var(--space-4);

  .error-text {
    flex-shrink: 1;
    min-width: 0;
    overflow: hidden;
  }
}
</style>
