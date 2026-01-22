import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import CancelAndApplyButton from "../CancelAndApplyButtons.vue";

describe("CancelAndApplyButton", () => {
  const findCancelButton = (wrapper: ReturnType<typeof mount>) =>
    wrapper.findAll("button").at(0)!;

  const findApplyButton = (wrapper: ReturnType<typeof mount>) =>
    wrapper.findAll("button").at(1)!;

  it("emits cancel event when cancel button is clicked", async () => {
    const wrapper = mount(CancelAndApplyButton, {
      props: { applyItem: null },
    });

    const cancelButton = findCancelButton(wrapper);
    await cancelButton.trigger("click");

    expect(wrapper.emitted("cancel")).toHaveLength(1);
  });

  it("shows default apply text when applyText prop is not provided", () => {
    const wrapper = mount(CancelAndApplyButton, {
      props: { applyItem: { id: 1 } },
    });

    const applyButton = findApplyButton(wrapper);
    expect(applyButton.text()).toBe("Apply");
  });

  it("shows custom apply text when applyText prop is provided", () => {
    const wrapper = mount(CancelAndApplyButton, {
      props: {
        applyItem: { id: 1 },
        applyText: "Choose table",
      },
    });

    const applyButton = findApplyButton(wrapper);
    expect(applyButton.text()).toBe("Choose table");
  });

  it("disables apply button when applyItem is null", () => {
    const wrapper = mount(CancelAndApplyButton, {
      props: { applyItem: null },
    });

    const applyButton = findApplyButton(wrapper);
    expect(applyButton.attributes("disabled")).toBeDefined();
  });

  it("enables apply button when applyItem is provided", () => {
    const wrapper = mount(CancelAndApplyButton, {
      props: { applyItem: { id: 1 } },
    });

    const applyButton = findApplyButton(wrapper);
    expect(applyButton.attributes("disabled")).toBeUndefined();
  });

  it("emits apply event with the item when apply button is clicked", async () => {
    const testItem = { tableName: "users", schemaName: "public" };
    const wrapper = mount(CancelAndApplyButton, {
      props: { applyItem: testItem },
    });

    const applyButton = findApplyButton(wrapper);
    await applyButton.trigger("click");

    expect(wrapper.emitted("apply")).toHaveLength(1);
    expect(wrapper.emitted("apply")![0]).toEqual([testItem]);
  });
});
