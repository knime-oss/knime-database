<script setup generic="Item" lang="ts">
import { KdsButton } from "@knime/kds-components";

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
    <KdsButton variant="outlined" label="Cancel" @click="emit('cancel')" />
    <KdsButton
      variant="filled"
      :disabled="!applyItem"
      :label="applyText"
      @click="emit('apply', applyItem!)"
    />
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
