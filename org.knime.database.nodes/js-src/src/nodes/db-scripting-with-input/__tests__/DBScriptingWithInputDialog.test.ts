import { beforeEach, describe, expect, it } from "vitest";
import { VueWrapper, mount } from "@vue/test-utils";

import { NodeParametersPanel } from "@knime/scripting-editor/parameters";

import { expectTabBarComponents } from "@/shared/__tests__/testUtils";
import DBScriptingWithInputDialog from "../DBScriptingWithInputDialog.vue";

describe("DBScriptingWithInputDialog", () => {
  let wrapper: VueWrapper;

  beforeEach(() => {
    wrapper = mount(DBScriptingWithInputDialog);
  });

  it("renders the scripting editor", () => {
    expect(wrapper.findComponent({ name: "ScriptingEditor" }).exists()).toBe(
      true,
    );
  });

  it("shows InputOutputPane and DBSQLEditorTreeBrowser", () => {
    expectTabBarComponents(wrapper, {
      inputOutputPaneVisible: true,
      dbSQLTreeBrowserVisible: false,
    });
  });

  it("shows NodeParametersPanel", () => {
    expect(wrapper.findComponent(NodeParametersPanel).exists()).toBeTruthy();
  });
});
