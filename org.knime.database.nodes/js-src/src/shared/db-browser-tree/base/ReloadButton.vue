<script setup lang="ts">
import { ref } from "vue";
import { formatDistanceToNow } from "date-fns";

import { KdsButton } from "@knime/kds-components";

const { timestamp = null } = defineProps<{
  timestamp?: number | null;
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
    leading-icon="reload"
    size="small"
    :title="reloadTooltip"
    @mouseover="updateReloadTooltip"
  />
</template>
