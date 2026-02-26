import {
  type GenericInitialData,
  type StaticCompletionItem,
  getInitialData,
} from "@knime/scripting-editor";

import type { NodeId } from "@/nodes-config";

type CompletionItems = {
  inputs: StaticCompletionItem[];
  keywords: string[];
  functions: string[];
};

export type DBInitialData = GenericInitialData & {
  /** Node ID for the KNIME node */
  nodeId: NodeId;
  /** Whether the database session is currently active */
  isSessionActive: boolean;
  /** Completion items for SQL code completion that can be determined initially (inputs, keywords, functions) */
  completionItems: CompletionItems;
};

export const getDBInitialData = (): DBInitialData =>
  getInitialData() as DBInitialData;
