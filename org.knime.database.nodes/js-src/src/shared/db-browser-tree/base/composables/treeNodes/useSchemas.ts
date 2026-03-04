import { markRaw } from "vue";

import DBSchemaIcon from "@knime/styles/img/icons/db-schema.svg";

import type { DBTreeNodeOptions } from "../../DBBrowserNode.vue";

import type { FetchParameters } from ".";

type SchemaNode = DBTreeNodeOptions & {
  catalogName: string | null;
};

export const getSchemaKey = (catalog: string | null, schema: string) =>
  `${catalog ?? ""}_${schema}`;

export const useSchemas = ({
  backend,
  resolveResult,
}: FetchParameters<string[], SchemaNode>) => {
  const schemasToChildren = (catalog: string | null, schemas: string[]) =>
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

  const getSchemaNodes = async (catalog: string | null, forceReload: boolean) =>
    resolveResult(
      await backend.getSchemas(catalog, forceReload),
      (schemas) => schemasToChildren(catalog, schemas),
      "No schemas",
    );

  return { getSchemaNodes };
};
