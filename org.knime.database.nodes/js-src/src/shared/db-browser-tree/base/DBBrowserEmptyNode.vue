<script setup lang="ts">
const { label } = defineProps<{ label: string }>();
</script>

<template>
  <span class="tree-node"> {{ label }} </span>
</template>

<style scoped lang="postcss">
.tree-node {
  font-style: italic;
  color: var(--knime-dove-gray);
}
</style>
