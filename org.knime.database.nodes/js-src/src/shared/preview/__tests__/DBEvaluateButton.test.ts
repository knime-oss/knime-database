import { beforeEach, describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";

import { getScriptingService } from "@knime/scripting-editor";

import { getDBInitialData } from "@/shared/db-initial-data";
import DBEvaluateButton from "../DBEvaluateButton.vue";
import { previewState } from "../preview-state";

describe("DBEvaluateButton", () => {
  beforeEach(() => {
    // Initialize preview state to okay
    previewState.value = {
      state: "okay",
      error: null,
      limitQuery: null,
    };
  });

  const doMount = (showButtonText: boolean = true) =>
    mount(DBEvaluateButton, { props: { showButtonText } });

  it("should disable button if session not active", () => {
    getDBInitialData().isSessionActive = false;

    const wrapper = doMount();
    const button = wrapper.find("button");

    expect(button.attributes("disabled")).toBeDefined();
  });

  it("should show running text while evaluation is running", () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "running",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const button = wrapper.find("button");

    expect(button.text()).toContain("Running ...");
  });

  it("should show cancel text if evaluation is running and mouse is over button", async () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "running",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const button = wrapper.find("button");

    // Trigger mouseover event
    await button.trigger("mouseover");

    // Should now show "Cancel" instead of "Running ..."
    expect(button.text()).toContain("Cancel");
  });

  it("should show running from cancel if mouseleave over button event is triggered", async () => {
    getDBInitialData().isSessionActive = true;
    previewState.value = {
      state: "running",
      error: null,
      limitQuery: null,
    };

    const wrapper = doMount();
    const button = wrapper.find("button");

    // Trigger mouseleave event
    await button.trigger("mouseleave");

    // Should now show "Cancel" instead of "Running ..."
    expect(button.text()).toContain("Running ...");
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
});
