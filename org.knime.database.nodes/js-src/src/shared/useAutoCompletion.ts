import { onMounted, onUnmounted } from "vue";
import * as monaco from "monaco-editor";

import {
  getScriptingService,
  useStaticCompletionProvider,
} from "@knime/scripting-editor";

import { getDBInitialData } from "./db-initial-data";

const LANGUAGE = "sql";

const getWordRange = (
  model: monaco.editor.ITextModel,
  position: monaco.Position,
) => {
  const word = model.getWordUntilPosition(position);
  return {
    startLineNumber: position.lineNumber,
    startColumn: word.startColumn,
    endLineNumber: position.lineNumber,
    endColumn: word.endColumn,
  };
};

// =========================== KEYWORDS AND FUNCTIONS ===========================

const registerKeywordAndFunctionsCompletions = (
  keywords: string[],
  functions: string[],
) => {
  // Prepare the keyword suggestions (just missing the range)
  const keywordSuggestions = keywords.map((keyword) => ({
    label: keyword,
    kind: monaco.languages.CompletionItemKind.Keyword,
    insertText: keyword,
  }));

  // Prepare the function suggestions (just missing the range)
  const functionSuggestions = functions.map((func) => ({
    label: func,
    kind: monaco.languages.CompletionItemKind.Function,
    insertText: `${func}(\${0})`,
    insertTextRules:
      monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
  }));

  return monaco.languages.registerCompletionItemProvider(LANGUAGE, {
    provideCompletionItems: (model, position) => {
      const range = getWordRange(model, position);
      return {
        suggestions: [
          ...keywordSuggestions.map((keyword) => ({
            ...keyword,
            range,
          })),
          ...functionSuggestions.map((func) => ({
            ...func,
            range,
          })),
        ],
      };
    },
  });
};

// =========================== METADATA ITEMS ===========================

type DBObjectType = "CATALOG" | "SCHEMA" | "TABLE" | "VIEW" | "COLUMN";
export type DBMetadataSuggestion = {
  label: string;
  objectType: DBObjectType;
  insertText: string;
  fullyQualifiedName: string;
  sqlType: string | null;
};

const KIND_FOR_TYPE: Record<DBObjectType, monaco.languages.CompletionItemKind> =
  {
    CATALOG: monaco.languages.CompletionItemKind.Module,
    SCHEMA: monaco.languages.CompletionItemKind.Module,
    TABLE: monaco.languages.CompletionItemKind.Class,
    VIEW: monaco.languages.CompletionItemKind.Interface,
    COLUMN: monaco.languages.CompletionItemKind.Field,
  };

const SORT_ORDER: Record<DBObjectType, string> = {
  CATALOG: "1",
  SCHEMA: "2",
  TABLE: "3",
  VIEW: "4",
  COLUMN: "5",
};

const getMetadataSuggestionFromBackend = (): Promise<DBMetadataSuggestion[]> =>
  getScriptingService().sendToService("getAutoCompletionSuggestions");

const registerMetadataCompletions = () =>
  monaco.languages.registerCompletionItemProvider(LANGUAGE, {
    provideCompletionItems: async (model, position) => {
      const dbMetadataSuggestions = await getMetadataSuggestionFromBackend();
      const range = getWordRange(model, position);

      const toSuggestionItem = (
        s: DBMetadataSuggestion,
      ): monaco.languages.CompletionItem => ({
        range,
        label: {
          label: s.label,
          detail: s.sqlType ? `: ${s.sqlType}` : undefined, // shown right next to the label
          description: s.fullyQualifiedName, // shown on the right side of the list
        },
        kind: KIND_FOR_TYPE[s.objectType],
        insertText: s.insertText,
        documentation: {
          // shown in the documentation pane with marked formatting
          value: `${s.objectType}${s.sqlType ? ` of type \`${s.sqlType}\`` : ""} at \`${s.fullyQualifiedName}\``,
        },
        sortText: SORT_ORDER[s.objectType] + s.label.toLocaleLowerCase(),
      });

      return { suggestions: dbMetadataSuggestions.map(toSuggestionItem) };
    },
  });

// =========================== COMPOSABLE TO SETUP THE AUTOCOMPLETION ===========================

/**
 * Composable to setup the autocompletion for the SQL editor, including:
 * - Input completions of flow variables and columns
 * - Static completions for keywords and functions (fetched from the initial data)
 * - Dynamic completions for database metadata (fetched from backend on each invocation)
 */
export const useAutoCompletion = () => {
  const { inputs, keywords, functions } = getDBInitialData().completionItems;

  // Forward the static input completions to shared utility
  useStaticCompletionProvider(LANGUAGE, inputs);

  let disposeKeywordAndFunctionProvider: monaco.IDisposable;
  let disposeMetadataProvider: monaco.IDisposable;
  onMounted(() => {
    disposeKeywordAndFunctionProvider = registerKeywordAndFunctionsCompletions(
      keywords,
      functions,
    );
    disposeMetadataProvider = registerMetadataCompletions();
  });

  onUnmounted(() => {
    disposeKeywordAndFunctionProvider?.dispose();
    disposeMetadataProvider?.dispose();
  });
};
