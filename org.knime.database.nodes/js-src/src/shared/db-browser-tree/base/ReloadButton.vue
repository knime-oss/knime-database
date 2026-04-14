<script setup lang="ts">
import { ref } from "vue";
import { formatDistanceToNow } from "date-fns";

import { KdsButton } from "@knime/kds-components";

const { timestamp = null, icon = "reload" } = defineProps<{
  timestamp?: number | null;
  icon?: "reload" | "db-fetch";
}>();

const reloadTooltip = ref<string>();
const updateReloadTooltip = () => {
  reloadTooltip.value = timestamp
    ? `Fetched ${formatDistanceToNow(new Date(timestamp), { addSuffix: true })}`
    : undefined;
};
</script>

<template>
  <KdsButton
    variant="transparent"
    size="small"
    :leading-icon="icon"
    ariaLabel="Reload"
    :title="reloadTooltip"
    @mouseover="updateReloadTooltip"
  />
</template>
