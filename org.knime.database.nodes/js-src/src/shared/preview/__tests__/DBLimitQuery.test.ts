import { describe, expect, it, vi } from "vitest";
import { mount } from "@vue/test-utils";

import { editor } from "@knime/scripting-editor";

import DBLimitQuery from "../DBLimitQuery.vue";
import { previewState } from "../preview-state";

// Mock the editor module
vi.mock("@knime/scripting-editor", () => ({
  editor: {
    useCodeEditor: vi.fn(),
  },
}));

describe("DBLimitQuery", () => {
  // setup function to mock editor behavior in the original component
  const setupMocks = () => {
    const mockSetInitialText = vi.fn();

    vi.mocked(editor.useCodeEditor).mockReturnValue({
      setInitialText: mockSetInitialText,
    } as any);

    return mockSetInitialText;
  };

  const doMount = () => mount(DBLimitQuery);

  it("should show the correct limited query in the editor", () => {
    const mockSetInitialText = setupMocks();

    previewState.value = {
      state: "error",
      error: "Query error",
      limitQuery: "SomeLimitedQuery",
    };

    doMount();

    // Verify that setInitialText was called with the correct query
    expect(mockSetInitialText).toHaveBeenCalledWith("SomeLimitedQuery");
  });

  it("should display fallback text when limitQuery is null", () => {
    const mockSetInitialText = setupMocks();

    previewState.value = {
      state: "okay",
      error: null,
      limitQuery: null,
    };

    doMount();

    // Verify fallback text is set
    expect(mockSetInitialText).toHaveBeenCalledWith(
      "No limited query available.",
    );
  });
});
