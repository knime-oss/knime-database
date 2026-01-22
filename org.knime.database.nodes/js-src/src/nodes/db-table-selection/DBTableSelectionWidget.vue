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
  () => typeof dbConnectionError.value === "undefined"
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
    />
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
            class="db-browser-tree"
            :backend="rpcService"
            :allow-views="control.uischema.options?.allowViews"
            interaction-mode="table-selection"
            @table-selection-confirmed="onTableSelected"
          >
            <template #button="{ selectedTable }">
              <CancelAndApplyButtons
                :apply-item="selectedTable ?? null"
                apply-text="Choose table"
                @cancel="close"
                @apply="onTableSelected"
              />
            </template>
          </DBBrowserTree>
        </template>
      </SettingsSubPanel>
  </div>
</template>

<style lang="postcss" scoped>
.flex-column {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.db-browser-tree {
  margin-top: var(--space-16);
  /* to compensate the padding of the Form wrapper inside the SettingsSubPanel we should get rid of at some point */
  margin-bottom: calc(var(--space-8) * -1); 
}

.expand-button {
  max-width: fit-content;
  margin-top: var(--space-8);
}

</style>
