/* eslint-disable max-lines */
/* eslint-disable camelcase */

import type { SettingsInitialData } from "@knime/scripting-editor";

import type { NodeId } from "@/nodes-config";

/**
 * Dictionary of initial settings for each DB scripting node for mocking purposes.
 * These are generated based on the NodeParameters defined in the Java nodes.
 * Extracted by logging the settingsInitialData when opening the node dialog in KNIME AP.
 */
export const INITIAL_SETTINGS: Record<NodeId, SettingsInitialData> = {
  /* ======================================== DB Query ============================== */
  "db-query": {
    data: {
      model: {
        sql_statement: "SELECT * FROM #table#",
      },
    },
    schema: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            sql_statement: {
              type: "string",
              default: "this could be a SQL script",
            },
          },
        },
      },
    },
    ui_schema: {
      elements: [],
    },
    flowVariableSettings: {},
    persist: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            sql_statement: {},
          },
        },
      },
    },
  },

  /* ======================================== DB SQL Executor ============================== */
  "db-sql-executor": {
    data: {
      model: {
        statement: 'SELECT * from "PUBLIC"."foo"',
        allowMultipleStatements: false,
        statementSeparator: "|",
      },
    },
    schema: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            allowMultipleStatements: {
              type: "boolean",
              title: "Support multiple SQL statements",
              description:
                "Enable this option if the node should support multiple statements.",
              default: false,
            },
            statement: {
              type: "string",
              default: "this could be a SQL script",
            },
            statementSeparator: {
              type: "string",
              title: "SQL Statement separator",
              description:
                "This is the separator that separates statements if the support multiple SQL statements\noption is enabled. The delimiter itself is removed from the statement.\n",
              default: ";",
            },
          },
        },
      },
    },
    ui_schema: {
      elements: [
        {
          type: "Control",
          scope: "#/properties/model/properties/allowMultipleStatements",
          options: {
            format: "checkbox",
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/statementSeparator",
          rule: {
            effect: "SHOW",
            condition: {
              scope: "#/properties/model/properties/allowMultipleStatements",
              schema: {
                const: true,
              },
            },
          },
        },
      ],
    },
    flowVariableSettings: {},
    persist: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            statement: {},
            allowMultipleStatements: {
              configKey: "multipleStatement",
            },
            statementSeparator: {
              configKey: "statementSeparator",
            },
          },
        },
      },
    },
  },

  /* ======================================== DB Query Reader ============================== */
  "db-query-reader": {
    data: {
      model: {
        sql_statement: 'SELECT "sepal_length" from "foo"',
      },
    },
    schema: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            sql_statement: {
              type: "string",
              default: "this could be a SQL script",
            },
          },
        },
      },
    },
    ui_schema: {
      elements: [],
    },
    flowVariableSettings: {},
    persist: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            sql_statement: {},
          },
        },
      },
    },
  },

  /* ======================================== DB Looper ============================== */
  "db-looper": {
    data: {
      model: {
        sql_statement: 'SELECT * FROM #table# AS "table"',
        noValuesPerQuery: 1,
        readAll: true,
        aggregateByRow: false,
        appendInputColumns: true,
        includeEmptyResults: false,
        retainAllColumns: false,
        failIfException: true,
      },
    },
    schema: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            aggregateByRow: {
              type: "boolean",
              title: "Aggregate by row",
              description:
                "If checked, then the final output table will only contain one row per query.\nIf the query returns multiple results each column values are aggregated into a collection.\n",
              default: false,
            },
            appendInputColumns: {
              type: "boolean",
              title: "Append input columns",
              description:
                "If checked, then the columns from the input table will be appended to the\noutput table. Only columns that are used in the looping SQL statement will be appended.\n",
              default: true,
            },
            failIfException: {
              type: "boolean",
              title: "Fail on error",
              description:
                "If checked, then the node will fail if there is any error. Otherwise, the\nnode will continue executing and all errors will be collected in the second output table.\n",
              default: true,
            },
            includeEmptyResults: {
              type: "boolean",
              title: "Include empty results",
              description:
                "If checked, then all empty results will be appended to the output table and represented as Missing Cell.\nAll input rows will be retained.\n",
              default: false,
            },
            noValuesPerQuery: {
              type: "integer",
              format: "int32",
              title: "No of values per query",
              description:
                "Specifies the number of values send with each SQL query e.g. 3 will result in using the values of 3 rows\nfrom the input KNIME data table within each query send to the database for execution.\nThe last query will us <i>NULL</i> for any missing values in the last query e.g. the last query for a\ntable with 5 rows and 2 values per query will have the last value from the table and one <i>NULL</i> in\nthe last query send to the database.\n",
              default: 1,
            },
            readAll: {
              type: "boolean",
              title: "Read all",
              description:
                "Execute a single query with all values of the selected columns from the input table.\n",
              default: true,
            },
            retainAllColumns: {
              type: "boolean",
              title: "Retain all columns",
              description:
                "If checked, then all columns including columns that are not used in the looping SQL statement\nwill be appended to the output table.\n",
              default: false,
            },
            sql_statement: {
              type: "string",
              default: "SELECT * FROM #table#",
            },
          },
        },
      },
    },
    ui_schema: {
      elements: [
        {
          type: "Control",
          scope: "#/properties/model/properties/noValuesPerQuery",
          options: {
            validation: {
              max: {
                errorMessage: "The value must not exceed 2147483647.",
                parameters: {
                  isExclusive: false,
                  max: 2147483647,
                },
              },
              min: {
                errorMessage: "The value must be at least 0.",
                parameters: {
                  isExclusive: false,
                  min: 0,
                },
              },
            },
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/readAll",
          options: {
            format: "checkbox",
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/aggregateByRow",
          options: {
            format: "checkbox",
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/appendInputColumns",
          options: {
            format: "checkbox",
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/includeEmptyResults",
          options: {
            format: "checkbox",
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/retainAllColumns",
          options: {
            format: "checkbox",
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/failIfException",
          options: {
            format: "checkbox",
          },
        },
      ],
    },
    flowVariableSettings: {},
    persist: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            sql_statement: {},
            noValuesPerQuery: {
              configKey: "values_per_query",
            },
            readAll: {
              configKey: "read_all",
            },
            aggregateByRow: {
              configKey: "aggregate_by_row",
            },
            appendInputColumns: {
              configKey: "append_input_columns",
            },
            includeEmptyResults: {
              configKey: "include_empty_results",
            },
            retainAllColumns: {
              configKey: "retain_all_columns",
            },
            failIfException: {
              configKey: "fail_if_exception",
            },
          },
        },
      },
    },
  },

  /* ======================================== DB Row Manipulator ============================== */
  "db-row-manipulator": {
    data: {
      model: {
        sqlStatemt: "INSERT INTO TABLE",
        batchSize: 1000,
        failOnError: true,
        showStatus: true,
      },
    },
    schema: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            batchSize: {
              type: "integer",
              format: "int32",
              title: "Batch size",
              description:
                "Enter a number greater than 0 for the number of rows used in one batch job.\nEntering 1 disables batch processing. This way only one row is processed at a time.\n",
              default: 1000,
            },
            failOnError: {
              type: "boolean",
              title: "Fail on error",
              description:
                "Disable this if you want to continue after a database error.",
              default: true,
            },
            showStatus: {
              type: "boolean",
              title: "Append manipulation status columns",
              description:
                "Enable this to append two additional (status and error) columns to the output table (see description).\n",
              default: true,
            },
            sqlStatemt: {
              type: "string",
              default: "this could be a SQL script",
            },
          },
        },
      },
    },
    ui_schema: {
      elements: [
        {
          type: "Control",
          scope: "#/properties/model/properties/batchSize",
          options: {
            validation: {
              max: {
                errorMessage: "The value must not exceed 2147483647.",
                parameters: {
                  isExclusive: false,
                  max: 2147483647,
                },
              },
              min: {
                errorMessage: "The value must be at least 1.",
                parameters: {
                  isExclusive: false,
                  min: 1,
                },
              },
            },
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/failOnError",
          options: {
            format: "checkbox",
          },
        },
        {
          type: "Control",
          scope: "#/properties/model/properties/showStatus",
          options: {
            format: "checkbox",
          },
        },
      ],
    },
    flowVariableSettings: {},
    persist: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            sqlStatemt: {},
            batchSize: {
              configKey: "batchSize",
            },
            failOnError: {
              configKey: "failOnError",
            },
            showStatus: {
              configKey: "showStatus",
            },
          },
        },
      },
    },
  },

  /* ======================================== DB Parameterized Query Reader ============================== */
  "db-parameterized-query-reader": {
    data: {
      model: {
        sql_statement: 'SELECT * FROM #table# AS "table"',
        appendInputColumns: true,
        includeEmptyResults: false,
        retainAllColumns: false,
        failIfException: true,
      },
    },
    schema: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            appendInputColumns: {
              type: "boolean",
              title: "Append input columns",
              description:
                "If selected, the columns from the input table will be appended to the output table.\nOnly columns that are used in the looping SQL statement will be appended.\n",
              default: true,
            },
            failIfException: {
              type: "boolean",
              title: "Fail on error",
              description:
                "If selected, the node will fail if there is any error. Otherwise, the node will continue\nexecuting and all errors will be collected in the second output table.\n",
              default: true,
            },
            includeEmptyResults: {
              type: "boolean",
              title: "Include empty results",
              description:
                "If selected, all empty results will be appended to the output table and represented as\nmissing cells. All input rows will be retained.\n",
              default: false,
            },
            retainAllColumns: {
              type: "boolean",
              title: "Retain all columns",
              description:
                "If selected, all columns including columns that are not used in the looping SQL statement\nwill be appended to the output table.\n",
              default: false,
            },
            sql_statement: {
              type: "string",
              default: "",
            },
          },
        },
      },
    },
    ui_schema: {
      elements: [
        {
          label: "Output Options",
          type: "Section",
          elements: [
            {
              type: "Control",
              scope: "#/properties/model/properties/appendInputColumns",
              options: {
                format: "checkbox",
              },
            },
            {
              type: "Control",
              scope: "#/properties/model/properties/includeEmptyResults",
              options: {
                format: "checkbox",
              },
            },
            {
              type: "Control",
              scope: "#/properties/model/properties/retainAllColumns",
              options: {
                format: "checkbox",
              },
            },
            {
              type: "Control",
              scope: "#/properties/model/properties/failIfException",
              options: {
                format: "checkbox",
              },
            },
          ],
        },
      ],
    },
    flowVariableSettings: {},
    persist: {
      type: "object",
      properties: {
        model: {
          type: "object",
          properties: {
            sql_statement: {},
            appendInputColumns: {
              configKey: "append_input_columns",
            },
            includeEmptyResults: {
              configKey: "include_empty_results",
            },
            retainAllColumns: {
              configKey: "retain_all_columns",
            },
            failIfException: {
              configKey: "fail_if_exception",
            },
          },
        },
      },
    },
  },
};
