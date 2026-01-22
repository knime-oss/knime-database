<script setup lang="ts">
import { computed, inject, ref } from "vue";

import { Button, InlineMessage } from "@knime/components";
import { SettingsSubPanel, type VueControlProps } from "@knime/jsonforms";
import SelectTableIcon from "@knime/styles/img/icons/browse-db-table.svg";

import {
  DBBrowserTree,
  type DBBrowserTreeAPI,
} from "@/shared/db-browser-tree/base";

import CancelAndApplyButtons from "./CancelAndApplyButtons.vue";
import FieldControl from "./FieldControl.vue";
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
  () =>
    typeof dbConnectionError.value === "undefined" ||
    dbConnectionError.value === "", // TODO what should it be now??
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
    <FieldControl
      field-name="schemaName"
      :control
      :options="{
        hideOnNull: true,
        default: '',
      }"
    />
    <div class="browse-button-flex-row">
      <FieldControl class="flex-grow" field-name="tableName" :control />
      <SettingsSubPanel
        ref="settingsSubPanelRef"
        hide-buttons-when-expanded
        :background-color-override="'var(--knime-porcelain)'"
      >
        <template #expand-button="{ expand }">
          <div class="flex-fixed expand-button-container">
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
          </div>
        </template>
        <template #default>
          <DBBrowserTree
            :backend="rpcService"
            :allow-views="control.uischema.options?.allowViews"
            interaction-mode="table-selection"
            @table-selection-confirmed="onTableSelected"
          >
            <template #button="{ selectedTable }">
              <CancelAndApplyButtons
                :apply-item="selectedTable"
                apply-text="Choose table"
                @cancel="close"
                @apply="onTableSelected"
              />
            </template>
          </DBBrowserTree>
        </template>
      </SettingsSubPanel>
    </div>
  </div>
</template>

<style lang="postcss" scoped>
.flex-column {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.browse-button-flex-row {
  display: flex;
  flex-direction: row;
  gap: var(--space-8);
  align-items: flex-end;

  & .flex-grow {
    flex: 1 1 0;
    min-width: 0;
  }

  & .flex-fixed {
    flex: 0 0 auto;
  }
}
</style>
