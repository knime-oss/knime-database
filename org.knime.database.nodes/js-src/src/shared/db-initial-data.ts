import {
  type GenericInitialData,
  type StaticCompletionItem,
  getInitialData,
} from "@knime/scripting-editor";

import type { NodeId } from "@/nodes-config";

export type DBInitialData = GenericInitialData & {
  /** Node ID for the KNIME node */
  nodeId: NodeId;
  /** Whether the database session is currently active */
  isSessionActive: boolean;
  /** Static completion items for SQL code completion */
  staticCompletionItems: StaticCompletionItem[];
};

export const getDBInitialData = (): DBInitialData =>
  getInitialData() as DBInitialData;
