import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import DBQueryDialog from "../DBQueryDialog.vue";

describe("DBQueryDialog", () => {
  it("renders the scripting editor", () => {
    const wrapper = mount(DBQueryDialog);
    expect(wrapper.findComponent({ name: "ScriptingEditor" }).exists()).toBe(
      true,
    );
  });
});
