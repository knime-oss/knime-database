import { beforeEach, describe, expect, it } from "vitest";
import { VueWrapper, mount } from "@vue/test-utils";

import { InputOutputPane, getInitialData } from "@knime/scripting-editor";
import { NodeParametersPanel } from "@knime/scripting-editor/parameters";

import LeftPaneWithTabs from "@/shared/LeftPaneWithTabs.vue";
import { expectTabBarComponents } from "@/shared/__tests__/testUtils";
import DBSQLExecutorDialog from "../DBSQLExecutorDialog.vue";

describe("DBSQLExecutorDialog", () => {
  let wrapper: VueWrapper;

  beforeEach(() => {
    wrapper = mount(DBSQLExecutorDialog);
  });

  it("renders the scripting editor", () => {
    expect(wrapper.findComponent({ name: "ScriptingEditor" }).exists()).toBe(
      true,
    );
  });

  it("shows DBSQLEditorTreeBrowser", () => {
    expectTabBarComponents(wrapper, {
      inputOutputPaneVisible: false,
      dbSQLTreeBrowserVisible: true,
    });
  });

  it("shows flow variables tab with only flow variables", () => {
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
    expect(wrapper.findComponent(NodeParametersPanel).exists()).toBeTruthy();
  });
});
