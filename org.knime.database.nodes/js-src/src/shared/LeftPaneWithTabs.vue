<script setup lang="ts">
import { ref } from "vue";

import { CompactTabBar } from "@knime/scripting-editor";

const { tabs, initialActiveTab } = defineProps<{
  tabs: { value: string; label: string }[];
  initialActiveTab: string;
}>();
const activeTab = ref(initialActiveTab);
</script>

<template>
  <div class="left-pane-container">
    <CompactTabBar
      v-model="activeTab"
      name="leftPaneTabBar"
      :possible-values="tabs"
    />
    <template v-for="tab in tabs" :key="tab.value">
      <div v-show="activeTab === tab.value" class="tab-content">
        <slot :name="tab.value" />
      </div>
    </template>
  </div>
</template>

<style scoped lang="postcss">
.left-pane-container {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.tab-content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}
</style>
