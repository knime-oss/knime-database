import { describe, expect, it, vi } from "vitest";
import { mount } from "@vue/test-utils";
import { formatDistanceToNow } from "date-fns";

import ReloadButton from "../ReloadButton.vue";

// Mock date-fns
vi.mock("date-fns", () => ({
  formatDistanceToNow: vi.fn(() => "5 minutes ago"),
}));

describe("ReloadButton", () => {
  it("shows timestamp tooltip", async () => {
    const timestamp = new Date(2000, 0, 1).getTime();

    const wrapper = mount(ReloadButton, { props: { timestamp } });

    const reloadButton = wrapper.findComponent({ name: "KdsButton" });
    expect(reloadButton.exists()).toBe(true);

    // Initial tooltip should be empty
    expect(reloadButton.attributes("title")).toBeUndefined();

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
});
