import { describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";

import CancelAndApplyButtons from "../CancelAndApplyButtons.vue";
import DBTableSelectionWidget from "../DBTableSelectionWidget.vue";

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
});

const createMockControl = (options: Record<string, unknown> = {}) => ({
  control: {
    uischema: {
      options: {
        catalogsSupported: false,
        ...options,
      },
    },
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
  },
  changeValue: vi.fn(),
  handleChange: vi.fn(),
  disabled: false,
  isValid: true,
  messages: [],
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
            template: "<div><slot /></div>",
            methods: {
              close: closeMock,
            },
          },
          DBBrowserTree: {
            template:
              '<div><slot name="button" :selected-table="null" /></div>',
          },
        },
      },
    });
    await flushPromises();
    return { wrapper, mockControl, rpcService };
  };

  describe("cancel and apply buttons", () => {
    it("renders CancelAndApplyButtons inside DBBrowserTree slot", async () => {
      const { wrapper } = await doMount();

      const cancelAndApplyButtons = wrapper.findComponent(CancelAndApplyButtons);
      expect(cancelAndApplyButtons.exists()).toBe(true);
    });

    it("passes 'Choose table' as apply text to CancelAndApplyButtons", async () => {
      const { wrapper } = await doMount();

      const cancelAndApplyButtons = wrapper.findComponent(CancelAndApplyButtons);
      expect(cancelAndApplyButtons.props("applyText")).toBe("Choose table");
    });

    it("closes the panel when cancel is clicked", async () => {
      const { wrapper } = await doMount();

      const cancelAndApplyButtons = wrapper.findComponent(CancelAndApplyButtons);
      cancelAndApplyButtons.vm.$emit("cancel");
      await flushPromises();

      expect(closeMock).toHaveBeenCalled();
    });

    it("calls changeValue and closes panel when apply is clicked", async () => {
      const { wrapper, mockControl } = await doMount();

      const cancelAndApplyButtons = wrapper.findComponent(CancelAndApplyButtons);
      const tableSelection = {
        tableName: "users",
        schemaName: "public",
        catalogName: "",
      };
      cancelAndApplyButtons.vm.$emit("apply", tableSelection);
      await flushPromises();

      expect(mockControl.changeValue).toHaveBeenCalledWith({
        tableName: "users",
        schemaName: "public",
        catalogName: "",
      });
      expect(closeMock).toHaveBeenCalled();
    });

    it("preserves catalogName when catalogs are supported", async () => {
      const { wrapper, mockControl } = await doMount({
        catalogsSupported: true,
      });

      const cancelAndApplyButtons = wrapper.findComponent(CancelAndApplyButtons);
      const tableSelection = {
        tableName: "users",
        schemaName: "public",
        catalogName: "mydb",
      };
      cancelAndApplyButtons.vm.$emit("apply", tableSelection);
      await flushPromises();

      expect(mockControl.changeValue).toHaveBeenCalledWith({
        tableName: "users",
        schemaName: "public",
        catalogName: "mydb",
      });
    });

    it("clears catalogName when catalogs are not supported", async () => {
      const { wrapper, mockControl } = await doMount({
        catalogsSupported: false,
      });

      const cancelAndApplyButtons = wrapper.findComponent(CancelAndApplyButtons);
      const tableSelection = {
        tableName: "users",
        schemaName: "public",
        catalogName: "mydb",
      };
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
