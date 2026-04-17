import { expect } from "vitest";
import type { VueWrapper } from "@vue/test-utils";

import { InputOutputPane } from "@knime/scripting-editor";

import LeftPaneWithTabs from "@/shared/LeftPaneWithTabs.vue";
import DBSQLEditorTreeBrowser from "@/shared/db-browser-tree/DBSQLEditorTreeBrowser.vue";

export const expectTabBarComponents = (
  wrapper: VueWrapper,
  {
    inputOutputPaneVisible,
    dbSQLTreeBrowserVisible,
  }: { inputOutputPaneVisible: boolean; dbSQLTreeBrowserVisible: boolean },
) => {
  const tabBar = wrapper.findComponent(LeftPaneWithTabs);
  const inputOutputPane = tabBar.findComponent(InputOutputPane);
  const dbSQLTreeBrowser = tabBar.findComponent(DBSQLEditorTreeBrowser);

  expect(tabBar.exists()).toBe(true);
  expect(tabBar.isVisible()).toBe(true);

  expect(inputOutputPane.exists()).toBe(true);
  expect(inputOutputPane.isVisible()).toBe(inputOutputPaneVisible);

  expect(dbSQLTreeBrowser.exists()).toBe(true);
  expect(dbSQLTreeBrowser.isVisible()).toBe(dbSQLTreeBrowserVisible);
};
