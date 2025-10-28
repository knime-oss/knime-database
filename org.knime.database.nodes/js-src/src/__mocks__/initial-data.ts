import type { InputOutputModel } from "@knime/scripting-editor";
import { DEFAULT_PORT_INFORMATION } from "@knime/scripting-editor/initial-data-service-browser-mock";

import type { DBInitialData } from "@/shared/db-initial-data";

const INPUT_OBJECTS = [
  {
    name: "DB Input",
    portType: "table",
    subItemCodeAliasTemplate: "{{~{subItems.[0].name}~}}",
    multiSelection: false,
    subItems: [
      {
        name: "column1",
        type: {
          id: "org.knime.core.data.StringValue",
          title: "String",
          displayName: "String",
        },
        supported: true,
      },
      {
        name: "column 2",
        type: {
          id: "org.knime.core.data.IntValue",
          title: "Number (Integer)",
          displayName: "Number (Integer)",
        },
        supported: true,
      },
      {
        name: "column <foo>",
        type: {
          id: "org.knime.core.data.DoubleValue",
          title: "Number (Float)",
          displayName: "Number (Float)",
        },
        supported: true,
      },
      {
        name: "column hello",
        type: {
          id: "org.knime.core.data.time.localdate.LocalDateValue",
          title: "Date",
          displayName: "Date",
        },
        supported: true,
      },
    ],
  },
] satisfies InputOutputModel[];

const FLOW_VARIABLE_INPUTS = {
  name: "Flow variables",
  portType: "flowVariable",
  multiSelection: false,
  subItemCodeAliasTemplate: `{{#when subItems.[0].type.id 'eq' 'INTEGER'~}}
  $\${I {{~{ subItems.[0].name }~}} }$$
{{~/when~}}
{{~#when subItems.[0].type.id 'eq' 'DOUBLE'~}}
  $\${D {{~{subItems.[0].name}~}} }$$
{{~/when~}}
{{~#when subItems.[0].type.id 'eq' 'STRING'~}}
  $\${S {{~{subItems.[0].name}~}} }$$
{{~/when}}`,
  subItems: [
    {
      name: "variable_1",
      type: { id: "STRING", title: "StringType", displayName: "STRING" },
      supported: true,
    },
    {
      name: "with space",
      type: { id: "INTEGER", title: "IntType", displayName: "INTEGER" },
      supported: true,
    },
    {
      name: "with $",
      type: { id: "DOUBLE", title: "DoubleType", displayName: "DOUBLE" },
      supported: true,
    },
    {
      name: "closing}$$",
      type: { id: "STRING", title: "StringType", displayName: "STRING" },
      supported: true,
    },
  ],
} satisfies InputOutputModel;

export const INITIAL_DATA = {
  nodeId: "db-query",

  inputPortConfigs: { inputPorts: [] },
  inputObjects: INPUT_OBJECTS,
  outputObjects: [],
  flowVariables: FLOW_VARIABLE_INPUTS,
  kAiConfig: {
    hubId: "My Mocked KNIME Hub",
    isKaiEnabled: true,
  },
  inputConnectionInfo: DEFAULT_PORT_INFORMATION,
  // Toggle this value to mock session active/inactive states
  isSessionActive: true,
} satisfies DBInitialData;
