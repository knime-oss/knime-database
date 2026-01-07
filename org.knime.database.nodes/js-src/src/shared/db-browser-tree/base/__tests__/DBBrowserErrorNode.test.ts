import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import DBBrowserErrorNode from "../DBBrowserErrorNode.vue";

describe("DBBrowserErrorNode", () => {
  it("renders the error message as a pill", () => {
    const errorMessage = "Fetching data failed";
    const wrapper = mount(DBBrowserErrorNode, { props: { errorMessage } });

    const errorPill = wrapper.findComponent({ name: "Pill" });
    expect(errorPill.exists()).toBe(true);
    expect(errorPill.text()).toContain(errorMessage);
    expect(errorPill.props("variant")).toBe("error");
  });

  it("emits 'retry' event when retry button is clicked", async () => {
    const wrapper = mount(DBBrowserErrorNode, {
      props: { errorMessage: "Error occurred" },
    });

    const retryButton = wrapper.findComponent({ name: "KdsButton" });
    expect(retryButton.exists()).toBe(true);

    await retryButton.trigger("click");
    expect(wrapper.emitted()).toHaveProperty("retry");
  });
});
