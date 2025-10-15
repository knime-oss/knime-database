import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import { getDBInitialData } from "@/shared/db-initial-data";
import DBSQLEditorTreeBrowser from "../DBSQLEditorTreeBrowser.vue";
import DBBrowserTree from "../base/DBBrowserTree.vue";

describe("DBSQLEditorTreeBrowser", () => {
  it("shows empty state if there is is no active session", () => {
    getDBInitialData().isSessionActive = false;
    const wrapper = mount(DBSQLEditorTreeBrowser);

    expect(wrapper.text()).toContain("No database connected");
    expect(wrapper.findComponent(DBBrowserTree).exists()).toBeFalsy();
  });

  it("shows DB browser tree if there is an active session", () => {
    getDBInitialData().isSessionActive = true;

    const wrapper = mount(DBSQLEditorTreeBrowser);
    expect(wrapper.text()).not.toContain("No database connected");
    expect(wrapper.findComponent(DBBrowserTree).exists()).toBeTruthy();
  });
});
