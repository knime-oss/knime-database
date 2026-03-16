import { type Component, markRaw } from "vue";

import DBSchemaIcon from "@knime/styles/img/icons/db-schema.svg";
import DBTableViewIcon from "@knime/styles/img/icons/db-table-view.svg";
import DBTableIcon from "@knime/styles/img/icons/db-table.svg";
import DBIcon from "@knime/styles/img/icons/db.svg";
import FolderIcon from "@knime/styles/img/icons/folder.svg";
import type { TreeNodeOptions } from "@knime/virtual-tree";

import type { DBTreeNodeOptions } from "../DBBrowserNode.vue";
import type { Table } from "../backend";

type SchemaNode = DBTreeNodeOptions & {
  catalogName: string | null;
};

type TableNode = DBTreeNodeOptions & {
  insertionText: string;
  catalogName: string | null;
  schemaName: string;
  source: Table;
};

type ColumnNode = DBTreeNodeOptions & {
  insertionText: string;
};

export const catalogsToChildren = (catalogs: string[]): TreeNodeOptions[] =>
  catalogs.map((catalog) => ({
    nodeKey: catalog,
    name: catalog,
    hasChildren: true,
    icon: markRaw(DBIcon),
    customSlot: "catalog-schema-node",
    matchableBySearch: true,
    continueSearchForChildren: true,
  }));

export const getSchemaKey = (catalog: string | null, schema: string) =>
  `${catalog ?? ""}_${schema}`;

export const schemasToChildren = (catalog: string | null, schemas: string[]) =>
  schemas.map(
    (schema): SchemaNode => ({
      catalogName: catalog,
      nodeKey: getSchemaKey(catalog, schema),
      name: schema,
      hasChildren: true,
      icon: markRaw(DBSchemaIcon),
      customSlot: "catalog-schema-node",
      matchableBySearch: true,
      continueSearchForChildren: true,
    }),
  );

const getTableNodeKey = (
  catalog: string | null,
  schema: string,
  table: string,
) => `${catalog ?? ""}_${schema}_table_${table}`;

export const tablesToChildren = (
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

export const columnsToChildren = (
  catalog: string | null,
  schema: string,
  table: string,
  columns: {
    name: string;
    alias: string | null;
    type: unknown;
    insertionText: string;
  }[],
) =>
  columns.map(
    (col) =>
      ({
        nodeKey: `${catalog ?? ""}_${schema}_${table}_${col.name}`,
        name: col.name,
        alias: col.alias,
        hasChildren: false,
        customSlot: "column-node",
        dataType: col.type,
        insertionText: col.insertionText,
        matchableBySearch: false,
        continueSearchForChildren: false,
      }) as ColumnNode,
  );
