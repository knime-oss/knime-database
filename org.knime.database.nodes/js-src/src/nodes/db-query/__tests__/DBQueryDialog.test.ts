import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import DBQueryDialog from "../DBQueryDialog.vue";

describe("DBQueryDialog", () => {
  it("mounts the component", () => {
    const wrapper = mount(DBQueryDialog);
    expect(wrapper.text()).toContain("Hello to the DB Query Node!");
  });
});
