import { describe, expect, it, vi } from "vitest";
import { markRaw } from "vue";
import { mount } from "@vue/test-utils";
import { formatDistanceToNow } from "date-fns";

import { FunctionButton } from "@knime/components";
import { DataType } from "@knime/kds-components";
import ReloadIcon from "@knime/styles/img/icons/reload.svg";

import DBMetadataNode, {
  type DBMetadataTreeNode,
  type DBTreeNodeOptions,
} from "../DBMetadataNode.vue";

// Mock date-fns
vi.mock("date-fns", () => ({
  formatDistanceToNow: vi.fn(() => "5 minutes ago"),
}));

describe("DBMetadataNode", () => {
  /** Mounts the component with default props that can be overridden */
  const doMount = (
    overrides: {
      node?: Partial<DBMetadataTreeNode>;
      origin?: Partial<DBTreeNodeOptions>;
      timestamp?: number | null;
    } = {},
  ) => {
    const defaultNode: DBMetadataTreeNode = {
      key: "test-key",
      name: "test-node",
      level: 0,
      parentKeys: [],
      hasChildren: false,
      children: [],
      loading: false,
      showCheckbox: false,
      parentKey: undefined,
      origin: {
        nodeKey: "test-key",
        name: "test-node",
        hasChildren: false,
      },
    };

    const node = { ...defaultNode, ...overrides.node };
    if (overrides.origin) {
      node.origin = { ...defaultNode.origin, ...overrides.origin };
    }

    return mount(DBMetadataNode, {
      props: {
        node,
        timestamp:
          "timestamp" in overrides
            ? overrides.timestamp
            : new Date(2000, 0, 1).getTime(),
      },
    });
  };

  describe("rendering behavior", () => {
    it("should render node name correctly", () => {
      const wrapper = doMount({ node: { name: "My Test Node" } });
      expect(wrapper.text()).toContain("My Test Node");
    });

    it("should render node icon when provided", () => {
      // Create a mock icon component
      const MockIcon = markRaw({ name: "MockIcon", template: "<svg />" });

      const wrapper = doMount({
        node: { name: "Test Node", icon: MockIcon },
      });

      const iconComponent = wrapper.findComponent(MockIcon);
      expect(iconComponent.exists()).toBe(true);
    });

    it("should show DataType icon for column nodes", () => {
      const wrapper = doMount({
        node: { name: "column1" },
        origin: {
          dataType: {
            knimeTypeId: "org.knime.core.data.StringValue",
            sqlType: "VARCHAR(255)",
          },
        },
      });

      const dataTypeComponent = wrapper.findComponent(DataType);
      expect(dataTypeComponent.exists()).toBe(true);
      expect(dataTypeComponent.props("iconName")).toBe(
        "org.knime.core.data.StringValue",
      );
      expect(dataTypeComponent.props("iconTitle")).toBe("VARCHAR(255)");
    });

    it("should not show DataType icon for non-column nodes", () => {
      const wrapper = doMount({ node: { name: "schema1" } });

      const dataTypeComponent = wrapper.findComponent(DataType);
      expect(dataTypeComponent.exists()).toBe(false);
    });

    it("should show reload button only when timestamp provided", () => {
      // With timestamp
      const wrapperWithTimestamp = doMount();
      expect(wrapperWithTimestamp.findComponent(FunctionButton).exists()).toBe(
        true,
      );

      // Without timestamp
      const wrapperWithoutTimestamp = doMount({ timestamp: null });
      expect(
        wrapperWithoutTimestamp.findComponent(FunctionButton).exists(),
      ).toBe(false);
    });

    it("should render ReloadIcon in the reload button", () => {
      const wrapper = doMount();

      const reloadButton = wrapper.findComponent(FunctionButton);
      const reloadIcon = reloadButton.findComponent(ReloadIcon);
      expect(reloadIcon.exists()).toBe(true);
    });
  });

  it("shows timestamp tooltip", async () => {
    const timestamp = new Date(2000, 0, 1).getTime();

    const wrapper = doMount({ timestamp });

    const reloadButton = wrapper.findComponent(FunctionButton);
    expect(reloadButton.exists()).toBe(true);

    // Initial tooltip should be empty
    expect(reloadButton.attributes("title")).toBe("");

    // Trigger mouseover to update the tooltip
    await reloadButton.trigger("mouseover");

    // Verify formatDistanceToNow was called with correct parameters
    expect(formatDistanceToNow).toHaveBeenCalledWith(new Date(timestamp), {
      addSuffix: true,
    });

    // Verify the tooltip shows the expected format
    expect(reloadButton.attributes("title")).toBe("Fetched 5 minutes ago");

    vi.mocked(formatDistanceToNow).mockReturnValueOnce("just now");

    // Trigger mouseover again to update the tooltip
    await reloadButton.trigger("mouseover");

    // Verify the tooltip updates
    expect(reloadButton.attributes("title")).toBe("Fetched just now");
  });

  it("emits reload event when reload button clicked", async () => {
    const timestamp = new Date(2000, 0, 1).getTime();

    const wrapper = doMount({ timestamp });

    const reloadButton = wrapper.findComponent(FunctionButton);
    expect(reloadButton.exists()).toBe(true);

    // Click the reload button
    await reloadButton.trigger("click");

    // Verify the reload event was emitted
    expect(wrapper.emitted()).toHaveProperty("reload");
    expect(wrapper.emitted("reload")).toHaveLength(1);
    // The event should have no payload
    expect(wrapper.emitted("reload")?.[0]).toEqual([]);
  });
});
