import { describe, expect, it } from "vitest";
import { nextTick } from "vue";
import { mount } from "@vue/test-utils";

import { KdsTabBar, type KdsTabBarItem } from "@knime/kds-components";

import LeftPaneWithTabs from "../LeftPaneWithTabs.vue";

describe("LeftPaneWithTabs", () => {
  const tabs: KdsTabBarItem[] = [
    {
      id: "input",
      value: "input",
      panelId: "input",
      label: "Input",
      accessory: {
        type: "icon",
        name: "db-table",
      },
    },
    {
      id: "database",
      value: "db-browser",
      panelId: "database",
      label: "Database",
      accessory: {
        type: "icon",
        name: "db-database",
      },
    },
  ];

  const doMount = (initialActiveTab: string) => {
    return mount(LeftPaneWithTabs, {
      props: {
        tabs,
        initialActiveTab,
      },
      slots: {
        input: "<div>Input</div>",
        "db-browser": "<div>Database</div>",
      },
    });
  };

  const findContentSlots = (wrapper: ReturnType<typeof doMount>) => {
    const tabContainers = wrapper.findAll(".tab-content");
    const input = tabContainers[0];
    const dbBrowser = tabContainers[1];
    return { input, dbBrowser };
  };

  it("shows the initial tab content", () => {
    const wrapper = doMount("db-browser");
    const { input, dbBrowser } = findContentSlots(wrapper);

    expect(input.isVisible()).toBe(false);
    expect(dbBrowser.isVisible()).toBe(true);
  });

  it("switches tabs", async () => {
    const wrapper = doMount("input");

    const tabBar = wrapper.findComponent(KdsTabBar);
    tabBar.vm.$emit("update:modelValue", "db-browser");
    await nextTick();

    const { input, dbBrowser } = findContentSlots(wrapper);

    expect(input.isVisible()).toBe(false);
    expect(dbBrowser.isVisible()).toBe(true);
  });
});
