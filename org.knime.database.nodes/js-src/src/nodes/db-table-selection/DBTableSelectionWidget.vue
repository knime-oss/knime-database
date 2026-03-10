<script setup lang="ts">
import { computed, inject, ref } from "vue";

import { Button, InlineMessage } from "@knime/components";
import {
  FieldControl,
  SettingsSubPanel,
  type VueControlProps,
} from "@knime/jsonforms";
import SelectTableIcon from "@knime/styles/img/icons/browse-db-table.svg";

import {
  DBBrowserTree,
  type DBBrowserTreeAPI,
} from "@/shared/db-browser-tree/base";

import CancelAndApplyButtons from "./CancelAndApplyButtons.vue";
import type { DBTableSelection } from "./types";

const props = defineProps<VueControlProps<DBTableSelection>>();

const options = computed(() => props.control.uischema.options!);
const areCatalogsSupported = computed<boolean>(
  () => options.value.catalogsSupported,
);
const dbConnectionError = computed<string | undefined>(
  () => options.value.dbConnectionError,
);
const isDbConnected = computed<boolean>(
  () => typeof dbConnectionError.value === "undefined",
);

const settingsSubPanelRef = ref<typeof SettingsSubPanel | null>(null);

const close = () => settingsSubPanelRef.value?.close();

const rpcService = inject<DBBrowserTreeAPI>("rpcService")!;
const onTableSelected = (selection: DBTableSelection) => {
  const newData: DBTableSelection = {
    tableName: selection.tableName,
    schemaName: selection.schemaName,
    catalogName: areCatalogsSupported.value
      ? (selection.catalogName ?? "")
      : "",
  };
  props.changeValue(newData);
  close();
};

const selectedTable = ref<DBTableSelection | undefined>();
</script>

<template>
  <div class="flex-column">
    <InlineMessage
      v-if="dbConnectionError"
      variant="info"
      title="Database not connected"
      :description="dbConnectionError"
    />

    <template v-if="areCatalogsSupported">
      <FieldControl field-name="catalogName" :control />
    </template>
    <FieldControl field-name="schemaName" :control />
    <FieldControl class="flex-grow" field-name="tableName" :control />
    <SettingsSubPanel
      ref="settingsSubPanelRef"
      hide-buttons-when-expanded
      :show-back-arrow="false"
      :background-color-override="'var(--knime-porcelain)'"
    >
      <template #expand-button="{ expand }">
        <Button
          primary
          compact
          :disabled="!isDbConnected"
          class="expand-button"
          @click="expand"
        >
          <span class="icon">
            <SelectTableIcon />
          </span>
          <span class="label">Browse</span>
        </Button>
      </template>
      <template #default>
        <DBBrowserTree
          v-model:selected-table="selectedTable"
          class="db-browser-tree"
          :backend="rpcService"
          :allow-views="control.uischema.options?.allowViews ?? false"
          interaction-mode="table-selection"
          @table-selection-confirmed="onTableSelected"
        />
      </template>
      <template #bottom-content>
        <CancelAndApplyButtons
          :apply-item="selectedTable"
          apply-text="Choose table"
          @cancel="close"
          @apply="onTableSelected"
        />
      </template>
    </SettingsSubPanel>
  </div>
</template>

<style lang="postcss">
@import url("@knime/kds-styles/kds-variables.css");
@import url("@knime/kds-styles/kds-legacy-theme.css");
</style>

<style lang="postcss" scoped>
.flex-column {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.db-browser-tree {
  margin-top: var(--space-16);
}

.expand-button {
  max-width: fit-content;
  margin-top: var(--space-8);
}
</style>
