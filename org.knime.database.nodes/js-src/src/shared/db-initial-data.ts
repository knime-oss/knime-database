import {
  type GenericInitialData,
  getInitialData,
} from "@knime/scripting-editor";

import type { NodeId } from "@/nodes-config";

export type DBInitialData = GenericInitialData & {
  /** Node ID for the KNIME node */
  nodeId: NodeId;
  /** Whether the database session is currently active */
  isSessionActive: boolean;
};

export const getDBInitialData = (): DBInitialData =>
  getInitialData() as DBInitialData;
