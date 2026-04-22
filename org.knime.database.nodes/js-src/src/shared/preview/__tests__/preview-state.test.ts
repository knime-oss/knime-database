import { beforeEach, describe, expect, it } from "vitest";

import {
  previewState,
  setErrorState,
  setOkayState,
  setRunningState,
} from "../preview-state";

describe("preview-state", () => {
  beforeEach(() => {
    setOkayState();
  });

  it("initializes with okay state", () => {
    expect(previewState.value).toEqual({
      state: "okay",
      error: null,
      limitQuery: null,
    });
  });

  it("sets error state with error and limitQuery", () => {
    setErrorState("Query failed", "SELECT * FROM t LIMIT 100");

    expect(previewState.value).toEqual({
      state: "error",
      error: "Query failed",
      limitQuery: "SELECT * FROM t LIMIT 100",
    });
  });

  it("sets error state with null limitQuery", () => {
    setErrorState("Query failed", null);

    expect(previewState.value).toEqual({
      state: "error",
      error: "Query failed",
      limitQuery: null,
    });
  });

  it("sets okay state", () => {
    setRunningState();
    setOkayState();

    expect(previewState.value).toEqual({
      state: "okay",
      error: null,
      limitQuery: null,
    });
  });

  it("sets running state", () => {
    setRunningState();

    expect(previewState.value).toEqual({
      state: "running",
      error: null,
      limitQuery: null,
    });
  });
});
