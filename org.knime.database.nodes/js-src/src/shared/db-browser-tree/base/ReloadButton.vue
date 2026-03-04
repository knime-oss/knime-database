<script setup lang="ts">
import { ref } from "vue";
import { formatDistanceToNow } from "date-fns";

import { KdsButton } from "@knime/kds-components";

const { timestamp = null, variant = "transparent" } = defineProps<{
  timestamp?: number | null;
  variant?: "outlined" | "transparent";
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
    :variant="variant"
    leading-icon="reload"
    size="small"
    :title="reloadTooltip"
    @mouseover="updateReloadTooltip"
  />
</template>
