import { beforeEach, describe, expect, it, vi } from "vitest";
import { defineComponent } from "vue";
import { mount } from "@vue/test-utils";
import * as monaco from "monaco-editor";

import { getScriptingService } from "@knime/scripting-editor";

import {
  type DBMetadataSuggestion,
  useAutoCompletion,
} from "../useAutoCompletion";

const registerCompletionItemProvider = vi.mocked(
  monaco.languages.registerCompletionItemProvider,
);

const WrapperComponent = defineComponent({
  setup() {
    useAutoCompletion();
    return () => null;
  },
});

const mockModel = {
  getWordUntilPosition: vi.fn(() => ({ startColumn: 1, endColumn: 4 })),
} as any;

const mockPosition = { lineNumber: 1 } as monaco.Position;

const expectedRange = {
  startLineNumber: 1,
  startColumn: 1,
  endLineNumber: 1,
  endColumn: 4,
};

// Build snippet strings like "COUNT(${0})"
/* eslint-disable prefer-template, no-template-curly-in-string */
const snippet = (name: string) => name + "(${0})";
/* eslint-enable prefer-template, no-template-curly-in-string */

describe("useAutoCompletion", () => {
  let disposeMocks: { dispose: ReturnType<typeof vi.fn> }[];

  beforeEach(() => {
    vi.clearAllMocks();

    // useStaticCompletionProvider registers the 1st provider (index 0),
    // our code registers at index 1 (keywords/functions) and 2 (metadata)
    disposeMocks = Array.from({ length: 3 }, () => ({ dispose: vi.fn() }));
    for (const mock of disposeMocks) {
      registerCompletionItemProvider.mockReturnValueOnce(mock as any);
    }
  });

  const mountComposable = () => mount(WrapperComponent);

  describe("keyword and function completion provider", () => {
    let provider: monaco.languages.CompletionItemProvider;

    beforeEach(() => {
      mountComposable();
      // Index 1: keyword/function provider (index 0 is useStaticCompletionProvider)
      provider = registerCompletionItemProvider.mock.calls[1][1];
    });

    it("returns keyword suggestions with correct kind and insertText", () => {
      const result = provider.provideCompletionItems(
        mockModel,
        mockPosition,
        {} as any,
        {} as any,
      );

      const suggestions = (result as monaco.languages.CompletionList)
        .suggestions;
      const keywordSuggestions = suggestions.filter(
        (s) => s.kind === monaco.languages.CompletionItemKind.Keyword,
      );

      expect(keywordSuggestions).toHaveLength(3);
      expect(keywordSuggestions).toEqual(
        expect.arrayContaining([
          expect.objectContaining({
            label: "SELECT",
            kind: monaco.languages.CompletionItemKind.Keyword,
            insertText: "SELECT",
            range: expectedRange,
          }),
          expect.objectContaining({
            label: "FROM",
            insertText: "FROM",
            range: expectedRange,
          }),
          expect.objectContaining({
            label: "WHERE",
            insertText: "WHERE",
            range: expectedRange,
          }),
        ]),
      );
    });

    it("returns function suggestions with snippet insertText", () => {
      const result = provider.provideCompletionItems(
        mockModel,
        mockPosition,
        {} as any,
        {} as any,
      );

      const suggestions = (result as monaco.languages.CompletionList)
        .suggestions;
      const functionSuggestions = suggestions.filter(
        (s) => s.kind === monaco.languages.CompletionItemKind.Function,
      );

      expect(functionSuggestions).toHaveLength(3);
      expect(functionSuggestions).toEqual(
        expect.arrayContaining([
          expect.objectContaining({
            label: "COUNT",
            kind: monaco.languages.CompletionItemKind.Function,
            insertText: snippet("COUNT"),
            insertTextRules:
              monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
            range: expectedRange,
          }),
          expect.objectContaining({
            label: "SUM",
            insertText: snippet("SUM"),
            range: expectedRange,
          }),
          expect.objectContaining({
            label: "AVG",
            insertText: snippet("AVG"),
            range: expectedRange,
          }),
        ]),
      );
    });

    it("computes range from model.getWordUntilPosition", () => {
      mockModel.getWordUntilPosition.mockReturnValueOnce({
        startColumn: 5,
        endColumn: 10,
      });
      const customPosition = { lineNumber: 3 } as monaco.Position;

      const result = provider.provideCompletionItems(
        mockModel,
        customPosition,
        {} as any,
        {} as any,
      );

      const suggestions = (result as monaco.languages.CompletionList)
        .suggestions;
      expect(suggestions[0].range).toEqual({
        startLineNumber: 3,
        startColumn: 5,
        endLineNumber: 3,
        endColumn: 10,
      });
    });
  });

  describe("metadata completion provider", () => {
    let provider: monaco.languages.CompletionItemProvider;

    const mockMetadataSuggestions: DBMetadataSuggestion[] = [
      {
        label: "my_table",
        objectType: "TABLE",
        insertText: '"my_table"',
        fullyQualifiedName: "catalog.schema.my_table",
        sqlType: null,
      },
      {
        label: "id",
        objectType: "COLUMN",
        insertText: '"id"',
        fullyQualifiedName: "catalog.schema.my_table.id",
        sqlType: "VARCHAR",
      },
    ];

    beforeEach(() => {
      vi.mocked(getScriptingService().sendToService).mockResolvedValue(
        mockMetadataSuggestions,
      );
      mountComposable();
      // Index 2: metadata provider
      provider = registerCompletionItemProvider.mock.calls[2][1];
    });

    it("fetches suggestions via sendToService", async () => {
      await provider.provideCompletionItems(
        mockModel,
        mockPosition,
        {} as any,
        {} as any,
      );

      expect(getScriptingService().sendToService).toHaveBeenCalledWith(
        "getAutoCompletionSuggestions",
      );
    });

    it("maps suggestion without sqlType correctly", async () => {
      const result = await provider.provideCompletionItems(
        mockModel,
        mockPosition,
        {} as any,
        {} as any,
      );

      const suggestions = (result as monaco.languages.CompletionList)
        .suggestions;
      const tableSuggestion = suggestions[0];

      expect(tableSuggestion).toEqual(
        expect.objectContaining({
          kind: monaco.languages.CompletionItemKind.Class,
          insertText: '"my_table"',
          range: expectedRange,
          sortText: "3my_table",
        }),
      );
      expect(tableSuggestion.label).toEqual({
        label: "my_table",
        detail: undefined,
        description: "catalog.schema.my_table",
      });
      expect((tableSuggestion.documentation as { value: string }).value).toBe(
        "TABLE at `catalog.schema.my_table`",
      );
    });

    it("maps suggestion with sqlType correctly", async () => {
      const result = await provider.provideCompletionItems(
        mockModel,
        mockPosition,
        {} as any,
        {} as any,
      );

      const suggestions = (result as monaco.languages.CompletionList)
        .suggestions;
      const columnSuggestion = suggestions[1];

      expect(columnSuggestion).toEqual(
        expect.objectContaining({
          kind: monaco.languages.CompletionItemKind.Field,
          insertText: '"id"',
          range: expectedRange,
          sortText: "5id",
        }),
      );
      expect(columnSuggestion.label).toEqual({
        label: "id",
        detail: ": VARCHAR",
        description: "catalog.schema.my_table.id",
      });
      expect((columnSuggestion.documentation as { value: string }).value).toBe(
        "COLUMN of type `VARCHAR` at `catalog.schema.my_table.id`",
      );
    });
  });

  describe("lifecycle cleanup", () => {
    it("disposes keyword/function and metadata providers on unmount", () => {
      const wrapper = mountComposable();

      expect(disposeMocks[1].dispose).not.toHaveBeenCalled();
      expect(disposeMocks[2].dispose).not.toHaveBeenCalled();

      wrapper.unmount();

      expect(disposeMocks[1].dispose).toHaveBeenCalledOnce();
      expect(disposeMocks[2].dispose).toHaveBeenCalledOnce();
    });
  });
});
