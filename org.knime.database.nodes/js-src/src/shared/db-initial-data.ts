import {
  type GenericInitialData,
  getInitialData,
} from "@knime/scripting-editor";

import type { NodeId } from "@/nodes-config";

export type DBInitialData = GenericInitialData & {
  nodeId: NodeId;
};

export const getDBInitialData = (): DBInitialData =>
  getInitialData() as DBInitialData;
