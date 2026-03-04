import { type Component, markRaw } from "vue";

import DBTableViewIcon from "@knime/styles/img/icons/db-table-view.svg";
import DBTableIcon from "@knime/styles/img/icons/db-table.svg";
import FolderIcon from "@knime/styles/img/icons/folder.svg";
import type { TreeNodeOptions } from "@knime/virtual-tree";

import type { DBTreeNodeOptions } from "../../DBBrowserNode.vue";
import type { Result, Table } from "../../backend";

import type { FetchParameters } from ".";
import { getSchemaKey } from "./useSchemas";

type TableNode = DBTreeNodeOptions & {
  insertionText: string;
  catalogName: string | null;
  schemaName: string;
  source: Table;
};

const getTableNodeKey = (
  catalog: string | null,
  schema: string,
  table: string,
) => `${catalog ?? ""}_${schema}_table_${table}`;

export const useTables = ({
  backend,
  resolveResult,
}: FetchParameters<Table[], TreeNodeOptions>) => {
  const tablesToChildren = (
    catalog: string | null,
    schema: string,
    tablesAndViews: Table[],
  ) => {
    const tables = tablesAndViews.filter((t) => t.type === "TABLE");
    const views = tablesAndViews.filter((t) => t.type === "VIEW");

    const childNode =
      (icon: Component) =>
      (table: Table): TableNode => ({
        catalogName: catalog,
        schemaName: schema,
        source: table,
        nodeKey: getTableNodeKey(catalog, schema, table.name),
        name: table.name,
        icon,
        hasChildren: true,
        customSlot: "table-node",
        insertionText: table.insertionText,
        matchableBySearch: true,
        continueSearchForChildren: false,
      });

    const tablesNode: TreeNodeOptions = {
      nodeKey: `${getSchemaKey(catalog, schema)}_tables`,
      name: "Tables",
      hasChildren: true,
      icon: markRaw(FolderIcon),
      children: tables.map(childNode(markRaw(DBTableIcon))),
      matchableBySearch: false,
      continueSearchForChildren: true,
    };

    const viewsNode: TreeNodeOptions = {
      nodeKey: `${getSchemaKey(catalog, schema)}_views`,
      name: "Views",
      hasChildren: true,
      icon: markRaw(FolderIcon),
      children: views.map(childNode(markRaw(DBTableViewIcon))),
      matchableBySearch: false,
      continueSearchForChildren: true,
    };

    return [
      ...(tables.length > 0 ? [tablesNode] : []),
      ...(views.length > 0 ? [viewsNode] : []),
    ];
  };

  const resolveTableResult = (
    catalog: string | null,
    schema: string,
    result: Result<Table[]>,
  ) =>
    resolveResult(
      result,
      (tablesAndViews) => tablesToChildren(catalog, schema, tablesAndViews),
      "No tables or views",
    );

  const getTableNodes = async (
    catalog: string | null,
    schema: string,
    allowViews: boolean,
    forceReload: boolean,
  ) =>
    resolveTableResult(
      catalog,
      schema,
      await backend.getTables(catalog, schema, allowViews, forceReload),
    );

  return { getTableNodes, resolveTableResult };
};
