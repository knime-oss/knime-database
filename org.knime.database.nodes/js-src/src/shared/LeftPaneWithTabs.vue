<script setup lang="ts">
import { ref } from "vue";

import { KdsTabBar, type KdsTabBarItem } from "@knime/kds-components";

const { tabs, initialActiveTab } = defineProps<{
  tabs: KdsTabBarItem[];
  initialActiveTab: string;
}>();

const activeTab = ref(initialActiveTab);
</script>

<template>
  <div class="left-pane-container">
    <KdsTabBar
      v-model="activeTab"
      class="left-pane-tab-bar"
      name="leftPaneTabBar"
      :tabs="tabs"
      :full-width="true"
      :disabled="false"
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
  background-color: var(--kds-color-surface-default);
}

.left-pane-tab-bar {
  margin-top: var(--kds-spacing-container-0-5x);
  margin-right: var(--kds-spacing-container-0-5x);
  margin-left: var(--kds-spacing-container-0-5x);
}

.tab-content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}
</style>
