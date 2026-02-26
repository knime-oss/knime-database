import type { DBMetadataSuggestion } from "@/shared/useAutoCompletion";

const SUGGESTIONS: DBMetadataSuggestion[] = [
  // catalogs
  {
    label: "DEV_DB",
    objectType: "CATALOG",
    insertText: "DEV_DB",
    fullyQualifiedName: "DEV_DB",
    sqlType: null,
  },
  {
    label: "PROD_DB",
    objectType: "CATALOG",
    insertText: "PROD_DB",
    fullyQualifiedName: "PROD_DB",
    sqlType: null,
  },
  // schemas
  {
    label: "PUBLIC",
    objectType: "SCHEMA",
    insertText: "PUBLIC",
    fullyQualifiedName: "DEV_DB.PUBLIC",
    sqlType: null,
  },
  {
    label: "SALES",
    objectType: "SCHEMA",
    insertText: "SALES",
    fullyQualifiedName: "DEV_DB.SALES",
    sqlType: null,
  },
  // tables
  {
    label: "employees",
    objectType: "TABLE",
    insertText: '"DEV_DB"."PUBLIC"."EMPLOYEES"',
    fullyQualifiedName: "DEV_DB.PUBLIC.employees",
    sqlType: null,
  },
  {
    label: "orders",
    objectType: "TABLE",
    insertText: '"DEV_DB"."SALES"."ORDERS"',
    fullyQualifiedName: "DEV_DB.SALES.orders",
    sqlType: null,
  },
  // views
  {
    label: "employees_view",
    objectType: "VIEW",
    insertText: '"DEV_DB"."PUBLIC"."employees_view"',
    fullyQualifiedName: "DEV_DB.PUBLIC.employees_view",
    sqlType: null,
  },
  // columns
  {
    label: "id",
    objectType: "COLUMN",
    insertText: '"id"',
    fullyQualifiedName: "DEV_DB.PUBLIC.EMPLOYEES.id",
    sqlType: "INTEGER",
  },
  {
    label: "amount",
    objectType: "COLUMN",
    insertText: '"amount"',
    fullyQualifiedName: "DEV_DB.SALES.ORDERS.amount",
    sqlType: "INTEGER",
  },
  {
    label: "name",
    objectType: "COLUMN",
    insertText: '"name"',
    fullyQualifiedName: "DEV_DB.PUBLIC.employees_view.name",
    sqlType: "VARCHAR",
  },
];

export default SUGGESTIONS;
