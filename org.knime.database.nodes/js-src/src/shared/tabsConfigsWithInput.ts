import { type KdsTabBarItem } from "@knime/kds-components";

export const leftPaneTabsWithInput: KdsTabBarItem[] = [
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
