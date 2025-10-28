import { describe, expect, it, vi } from "vitest";
import { mount } from "@vue/test-utils";

import { getScriptingService } from "@knime/scripting-editor";

import { getDBInitialData } from "@/shared/db-initial-data";
import DBEvaluateButton from "../DBEvaluateButton.vue";
import { previewState } from "../preview-state";

// Mock the scripting service only
vi.mock("@knime/scripting-editor", async () => {
  const actual = await vi.importActual("@knime/scripting-editor");
  return {
    ...actual,
    getScriptingService: vi.fn(),
  };
});

describe("DBEvaluateButton", () => {
  const setupMocks = () => {
    // Initialize preview state to okay
    previewState.value = {
      state: "okay",
      error: null,
      limitQuery: null,
    };

    // Create mock for sendToService
    const mockSendToService = vi.fn();
    vi.mocked(getScriptingService).mockReturnValue({
      sendToService: mockSendToService,
    } as any);

    return mockSendToService;
  };

  const doMount = (showButtonText: boolean = true) =>
    mount(DBEvaluateButton, { props: { showButtonText } });

  it("should disable button if session not active", () => {
    setupMocks();
    getDBInitialData().isSessionActive = false;

    const wrapper = doMount();
    const button = wrapper.find("button");

    expect(button.attributes("disabled")).toBeDefined();
  });

  it("should show running text while evaluation is running", () => {
    setupMocks();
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
    setupMocks();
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
    setupMocks();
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
    setupMocks();
    getDBInitialData().isSessionActive = true;

    const wrapper = doMount();
    const button = wrapper.find("button");
    expect(button.attributes("disabled")).toBeUndefined();
  });

  it("should evaluate preview on button click", async () => {
    const mockSendToService = setupMocks();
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
    expect(mockSendToService).toHaveBeenCalledWith(
      "evaluatePreview",
      expect.any(Array),
    );

    // Verify preview state changed to running
    expect(previewState.value.state).toBe("running");
  });

  it("should cancel evaluation on button click if running", async () => {
    const mockSendToService = setupMocks();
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
    expect(mockSendToService).toHaveBeenCalledWith("cancelPreviewEvaluation");
  });
});
