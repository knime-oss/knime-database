import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ref } from "vue";
import { flushPromises } from "@vue/test-utils";

import type { DBBrowserTreeAPI, Result, Table } from "../../backend";
import { useFetchAll } from "../useFetchAll";

const successResult = <T>(data: T): Result<T> => ({
  data,
  fetchedAt: 100,
  errorMessage: null,
  errorDetail: null,
});

describe("useFetchAll", () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("starts the background fetch, polls until complete, and calls refreshTree", async () => {
    const tables: Table[] = [
      {
        name: "table1",
        type: "TABLE",
        insertionText: "table1",
        containingSchema: "schema1",
        containingCatalog: "",
      },
    ];
    const forNodeKey = vi.fn();
    const resolveTableResult = vi.fn(() => ({ forNodeKey }));

    const backend: Pick<
      DBBrowserTreeAPI,
      "startFetchAllTables" | "pollFetchAllTables" | "stopFetchAllTables"
    > = {
      startFetchAllTables: vi.fn(() =>
        Promise.resolve(successResult(1) as Result<number>),
      ),
      pollFetchAllTables: vi
        .fn()
        .mockResolvedValueOnce({ processedSchemaCount: 0, schemas: null })
        .mockResolvedValueOnce({
          processedSchemaCount: 1,
          schemas: successResult([
            { schema: "schema1", catalog: null, tables, fetchedAt: 100 },
          ]),
        }),
      stopFetchAllTables: vi.fn(() => Promise.resolve()),
    };

    const { handleFetchAll } = useFetchAll({
      getRootNodes: () => [],
      getRootIsError: () => false,
      nodeIsLoaded: vi.fn(() => false),
      backend: backend as DBBrowserTreeAPI,
      allowViews: true,
      supportsCatalogs: ref(false),
      getSchemaNodes: vi.fn(),
      resolveTableResult,
      getSchemaKey: (catalog, schema) => `${catalog ?? ""}_${schema}`,
      isError: (result) => result.errorMessage !== null,
      emitError: vi.fn(),
    });

    const fetchAllPromise = handleFetchAll();
    await flushPromises();
    expect(backend.startFetchAllTables).toHaveBeenCalledWith(true);

    // First poll: schemas not yet ready
    await vi.advanceTimersByTimeAsync(1000);
    await flushPromises();

    expect(forNodeKey).not.toHaveBeenCalled();

    // Second poll: all schemas ready — resolves the handleFetchAll promise
    await vi.advanceTimersByTimeAsync(1000);
    await flushPromises();
    await fetchAllPromise;

    expect(resolveTableResult).toHaveBeenCalledWith(
      null,
      "schema1",
      expect.objectContaining({ data: tables }),
    );
    expect(forNodeKey).toHaveBeenCalledWith("_schema1");
    expect(backend.stopFetchAllTables).toHaveBeenCalled();
  });
});
