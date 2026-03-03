import type { DBTreeNodeOptions } from "../../DBBrowserNode.vue";
import type { ErrorResult, Result } from "../../backend";

type ErrorNode = DBTreeNodeOptions & {
  hasChildren: false;
};

export const useErrors = (emitError: (errorResult: ErrorResult) => void) => {
  const isError = <T>(result: Result<T>): result is ErrorResult =>
    result.errorMessage !== null;

  let nextErrorKey = 0;
  const createErrorNode = (): ErrorNode => ({
    nodeKey: nextErrorKey++,
    name: "Fetching data failed",
    hasChildren: false,
    customSlot: "error-node",
  });

  let nextEmptyKey = 0;
  const createEmptyNode = (label: string): DBTreeNodeOptions => ({
    nodeKey: `empty_${nextEmptyKey++}`,
    name: label,
    hasChildren: false,
    customSlot: "empty-node",
  });

  const resultToChildrenAndTimestamp = <T, R>(
    result: Result<T>,
    dataToNodes: (data: T) => R[],
    emptyLabel: string,
  ) => {
    if (isError(result)) {
      emitError(result);
      return { children: [createErrorNode()], timestamp: null };
    }
    const children = dataToNodes(result.data);
    if (children.length === 0) {
      return {
        children: [createEmptyNode(emptyLabel)],
        timestamp: result.fetchedAt,
      };
    }
    return { children, timestamp: result.fetchedAt };
  };

  return { isError, createErrorNode, resultToChildrenAndTimestamp };
};
