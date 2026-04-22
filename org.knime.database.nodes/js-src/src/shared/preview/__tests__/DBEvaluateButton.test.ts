import { beforeEach, describe, expect, it, vi } from "vitest";
import { mount } from "@vue/test-utils";

import { getScriptingService } from "@knime/scripting-editor";

import { getDBInitialData } from "@/shared/db-initial-data";
import DBEvaluateButton from "../DBEvaluateButton.vue";
import { previewState } from "../preview-state";

describe("DBEvaluateButton", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    // Initialize preview state to okay
    previewState.value = {
      state: "okay",
      error: null,
      limitQuery: null,
    };
  });

  const doMount = (showButtonText: boolean = true) =>
    mount(DBEvaluateButton, { props: { showButtonText } });

  it("should show cancel text while evaluation is running", () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "running",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const button = wrapper.find("button");

    expect(button.text()).toContain("Cancel");
  });

  it("should enable button if session is active", () => {
    getDBInitialData().isSessionActive = true;

    const wrapper = doMount();
    const button = wrapper.find("button");
    expect(button.attributes("disabled")).toBeUndefined();
  });

  it("should evaluate preview on button click", async () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "okay",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const button = wrapper.find("button");

    // Click the button
    await button.trigger("click");

    // Verify that sendToService was called with evaluatePreview
    expect(getScriptingService().sendToService).toHaveBeenCalledWith(
      "evaluatePreview",
      expect.any(Array),
    );

    // Verify preview state changed to running
    expect(previewState.value.state).toBe("running");
  });

  it("should cancel evaluation on button click if running", async () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "running",
      error: null,
      limitQuery: null,
    };
    const wrapper = doMount();
    const button = wrapper.find("button");

    // Click the button
    await button.trigger("click");

    // Verify that sendToService was called with cancelPreviewEvaluation
    expect(getScriptingService().sendToService).toHaveBeenCalledWith(
      "cancelPreviewEvaluation",
    );
  });

  it("should hide button text when showButtonText is false", () => {
    getDBInitialData().isSessionActive = true;

    const wrapper = doMount(false);
    const button = wrapper.find("button");

    expect(button.text()).toBe("");
  });

  it("should show 'Evaluate' text when not running", () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "okay",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const button = wrapper.find("button");

    expect(button.text()).toContain("Evaluate");
  });

  it("should show 'execute' icon when not running", () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "okay",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const kdsButton = wrapper.findComponent({ name: "KdsButton" });

    expect(kdsButton.props("leadingIcon")).toBe("execute");
  });

  it("should show 'x-close' icon when running", () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "running",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const kdsButton = wrapper.findComponent({ name: "KdsButton" });

    expect(kdsButton.props("leadingIcon")).toBe("x-close");
  });
});
