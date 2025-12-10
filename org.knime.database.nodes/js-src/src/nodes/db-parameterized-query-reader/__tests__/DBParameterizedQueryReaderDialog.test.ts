import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import { InputOutputPane } from "@knime/scripting-editor";
import { NodeParametersPanel } from "@knime/scripting-editor/parameters";

import LeftPaneWithTabs from "@/shared/LeftPaneWithTabs.vue";
import DBSQLEditorTreeBrowser from "@/shared/db-browser-tree/DBSQLEditorTreeBrowser.vue";
import DBParameterizedQueryReaderDialog from "../DBParameterizedQueryReaderDialog.vue";

describe("DBParameterizedQueryReaderDialog", () => {
  it("renders the scripting editor", () => {
    const wrapper = mount(DBParameterizedQueryReaderDialog);
    expect(wrapper.findComponent({ name: "ScriptingEditor" }).exists()).toBe(
      true,
    );
  });

  it("shows InputOutputPane and DBSQLEditorTreeBrowser", () => {
    const wrapper = mount(DBParameterizedQueryReaderDialog);
    const tabBar = wrapper.findComponent(LeftPaneWithTabs);
    const inputOutputPane = tabBar.findComponent(InputOutputPane);
    const dbSQLTreeBrowser = tabBar.findComponent(DBSQLEditorTreeBrowser);

    // Shows the tab bar
    expect(tabBar.exists()).toBe(true);
    expect(tabBar.isVisible()).toBe(true);

    // Mounts the input output pane
    expect(inputOutputPane.exists()).toBe(true);
    expect(inputOutputPane.isVisible()).toBe(true);

    // Shows the DB SQL Tree Browser but not visible initially
    expect(dbSQLTreeBrowser.exists()).toBe(true);
    expect(dbSQLTreeBrowser.isVisible()).toBe(false);
  });

  it("shows NodeParametersPanel", () => {
    const wrapper = mount(DBParameterizedQueryReaderDialog);
    expect(wrapper.findComponent(NodeParametersPanel).exists()).toBeTruthy();
  });
});
