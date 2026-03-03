import type { TreeNodeOptions } from "@knime/virtual-tree";

import type { DBBrowserTreeAPI, Result } from "../../backend";

export type ResolveResultToChildren<T, R extends TreeNodeOptions> = (
  result: Result<T>,
  dataToNodes: (data: T) => R[],
  emptyLabel: string,
) => {
  forNodeKey: (nodeKey: string | number | symbol) => R[];
};

export type FetchParameters<T, R extends TreeNodeOptions> = {
  backend: DBBrowserTreeAPI;
  resolveResult: ResolveResultToChildren<T, R>;
};
