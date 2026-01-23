<script setup generic="Item" lang="ts">
import { Button } from "@knime/components";

const { applyItem, applyText = "Apply" } = defineProps<{
  applyItem: Item | undefined;
  applyText?: string;
}>();

const emit = defineEmits<{
  (e: "cancel"): void;
  (e: "apply", item: Item): void;
}>();
</script>

<template>
  <div class="flex-row">
    <Button with-border compact @click="emit('cancel')">Cancel</Button>
    <Button
      compact
      primary
      :disabled="!applyItem"
      @click="emit('apply', applyItem!)"
      >{{ applyText }}</Button
    >
  </div>
</template>

<style scoped lang="postcss">
.flex-row {
  display: flex;
  flex-direction: row;
  gap: var(--space-4);
  justify-content: space-between;
  padding: var(--space-12) var(--space-16);
}
</style>
