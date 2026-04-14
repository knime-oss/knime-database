import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import { InputOutputPane, getInitialData } from "@knime/scripting-editor";
import { NodeParametersPanel } from "@knime/scripting-editor/parameters";

import LeftPaneWithTabs from "@/shared/LeftPaneWithTabs.vue";
import DBSQLEditorTreeBrowser from "@/shared/db-browser-tree/DBSQLEditorTreeBrowser.vue";
import DBSQLExecutorDialog from "../DBSQLExecutorDialog.vue";

describe("DBSQLExecutorDialog", () => {
  it("renders the scripting editor", () => {
    const wrapper = mount(DBSQLExecutorDialog);
    expect(wrapper.findComponent({ name: "ScriptingEditor" }).exists()).toBe(
      true,
    );
  });

  it("shows DBSQLEditorTreeBrowser", () => {
    const wrapper = mount(DBSQLExecutorDialog);
    const tabBar = wrapper.findComponent(LeftPaneWithTabs);
    const inputOutputPane = tabBar.findComponent(InputOutputPane);
    const dbSQLTreeBrowser = tabBar.findComponent(DBSQLEditorTreeBrowser);

    // Shows the tab bar
    expect(tabBar.exists()).toBe(true);
    expect(tabBar.isVisible()).toBe(true);

    // Shows the DB SQL Tree Browser
    expect(dbSQLTreeBrowser.exists()).toBe(true);
    expect(dbSQLTreeBrowser.isVisible()).toBe(true);

    // Mounts the input output pane but not visible initially
    expect(inputOutputPane.exists()).toBe(true);
    expect(inputOutputPane.isVisible()).toBe(false);
  });

  it("shows flow variables tab with only flow variables", () => {
    const wrapper = mount(DBSQLExecutorDialog);
    const tabBar = wrapper.findComponent(LeftPaneWithTabs);
    const inputOutputPane = tabBar.findComponent(InputOutputPane);

    // Check that flow variables tab exists
    const flowVariablesTab = tabBar
      .findAll(".kds-tab")
      .find((tab) => tab.text() === "Flow variables");
    expect(flowVariablesTab).toBeDefined();

    // Check that the input output pane has the flow variables params
    expect(inputOutputPane.props("inputOutputItems")).toEqual([
      getInitialData().flowVariables,
    ]);
  });

  it("shows NodeParametersPanel", () => {
    const wrapper = mount(DBSQLExecutorDialog);
    expect(wrapper.findComponent(NodeParametersPanel).exists()).toBeTruthy();
  });
});
