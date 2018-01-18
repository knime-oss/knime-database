/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 *
 * History
 *   Jan 15, 2018 (Noemi_Balassa): created
 */
package org.knime.database.dialect.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.util.Pair;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBDataDefinitionLanguage;
import org.knime.database.dialect.DBDataManipulationLanguage;
import org.knime.database.dialect.DBDialect;
import org.knime.database.dialect.DBDialectParameters;
import org.knime.database.dialect.DBKey;
import org.knime.database.dialect.groupby.GroupByParameters;
import org.knime.database.dialect.impl.pivot.PivotColumnData;
import org.knime.database.dialect.pivot.PivotColumnNameGenerator;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.model.DBSchemaObject;

/**
 * Implementation of the SQL-92 database dialect.
 *
 * @author Noemi Balassa
 */
public class SQL92DBDialect implements DBDataDefinitionLanguage, DBDataManipulationLanguage, DBDialect {

    private final DBDialectParameters m_parameters;

    /**
     * Constructs a {@link SQL92DBDialect} object.
     *
     * @param parameters
     */
    public SQL92DBDialect(final DBDialectParameters parameters) {
        m_parameters = Objects.requireNonNull(parameters, "parameters");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createFullName(final DBSchemaObject schemaObject) {
        return createFullName(Objects.requireNonNull(schemaObject, "table").getSchemaName(), schemaObject.getName());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createFullName(final String schema, final String name) {
        if (StringUtils.isBlank(Objects.requireNonNull(name, "name"))) {
            throw new IllegalArgumentException("name must not be " + (name.isEmpty() ? "empty." : "whitespace only."));
        }
        final String delimitedTableName = delimitIdentifier(name);
        return StringUtils.isBlank(schema) ? delimitedTableName : delimitIdentifier(schema) + '.' + delimitedTableName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDataDefinitionLanguage dataDefinition() {
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDataManipulationLanguage dataManipulation() {
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return "SQL-92";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "sql92";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supports(final DBType dataBaseType) {
        return true;
    }

    // Utility

    /**
     * {@inheritDoc}
     */
    @Override
    public String delimitIdentifier(final String identifier) {
        Objects.requireNonNull(identifier, "identifier");
        final String result;
        if (m_parameters.isIdentifierDelimitingEnabled()) {
            final String delimiter = m_parameters.getDelimiter();
            result = delimiter + identifier + delimiter;
        } else {
            result = identifier;
        }
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String enrichTempTableName(final String tempTable) {
        return tempTable;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getTempTableName() {
        return "tempTable_" + Math.abs(m_parameters.getRandom().nextLong());
    }

    /**
     * {@inheritDoc}
     */
    @SuppressWarnings("deprecation")
    @Override
    public String ifNotExists() {
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @SuppressWarnings("deprecation")
    @Override
    public boolean supportsIfNotExists() {
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String temporary() {
        // TODO: Return non-null ({ GLOBAL | LOCAL } TEMPORARY) only if full support to SQL-92 is indicated.
        return null;
    }

    // DDL

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getCreateTableStatment(final CreateTableParameters parameters) {
        final StringBuilder builder = new StringBuilder();
        builder
            .append(
                getCreateTableFragment(parameters.getTableName(), parameters.isTemporary(), parameters.isIfNotExists()))
            .append(" (").append(getColumnDefinitionFragment(parameters.getColumns()));
        if (parameters.getKeys().length == 0) {
            builder.append(")");
        } else {
            builder.append(", ").append(getTableConstraintsFragment(parameters.getKeys())).append(")");
        }
        if (!StringUtils.isBlank(parameters.getAdditionalSQLStatement())) {
            builder.append(" ").append(parameters.getAdditionalSQLStatement());
        }
        return new SQLQuery(builder.toString());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql) {
        // Not part of the standard.
        throw new UnsupportedOperationException("CREATE TABLE AS SELECT is not part of the SQL-92 syntax.");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade) {
        // TODO: Not supported at entry level.
        final StringBuilder query = new StringBuilder("DROP TABLE ");
        query.append(createFullName(schemaObject));
        if (cascade) {
            query.append(" CASCADE");
        }
        return new SQLQuery(query.toString());
    }

    /**
     * @param schemaObject contains the schema and the name of the table.
     * @param temporary <code>true</code> if the table is temporary table, otherwise <code>false</code>
     * @param ifNotExists <code>true</code> if the "ifNotExists" flag should be used, otherwise <code>false</code>
     * @return create table fragment
     */
    protected String getCreateTableFragment(final DBSchemaObject schemaObject, final boolean temporary,
        final boolean ifNotExists) {
        // TODO: Temporary table not supported below full level.
        final String tableName = temporary ? enrichTempTableName(schemaObject.getName()) : schemaObject.getName();
        final String fullTableName = createFullName(schemaObject.getSchemaName(), tableName);
        final String temporaryFragment = temporary ? temporary() : "";
        final String ifNotExistsFragment = ifNotExists ? ifNotExists() : "";
        return String.format("CREATE %s TABLE %s %s", temporaryFragment, ifNotExistsFragment, fullTableName);
    }

    /**
     * Creates column definitions statement to create a table in database
     *
     * @param columns columns of the table
     * @return column definitions statement
     */
    protected String getColumnDefinitionFragment(final DBColumn[] columns) {
        final StringBuilder builder = new StringBuilder();
        for (DBColumn column : columns) {
            final String notNullFragment = column.isNotNull() ? "NOT NULL" : "";
            builder.append(
                String.format("%s %s %s, ", delimitIdentifier(column.getName()), column.getType(), notNullFragment));
        }

        // removes the tailing ", "
        return builder.substring(0, builder.lastIndexOf(","));
    }

    /**
     * Creates key constraints statement to create a table in database
     *
     * @param keys keys of the table
     * @return table constraints fragment
     */
    protected String getTableConstraintsFragment(final DBKey[] keys) {
        final StringBuilder builder = new StringBuilder();
        for (DBKey key : keys) {
            final String keyName = delimitIdentifier(key.getName());
            final String keyConstraint = key.isPrimaryKey() ? "PRIMARY KEY" : "UNIQUE";
            builder.append(String.format("CONSTRAINT %s %s (", keyName, keyConstraint));

            for (final DBColumn col : key.getColumns()) {
                final String columnName = delimitIdentifier(col.getName());
                builder.append(String.format("%s, ", columnName));
            }

            // replace last "," character with ")"
            builder.replace(builder.lastIndexOf(","), builder.length(), ")").append(", ");
        }

        // removes the tailing ", "
        return builder.substring(0, builder.lastIndexOf(","));
    }

    // DML

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992) 13.7 &lt;delete statement: searched&gt;
     * </p>
     */
    @Override
    public SQLQuery createDeleteStatement(final DBSchemaObject schemaObject, final String[] whereColumns) {
        Objects.requireNonNull(schemaObject, "schemaObject");
        Objects.requireNonNull(whereColumns, "whereColumns");
        // Intermediate (and entry) level SQL says the table in the from clause must not
        // be a table that is identified in a from clause of any search condition subquery.
        // No such constructs are used, so this method applies to all levels.
        final StringBuilder query =
            new StringBuilder("DELETE FROM ").append(createFullName(schemaObject)).append(" WHERE");
        final String whereColumnString = Arrays.stream(whereColumns)
            .map(columnName -> delimitIdentifier(columnName).concat(" = ?")).collect(Collectors.joining(" AND "));
        query.append(whereColumnString);
        return new SQLQuery(query.toString());
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992) 6.3 &lt;table reference&gt;
     * </p>
     */
    @Override
    public SQLQuery createDistinctSelectFromQuery(final SQLQuery query, final String... columns) {
        // Intermediate level limitations: A.1 6)
        // Entry level limitations: A.2 7)
        // TODO: Intermediate (and entry) level SQL does not support derived tables as table references.
        Objects.requireNonNull(query, "query");
        final int columnCount = Objects.requireNonNull(columns, "columns").length;
        if (columnCount == 0) {
            throw new IllegalArgumentException("columns are required.");
        }
        for (int i = 0; i < columnCount; ++i) {
            final int index = i;
            if (StringUtils.isBlank(Objects.requireNonNull(columns[index], () -> "columns[" + index + ']'))) {
                throw new IllegalArgumentException("columns[" + index + "] must not be empty or whitespace only.");
            }
        }
        final String columnNames =
            Arrays.stream(columns).map(this::delimitIdentifier).collect(Collectors.joining(", "));
        return new SQLQuery("SELECT DISTINCT " + columnNames + " FROM (" + query.getQuery() + ") T");
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>7.7 &lt;group by clause&gt;</li>
     * <li>6.4 &lt;column reference&gt;</li>
     * <li>7.9 &lt;query specification&gt;</li>
     * <li>6.11 &lt;value expression&gt;
     * </ul>
     */
    @Override
    public SQLQuery createGroupByStatement(final GroupByParameters groupByParameters) {
        // TODO: Deferred until AP-8506 gets done.
        final String tableName = groupByParameters.getTableName().getName();
        final String query = groupByParameters.getQuery().getQuery();
        final List<String> groupByColumns = groupByParameters.getGroupByColumns();
        final List<Pair<String, DBAggregationFunction>> aggValues = groupByParameters.getAggregationValues();

        final String groupByColumnString =
            groupByColumns.stream().map(this::delimitIdentifier).collect(Collectors.joining(", "));

        String countStarColumnString = "";
        if (groupByParameters.isAddCountStar()) {
            countStarColumnString = "COUNT(*) AS " + delimitIdentifier(groupByParameters.getCountStarColumnName());
        }

        final String aggregationColumns =
            aggValues.stream().map(p -> createGroupByAggregationColumnName(tableName, p.getFirst(), p.getSecond()))
                .collect(Collectors.joining(", "));

        StringBuilder columnBuilder = new StringBuilder(groupByColumnString);

        if (!countStarColumnString.isEmpty()) {
            columnBuilder.append(", ").append(countStarColumnString);
        }

        if (!aggregationColumns.isEmpty()) {
            columnBuilder.append(", ").append(aggregationColumns);
        }

        StringBuilder builder = new StringBuilder("SELECT " + columnBuilder.toString() + " FROM (" + query + ") ");

        //we add this hack since google big query requires the AS here but Oracle for example does not supports it
        //final boolean appendAs = connection.getDriver().toLowerCase().contains("googlebigquery");
        //TODO use DBCapability class here
        //(appendAs)
        //        if (true) {
        //            builder.append("AS ");
        //        }
        builder.append(delimitIdentifier(tableName));

        if (!groupByColumns.isEmpty()) {
            builder.append(" GROUP BY ");
            builder.append(groupByColumnString);
        }

        SQLQuery groupByQuery = new SQLQuery(builder.toString());
        return groupByQuery;
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>13.8 &lt;insert statement&gt;</li>
     * </ul>
     */
    @Override
    public SQLQuery createInsertStatement(final DBSchemaObject schemaObject, final String[] columnNames) {
        // Intermediate level limitations: A.1 55)
        // Entry level limitations: A.2 63)
        // If the data types match, then this implementation requires only entry level support.
        final String wildcards = Arrays.stream(columnNames).map(v -> "?").collect(Collectors.joining(",", "(", ")"));
        String columnNameString =
            Arrays.stream(columnNames).map(this::delimitIdentifier).collect(Collectors.joining(", "));
        return new SQLQuery(
            "INSERT INTO " + createFullName(schemaObject) + " (" + columnNameString + ") VALUES " + wildcards);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createPivotStatement(final PivotParameters pivotParameters) {
        final SQLQuery query = pivotParameters.getQuery();
        final String queryString = query.getQuery();
        final List<String> groupByColumns = pivotParameters.getGroupByColumns();
        final Map<DataColumnSpec, Set<Object>> pivotElements = pivotParameters.getPivotElements();
        final List<Pair<String, DBAggregationFunction>> aggValues = pivotParameters.getAggregationValues();
        final PivotColumnNameGenerator pivotColGenerator = pivotParameters.getPivotColName();

        final List<PivotColumnData> pivotColumnDatas = getPivotDataQueries(pivotElements);
        final boolean caseCaseBeUsed = false; // FIXME: This needs to be result of standard conformance evaluation.
        final String outerSelectStatement = caseCaseBeUsed
            ? createOuterSelectStatementForCasePivot(queryString, groupByColumns, pivotColumnDatas, aggValues,
                pivotColGenerator)
            : createOuterSelectStatement(queryString, groupByColumns, pivotColumnDatas, aggValues, pivotColGenerator);
        final StringBuilder innerStatement = caseCaseBeUsed
            ? createInnerStatementForCasePivot(queryString, groupByColumns, pivotColumnDatas, aggValues,
                pivotColGenerator)
            : createInnerStatement(queryString, groupByColumns, pivotColumnDatas, aggValues, pivotColGenerator);
        final String outerGroupByStatement = caseCaseBeUsed
            ? createOuterGroupByStatementForCasePivot(queryString, groupByColumns, pivotColumnDatas, aggValues,
                pivotColGenerator)
            : createOuterGroupByStatement(queryString, groupByColumns, pivotColumnDatas, aggValues, pivotColGenerator);
        return new SQLQuery(getResultStatement(outerSelectStatement, innerStatement, outerGroupByStatement).toString());
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>6.3 &lt;table reference&gt;</li>
     * <li>7.9 &lt;query specification&gt;</li>
     * </ul>
     */
    @Override
    public SQLQuery createSelectStatement(final String schema, final String name) {
        return new SQLQuery("SELECT * FROM " + createFullName(schema, name));
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>13.10 &lt;update statement: searched&gt;</li>
     * </ul>
     */
    @Override
    public SQLQuery createUpdateStatement(final DBSchemaObject schemaObject, final String[] setColumns,
        final String[] whereColumns) {
        // Intermediate level limitations: A.1 57)
        // Entry level limitations: A.2 65)
        // Because none of the values is a query from the updated table
        // then this implementation requires intermediate level support.
        // If the data types also match, then this implementation requires only entry level support.
        final StringBuilder query = new StringBuilder("UPDATE ").append(createFullName(schemaObject)).append(" SET ")
            .append(Arrays.stream(setColumns).map(columnName -> delimitIdentifier(columnName) + " = ?")
                .collect(Collectors.joining(",")))
            .append(" WHERE ").append(Arrays.stream(whereColumns)
                .map(columnName -> delimitIdentifier(columnName) + " = ?").collect(Collectors.joining(" AND ")));
        return new SQLQuery(query.toString());
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>6.3 &lt;table reference&gt;</li>
     * <li>7.6 &lt;where clause&gt;</li>
     * <li>8.1 &lt;predicate&gt;</li>
     * <li>8.2 &lt;comparison predicate&gt;</li>
     * <li>8.12 &lt;where clause&gt;</li>
     * </ul>
     */
    @Override
    public SQLQuery forMetadataOnly(final SQLQuery sql) {
        // Intermediate level limitations: A.1 6)
        // Entry level limitations: A.2 7) 20)
        // TODO: Intermediate (and entry) level SQL does not support derived tables as table references.
        return new SQLQuery("SELECT * FROM (" + sql.getQuery() + ") " + getTempTableName() + " WHERE 1 = 0");
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>6.11 &lt;value expression&gt;</li>
     * <li>7.9 &lt;query specification&gt;</li>
     * <li>8.1 &lt;predicate&gt;</li>
     * <li>8.2 &lt;comparison predicate&gt;</li>
     * <li>8.12 &lt;where clause&gt;</li>
     * </ul>
     */
    @Override
    public SQLQuery getTableExistsStatement(final DBSchemaObject schemaObject) {
        return new SQLQuery("SELECT 0 FROM " + createFullName(schemaObject) + " WHERE 1 = 0");
    }

    /**
     * @param query input query.
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Inner SQL statement
     */
    protected StringBuilder createInnerStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator) {

        final StringBuilder aggregationValueBuilder = new StringBuilder();
        int idx = 1;
        for (Pair<String, DBAggregationFunction> entry : aggValues) {
            final String columnName = entry.getFirst();
            // TODO: this needs to be passed in as first parameter for getSQLFragment.
            final String sqlFragment = entry.getSecond().getSQLFragment(null, "A", columnName);
            aggregationValueBuilder.append(sqlFragment + " c" + idx + ", ");
            idx++;
        }
        deleteTheLastCommaFromStringBuilder(aggregationValueBuilder);

        StringBuilder columnsGroupBy = new StringBuilder();
        StringBuilder columnsGroupByOperator = new StringBuilder();
        ArrayList<String> columnsGroupByOuterSelection = new ArrayList<>(groupByColumnsList.size());

        idx = 1;
        for (final String columnName : groupByColumnsList) {
            final String quotedColumnName = delimitIdentifier(columnName);
            columnsGroupBy.append(quotedColumnName + " g" + idx).append(", ");
            columnsGroupByOuterSelection.add("T." + quotedColumnName);
            columnsGroupByOperator.append(quotedColumnName).append(", ");
            idx++;
        }
        deleteTheLastCommaFromStringBuilder(columnsGroupByOperator);

        StringBuilder innerStatement = new StringBuilder();

        idx = 1;
        for (PivotColumnData pivotData : pivotColumnDatas) {
            innerStatement.append(" LEFT JOIN ");
            final String identifier = delimitIdentifier("P_" + idx);

            innerStatement.append("(SELECT ").append(columnsGroupBy).append(aggregationValueBuilder).append(" FROM (")
                .append(query).append(") A WHERE ").append(pivotData.getQuery());

            if (columnsGroupByOperator.length() > 0) {
                innerStatement.append(" GROUP BY ").append(columnsGroupByOperator);
            }

            innerStatement.append(") ").append(identifier);
            idx++;
            StringBuilder onStatement = new StringBuilder();
            for (int i = 1; i < columnsGroupByOuterSelection.size() + 1; i++) {
                if (i != 1) {
                    onStatement.append(" AND ");
                }
                onStatement.append("(").append(columnsGroupByOuterSelection.get(i - 1)).append("=").append(identifier)
                    .append(".g").append(i).append(")");
            }
            if (onStatement.length() > 0) {
                innerStatement.append(" ON ").append(onStatement);
            }
        }

        return innerStatement;
    }

    /**
     * @param query input query.
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Inner SQL statement
     */
    protected StringBuilder createInnerStatementForCasePivot(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator) {

        final StringBuilder innerStatementBuilder = new StringBuilder();
        for (final PivotColumnData pivotData : pivotColumnDatas) {
            final StringBuilder caseStatement = new StringBuilder();
            for (Pair<String, DBAggregationFunction> entry : aggValues) {
                String columnName = entry.getFirst();
                DBAggregationFunction aggMethod = entry.getSecond();
                caseStatement.append(", ");
                // FIXME: this should be passed in.
                caseStatement.append(aggMethod.getSQLFragment4SubQuery(null, "T",
                    "CASE WHEN " + pivotData.getQuery() + " THEN " + delimitIdentifier(columnName) + " END"));
                caseStatement.append(" ");
                caseStatement.append(delimitIdentifier(
                    pivotColGenerator.createColumnName(columnName, aggMethod, pivotData.getValues())));
            }
            innerStatementBuilder.append(caseStatement);
        }

        innerStatementBuilder.append(" FROM (" + query + ") T");
        return innerStatementBuilder;
    }

    /**
     * @param query input query.
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Outer GROUP BY statement
     */
    protected String createOuterGroupByStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator) {
        StringBuilder outerGroupByStatement = new StringBuilder();
        for (String columnName : groupByColumnsList) {
            final String quotedColumnName = "T." + delimitIdentifier(columnName);
            outerGroupByStatement.append(quotedColumnName).append(", ");
        }
        for (int i = 1; i < pivotColumnDatas.size() + 1; i++) {
            String identifier = delimitIdentifier("P_" + i);
            for (int j = 1; j < aggValues.size() + 1; j++) {
                outerGroupByStatement.append(identifier).append(".c").append(j).append(", ");
            }
        }
        deleteTheLastCommaFromStringBuilder(outerGroupByStatement);
        return outerGroupByStatement.toString();
    }

    /**
     * @param query input query.
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Outer GROUP BY statement
     */
    protected String createOuterGroupByStatementForCasePivot(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator) {
        return createOuterSelectStatementForCasePivot(query, groupByColumnsList, pivotColumnDatas, aggValues,
            pivotColGenerator);
    }

    /**
     * @param query input query.
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Outer SELECT statement
     */
    protected String createOuterSelectStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator) {

        String groupbyColumns = groupByColumnsList.stream().map(columnName -> "T." + delimitIdentifier(columnName))
            .collect(Collectors.joining(", "));

        StringBuilder outerSelectStatement = new StringBuilder(groupbyColumns);

        int idx = 1;
        for (PivotColumnData pivotColumnData : pivotColumnDatas) {
            String identifier = delimitIdentifier("P_" + idx);
            int j = 1;
            for (Pair<String, DBAggregationFunction> pair : aggValues) {
                outerSelectStatement.append(", ");
                String pivotColName =
                    pivotColGenerator.createColumnName(pair.getFirst(), pair.getSecond(), pivotColumnData.getValues());
                String columnIdentifier = identifier + ".c" + j;
                outerSelectStatement.append(columnIdentifier).append(" ").append(delimitIdentifier(pivotColName));
                j++;
            }
            idx++;
        }

        outerSelectStatement.append(" FROM (" + query + ") T");
        return outerSelectStatement.toString();
    }

    /**
     * @param query input query.
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @return Outer SELECT statement
     */
    protected String createOuterSelectStatementForCasePivot(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator) {

        final String outerSelectStatement = groupByColumnsList.stream()
            .map(columnName -> "T." + delimitIdentifier(columnName)).collect(Collectors.joining(", "));

        return outerSelectStatement;
    }

    /**
     * delete the last comma if any from the given parameter
     *
     * @param outerSelectStatement
     */
    protected void deleteTheLastCommaFromStringBuilder(final StringBuilder outerSelectStatement) {
        final int newLength = outerSelectStatement.length() - 2;
        if (newLength > 0) {
            outerSelectStatement.setLength(newLength);
        }
    }

    /**
     * @param pivotElements Columns and corresponding elements used as pivot
     * @return A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     */
    protected List<PivotColumnData> getPivotDataQueries(final Map<DataColumnSpec, Set<Object>> pivotElements) {
        List<DataColumnSpec> columnSpecs = new LinkedList<>(pivotElements.keySet());
        final List<PivotColumnData> pivotColumnDatas = new LinkedList<>();
        getPivotColumnData(pivotElements, columnSpecs, null, null, pivotColumnDatas);
        return pivotColumnDatas;
    }

    private String createColumnName(final String columnName, final DBAggregationFunction function) {
        final String method = function.getColumnName();
        switch (m_parameters.getColumnNamePolicy()) {
            case KEEP_ORIGINAL_NAME:
                return columnName;
            case AGGREGATION_METHOD_COLUMN_NAME:
                return method + "(" + columnName + ")";
            case COLUMN_NAME_AGGREGATION_METHOD:
                return columnName + "(" + method + ")";
            default:
                return columnName;
        }
    }

    private String createGroupByAggregationColumnName(final String tableName, final String origName,
        final DBAggregationFunction function) {
        // TODO: this needs to be passed in as first parameter.
        StringBuilder builder = new StringBuilder(function.getSQLFragment(null, tableName, origName));
        builder.append(" AS ");
        builder.append(delimitIdentifier(createColumnName(origName, function)));
        return builder.toString();
    }

    private void getPivotColumnData(final Map<DataColumnSpec, Set<Object>> pivotElements,
        final List<DataColumnSpec> columnSpecs, final List<Object> parentVals, final List<DataColumnSpec> parentCols,
        final List<PivotColumnData> pivotColumnDatas) {

        final DataColumnSpec rootColumn = columnSpecs.get(0);
        final LinkedList<DataColumnSpec> restColNames = new LinkedList<>(columnSpecs);
        restColNames.remove(rootColumn);
        for (Object value : pivotElements.get(rootColumn)) {
            final List<Object> myVals = new LinkedList<>();
            final List<DataColumnSpec> myCols = new LinkedList<>();
            if (parentVals != null) {
                myVals.addAll(parentVals);
                myCols.addAll(parentCols);
            }
            myVals.add(value);
            myCols.add(rootColumn);
            if (!restColNames.isEmpty()) {
                getPivotColumnData(pivotElements, restColNames, myVals, myCols, pivotColumnDatas);
            } else {
                // TODO: this needs to be passed in as first parameter.
                pivotColumnDatas.add(new PivotColumnData(null, myCols, myVals));
            }
        }
    }

    private StringBuilder getResultStatement(final String outerSelectStatement, final StringBuilder innerStatement,
        final String outerGroupByStatement) {
        StringBuilder result = new StringBuilder();
        result.append(" SELECT ").append(outerSelectStatement).append(innerStatement);
        if (!outerGroupByStatement.isEmpty()) {
            result.append(" GROUP BY ").append(outerGroupByStatement);
        }
        return result;
    }

}
