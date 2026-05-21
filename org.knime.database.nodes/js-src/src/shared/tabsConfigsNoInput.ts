import { type KdsTabBarItem } from "@knime/kds-components";

export const leftPaneTabsNoInput: KdsTabBarItem[] = [
  {
    id: "db-browser",
    value: "db-browser",
    panelId: "database",
    label: "Database",
    accessory: {
      type: "icon",
      name: "db-database",
    },
  },
  {
    id: "flow-variables",
    value: "flow-variables",
    panelId: "flow-variables",
    label: "Flow variables",
    accessory: {
      type: "icon",
      name: "flow-variable-default",
    },
  },
];
