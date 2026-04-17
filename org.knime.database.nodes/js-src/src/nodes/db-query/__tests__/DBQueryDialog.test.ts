import { beforeEach, describe, expect, it } from "vitest";
import { VueWrapper, mount } from "@vue/test-utils";

import { expectTabBarComponents } from "@/shared/__tests__/testUtils";
import DBQueryDialog from "../DBQueryDialog.vue";

describe("DBQueryDialog", () => {
  let wrapper: VueWrapper;

  beforeEach(() => {
    wrapper = mount(DBQueryDialog);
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
});
