import type { DBTreeNodeOptions } from "../../DBBrowserNode.vue";
import type { Column } from "../../backend";

import type { FetchParameters } from ".";

type ColumnNode = DBTreeNodeOptions & {
  insertionText: string;
};

export const useColumns = ({
  backend,
  resolveResult,
}: FetchParameters<Column[], ColumnNode>) => {
  const columnsToChildren = (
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

  const getColumnNodes = async (
    catalog: string | null,
    schema: string,
    table: string,
    forceReload: boolean,
  ) =>
    resolveResult(
      await backend.getColumns(catalog, schema, table, forceReload),
      (columns) => columnsToChildren(catalog, schema, table, columns),
      "No columns",
    );

  return { getColumnNodes };
};
