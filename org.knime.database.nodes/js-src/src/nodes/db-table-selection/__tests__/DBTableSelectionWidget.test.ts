import { describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";

import type { VueControlProps } from "@knime/jsonforms";

import DBBrowserTree from "@/shared/db-browser-tree/base/DBBrowserTree.vue";
import CancelAndApplyButtons from "../CancelAndApplyButtons.vue";
import DBTableSelectionWidget from "../DBTableSelectionWidget.vue";
import type { DBTableSelection } from "../types";

const createMockRpcService = () => ({
  getCatalogs: vi.fn(() =>
    Promise.resolve({
      data: null,
      fetchedAt: null,
      errorMessage: null,
      errorDetail: null,
    }),
  ),
  getSchemas: vi.fn(() =>
    Promise.resolve({
      data: ["schema1"],
      fetchedAt: Date.now(),
      errorMessage: null,
      errorDetail: null,
    }),
  ),
  getTables: vi.fn(() =>
    Promise.resolve({
      data: [
        {
          name: "users",
          type: "TABLE",
          insertionText: "users",
          containingSchema: "public",
          containingCatalog: "",
        },
      ],
      fetchedAt: Date.now(),
      errorMessage: null,
      errorDetail: null,
    }),
  ),
  getColumns: vi.fn(() =>
    Promise.resolve({
      data: [],
      fetchedAt: Date.now(),
      errorMessage: null,
      errorDetail: null,
    }),
  ),
  startFetchAllTables: vi.fn(() =>
    Promise.resolve({
      data: 0,
      fetchedAt: Date.now(),
      errorMessage: null,
      errorDetail: null,
    }),
  ),
  pollFetchAllTables: vi.fn(() =>
    Promise.resolve({ processedSchemaCount: 0, schemas: null }),
  ),
  stopFetchAllTables: vi.fn(() => Promise.resolve()),
});

const createMockControl = (
  options: Record<string, unknown> = {},
): VueControlProps<DBTableSelection> => ({
  control: {
    uischema: {
      options: {
        catalogsSupported: false,
        ...options,
      },
    } as any,
    data: {
      tableName: "",
      schemaName: "",
      catalogName: "",
    },
    schema: {},
    rootSchema: {},
    path: "test",
    enabled: true,
    visible: true,
    cells: [],
    renderers: [],
    config: {},
    description: "",
    label: "",
    errors: "",
    required: false,
    i18nKeyPrefix: "",
    id: "test-id",
  },
  changeValue: vi.fn(),
  handleChange: vi.fn(),
  disabled: false,
  isValid: true,
  messages: { errors: [] },
  onRegisterValidation: vi.fn(),
});

describe("DBTableSelectionWidget", () => {
  const closeMock = vi.fn();

  const doMount = async (
    controlOptions: Record<string, unknown> = {},
    rpcService = createMockRpcService(),
  ) => {
    closeMock.mockClear();
    const mockControl = createMockControl(controlOptions);
    const wrapper = mount(DBTableSelectionWidget, {
      props: mockControl,
      global: {
        provide: {
          rpcService,
        },
        stubs: {
          FieldControl: true,
          InlineMessage: true,
          SettingsSubPanel: {
            template: '<div><slot /><slot name="bottom-content" /></div>',
            methods: {
              close: closeMock,
            },
          },
          DBBrowserTree: true,
        },
      },
    });
    await flushPromises();
    return { wrapper, mockControl, rpcService };
  };

  describe("cancel and apply buttons", () => {
    it("renders CancelAndApplyButtons inside DBBrowserTree slot", async () => {
      const { wrapper } = await doMount();

      const cancelAndApplyButtons = wrapper.findComponent(
        // @ts-expect-error Vue Test Utils types do not yet support findComponent with generics
        CancelAndApplyButtons,
      );
      expect(cancelAndApplyButtons.exists()).toBe(true);
      // @ts-expect-error
      expect(cancelAndApplyButtons.props("applyText")).toBe("Choose table");
    });

    it("closes the panel when cancel is clicked", async () => {
      const { wrapper } = await doMount();

      const cancelAndApplyButtons = wrapper.findComponent(
        // @ts-expect-error Vue Test Utils types do not yet support findComponent with generics
        CancelAndApplyButtons,
      );
      // @ts-expect-error
      cancelAndApplyButtons.vm.$emit("cancel");
      await flushPromises();

      expect(closeMock).toHaveBeenCalled();
    });

    it("calls changeValue and closes panel when apply is clicked", async () => {
      const { wrapper, mockControl } = await doMount();

      const tableSelection = {
        tableName: "users",
        schemaName: "public",
        catalogName: "",
      };

      wrapper
        .findComponent(DBBrowserTree)
        .vm.$emit("update:selectedTable", tableSelection);
      await flushPromises();

      const cancelAndApplyButtons = wrapper.findComponent(
        // @ts-expect-error Vue Test Utils types do not yet support findComponent with generics
        CancelAndApplyButtons,
      );

      // @ts-expect-error
      expect(cancelAndApplyButtons.props("applyItem")).toEqual(tableSelection);
      // @ts-expect-error
      cancelAndApplyButtons.vm.$emit("apply", tableSelection);
      await flushPromises();

      expect(mockControl.changeValue).toHaveBeenCalledWith(tableSelection);
      expect(closeMock).toHaveBeenCalled();
    });

    it("clears catalogName when catalogs are not supported", async () => {
      const { wrapper, mockControl } = await doMount({
        catalogsSupported: false,
      });

      const cancelAndApplyButtons = wrapper.findComponent(
        // @ts-expect-error Vue Test Utils types do not yet support findComponent with generics
        CancelAndApplyButtons,
      );
      const tableSelection = {
        tableName: "users",
        schemaName: "public",
        catalogName: "mydb",
      };
      // @ts-expect-error
      cancelAndApplyButtons.vm.$emit("apply", tableSelection);
      await flushPromises();

      expect(mockControl.changeValue).toHaveBeenCalledWith({
        tableName: "users",
        schemaName: "public",
        catalogName: "",
      });
    });
  });
});
