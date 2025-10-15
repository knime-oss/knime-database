import { describe, expect, it } from "vitest";
import { nextTick } from "vue";
import { mount } from "@vue/test-utils";

import { CompactTabBar } from "@knime/scripting-editor";

import LeftPaneWithTabs from "../LeftPaneWithTabs.vue";

describe("LeftPaneWithTabs", () => {
  const doMount = (initialActiveTab: string) => {
    return mount(LeftPaneWithTabs, {
      props: {
        tabs: [
          { value: "content1", label: "Content 1" },
          { value: "content2", label: "Content 2" },
          { value: "content3", label: "Content 3" },
        ],
        initialActiveTab,
      },
      slots: {
        content1: "<div>Content 1</div>",
        content2: "<div>Content 2</div>",
        content3: "<div>Content 3</div>",
      },
    });
  };

  const findContentSlots = (wrapper: ReturnType<typeof doMount>) => {
    const tabContainers = wrapper.findAll(".tab-content");
    const content1 = tabContainers.find((tab) => tab.text() === "Content 1")!;
    const content2 = tabContainers.find((tab) => tab.text() === "Content 2")!;
    const content3 = tabContainers.find((tab) => tab.text() === "Content 3")!;
    return { content1, content2, content3 };
  };

  it("shows the initial tab content", () => {
    const wrapper = doMount("content2");
    const { content1, content2, content3 } = findContentSlots(wrapper);

    expect(content1.isVisible()).toBe(false);
    expect(content2.isVisible()).toBe(true);
    expect(content3.isVisible()).toBe(false);
  });

  it("switches tabs", async () => {
    // Mount with initial tab as content1
    const wrapper = doMount("content1");

    // Click on the third tab
    const tabBar = wrapper.findComponent(CompactTabBar);
    tabBar.vm.$emit("update:modelValue", "content3");
    await nextTick();

    // Retrieve content slots again
    const { content1, content2, content3 } = findContentSlots(wrapper);

    // Now, content3 is visible
    expect(content1.isVisible()).toBe(false);
    expect(content2.isVisible()).toBe(false);
    expect(content3.isVisible()).toBe(true);
  });
});
