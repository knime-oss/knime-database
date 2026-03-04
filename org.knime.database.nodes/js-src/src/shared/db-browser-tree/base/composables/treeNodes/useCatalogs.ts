import { markRaw } from "vue";

import DBIcon from "@knime/styles/img/icons/db.svg";
import type { TreeNodeOptions } from "@knime/virtual-tree";

import type { DBBrowserTreeAPI } from "../../backend";

export const useCatalogs = ({ backend }: { backend: DBBrowserTreeAPI }) => {
  const getCatalogs = (forceReload: boolean) =>
    backend.getCatalogs(forceReload);

  const catalogsToChildren = (catalogs: string[]): TreeNodeOptions[] =>
    catalogs.map((catalog) => ({
      nodeKey: catalog,
      name: catalog,
      hasChildren: true,
      icon: markRaw(DBIcon),
      customSlot: "catalog-schema-node",
      matchableBySearch: true,
      continueSearchForChildren: true,
    }));

  return { getCatalogs, catalogsToChildren };
};
