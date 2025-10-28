import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import DBOutputPreview from "../DBOutputPreview.vue";
import { previewState } from "../preview-state";

describe("DBOutputPreview", () => {
  const doMount = () => mount(DBOutputPreview);

  it("should show limited query when 'View Parsed Statement' button is clicked", async () => {
    previewState.value = {
      state: "error",
      error: "Some error",
      limitQuery: "SELECT * FROM table LIMIT 100",
    };

    const wrapper = doMount();

    // Find and click the "View Parsed Statement" button
    const button = wrapper.find("button");
    await button.trigger("click");

    // Check that the DBLimitQuery component is now rendered
    const limitedQuery = wrapper.findComponent({ name: "DBLimitQuery" });
    expect(limitedQuery.exists()).toBe(true);

    // Verify button text changed to "Hide parsed statement"
    expect(button.text()).toContain("Hide parsed statement");
  });

  it("should enable the error container when an error is encountered", () => {
    previewState.value = {
      state: "error",
      error: "Some error",
      limitQuery: "someQuery",
    };

    const wrapper = doMount();
    const queryEditor = wrapper.find(".error-container");
    expect(queryEditor.attributes("disabled")).toBeUndefined();
  });

  it("should show loading indicator while evaluation is running", () => {
    previewState.value = {
      state: "running",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const queryEditor = wrapper.find(".loading-overlay");
    expect(queryEditor.exists()).toBe(true);
  });
});
