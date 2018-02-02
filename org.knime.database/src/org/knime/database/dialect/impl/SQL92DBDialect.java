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
import java.util.Random;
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
    /**
     * The singleton {@link SQL92DBDialect} instance.
     */
    private static final SQL92DBDialect INSTANCE = new SQL92DBDialect();

    /**
     * Gets the singleton {@link SQL92DBDialect} instance.
     *
     * @return the only instance of {@link SQL92DBDialect}.
     */
    public static DBDialect getInstance() {
        return INSTANCE;
    }

    private final Random m_random = new Random();

    /**
     * Constructs a {@link SQL92DBDialect} object.
     */
    protected SQL92DBDialect() {
        // Only for limiting visibility.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createFullName(final DBSchemaObject schemaObject, final DBDialectParameters dialectParameters) {
        return createFullName(Objects.requireNonNull(schemaObject, "table").getSchemaName(), schemaObject.getName(),
            dialectParameters);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createFullName(final String schema, final String name, final DBDialectParameters dialectParameters) {
        if (StringUtils.isBlank(Objects.requireNonNull(name, "name"))) {
            throw new IllegalArgumentException("name must not be " + (name.isEmpty() ? "empty." : "whitespace only."));
        }
        final String delimitedTableName = delimitIdentifier(name, dialectParameters);
        return StringUtils.isBlank(schema) ? delimitedTableName
            : delimitIdentifier(schema, dialectParameters) + '.' + delimitedTableName;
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
        return "SQL-92 dialect";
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
    public boolean supports(final DBType databaseType) {
        return true;
    }

    // Utility

    /**
     * {@inheritDoc}
     */
    @Override
    public String delimitIdentifier(final String identifier, final DBDialectParameters dialectParameters) {
        Objects.requireNonNull(identifier, "identifier");
        final String result;
        if (dialectParameters.isIdentifierDelimitingEnabled()) {
            final String delimiter = dialectParameters.getDelimiter();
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
    public String enrichTempTableName(final String tempTable, final DBDialectParameters dialectParameters) {
        return tempTable;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getTempTableName(final DBDialectParameters dialectParameters) {
        return "tempTable_" + Math.abs(m_random.nextLong());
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
        // FIXME: Return non-null ({ GLOBAL | LOCAL } TEMPORARY) only if full support to SQL-92 is indicated.
        return "GLOBAL TEMPORARY";
    }

    // DDL

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getCreateTableStatment(final CreateTableParameters parameters,
        final DBDialectParameters dialectParameters) {
        final StringBuilder builder = new StringBuilder();
        appendTableDefinitionStart(builder, parameters, dialectParameters);
        builder.append(" (");
        appendColumnDefinitions(builder, parameters, dialectParameters);
        if (parameters.getKeys().length > 0) {
            builder.append(", ");
            appendConstraintDefinitions(builder, parameters, dialectParameters);
        }
        builder.append(')');
        if (!StringUtils.isBlank(parameters.getAdditionalSQLStatement())) {
            builder.append(" ").append(parameters.getAdditionalSQLStatement());
        }
        return new SQLQuery(builder.toString());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql,
        final DBDialectParameters dialectParameters) {
        // Not part of the standard.
        throw new UnsupportedOperationException("CREATE TABLE AS SELECT is not part of the SQL-92 syntax.");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade,
        final DBDialectParameters dialectParameters) {
        // FIXME: Not supported at entry level.
        final StringBuilder statement =
            new StringBuilder("DROP TABLE ").append(createFullName(schemaObject, dialectParameters));
        if (cascade) {
            statement.append(" CASCADE");
        }
        return new SQLQuery(statement.toString());
    }

    /**
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>11.18 &lt;drop table statement&gt;</li>
     * </ul>
     *
     * @param statement the {@link StringBuilder} containing the statement to append to.
     * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected void appendTableDefinitionStart(final StringBuilder statement, final CreateTableParameters parameters,
        final DBDialectParameters dialectParameters) {
        // parameters.getTableName(), parameters.isTemporary(), parameters.isIfNotExists()
        // FIXME: Temporary table not supported below full level.
        statement.append("CREATE ");
        final DBSchemaObject schemaObject = parameters.getTableName();
        final String tableName;
        if (parameters.isTemporary()) {
            statement.append(temporary()).append(' ');
            tableName = enrichTempTableName(schemaObject.getName(), dialectParameters);
        } else {
            tableName = schemaObject.getName();
        }
        statement.append("TABLE ");
        if (parameters.isIfNotExists()) {
            final String ifNotExists = ifNotExists();
            if (StringUtils.isNotBlank(ifNotExists)) {
                statement.append(ifNotExists).append(' ');
            }
        }
        statement.append(createFullName(schemaObject.getSchemaName(), tableName, dialectParameters));
    }

    /**
     * Appends the column definitions to a table definition statement.
     *
     * @param statement the {@link StringBuilder} containing the statement to append to.
     * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected void appendColumnDefinitions(final StringBuilder statement, final CreateTableParameters parameters,
        final DBDialectParameters dialectParameters) {
        boolean separate = false;
        for (DBColumn column : parameters.getColumns()) {
            if (separate) {
                statement.append(", ");
            } else {
                separate = true;
            }
            statement.append(delimitIdentifier(column.getName(), dialectParameters)).append(' ')
                .append(column.getType());
            if (column.isNotNull()) {
                statement.append(" NOT NULL");
            }
        }
    }

    /**
     * Appends the constraint definitions to a table definition statement.
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>11.6 &lt;table constraint definition&gt;</li>
     * </ul>
     *
     * @param statement the {@link StringBuilder} containing the statement to append to.
     * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected void appendConstraintDefinitions(final StringBuilder statement, final CreateTableParameters parameters,
        final DBDialectParameters dialectParameters) {
        boolean separateConstraints = false;
        for (DBKey key : parameters.getKeys()) {
            if (separateConstraints) {
                statement.append(", ");
            } else {
                separateConstraints = true;
            }
            // FIXME: Constraint name can not be defined in Entry SQL.
            final boolean constraintNameDefinitionAllowed = true;
            if (constraintNameDefinitionAllowed) {
                statement.append("CONSTRAINT ").append(delimitIdentifier(key.getName(), dialectParameters)).append(' ');
            }
            statement.append(key.isPrimaryKey() ? "PRIMARY KEY" : "UNIQUE").append(" (");
            boolean separateColumns = false;
            for (final DBColumn column : key.getColumns()) {
                if (separateColumns) {
                    statement.append(", ");
                } else {
                    separateColumns = true;
                }
                statement.append(delimitIdentifier(column.getName(), dialectParameters));
            }
            statement.append(')');
        }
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
    public SQLQuery createDeleteStatement(final DBSchemaObject schemaObject,
        final DBDialectParameters dialectParameters, final String... whereColumns) {
        Objects.requireNonNull(schemaObject, "schemaObject");
        Objects.requireNonNull(whereColumns, "whereColumns");
        // Intermediate (and entry) level SQL says the table in the from clause must not
        // be a table that is identified in a from clause of any search condition subquery.
        // No such constructs are used, so this method applies to all levels.
        final StringBuilder query =
            new StringBuilder("DELETE FROM ").append(createFullName(schemaObject, dialectParameters)).append(" WHERE");
        final String whereColumnString = Arrays.stream(whereColumns)
            .map(columnName -> delimitIdentifier(columnName, dialectParameters).concat(" = ?"))
            .collect(Collectors.joining(" AND "));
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
    public SQLQuery createDistinctSelectFromQuery(final SQLQuery query, final DBDialectParameters dialectParameters,
        final String... columns) {
        // Intermediate level limitations: A.1 6)
        // Entry level limitations: A.2 7)
        // FIXME: Intermediate (and entry) level SQL does not support derived tables as table references.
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
        final String columnNames = Arrays.stream(columns).map(column -> delimitIdentifier(column, dialectParameters))
            .collect(Collectors.joining(", "));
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
    public SQLQuery createGroupByStatement(final GroupByParameters groupByParameters,
        final DBDialectParameters dialectParameters) {
        final String tableName = groupByParameters.getTableName().getName();
        final String query = groupByParameters.getQuery().getQuery();
        final List<String> groupByColumns = groupByParameters.getGroupByColumns();
        final List<Pair<String, DBAggregationFunction>> aggValues = groupByParameters.getAggregationValues();

        final String groupByColumnString = groupByColumns.stream()
            .map(column -> delimitIdentifier(column, dialectParameters)).collect(Collectors.joining(", "));

        String countStarColumnString = "";
        if (groupByParameters.isAddCountStar()) {
            countStarColumnString =
                "COUNT(*) AS " + delimitIdentifier(groupByParameters.getCountStarColumnName(), dialectParameters);
        }

        final String aggregationColumns = aggValues.stream().map(p -> createGroupByAggregationColumnName(tableName,
            p.getFirst(), p.getSecond(), groupByParameters, dialectParameters)).collect(Collectors.joining(", "));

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
        // FIXME: use DBCapability class (attributes) here
        //(appendAs)
        //        if (true) {
        //            builder.append("AS ");
        //        }
        builder.append(delimitIdentifier(tableName, dialectParameters));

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
    public SQLQuery createInsertStatement(final DBSchemaObject schemaObject,
        final DBDialectParameters dialectParameters, final String... columnNames) {
        // Intermediate level limitations: A.1 55)
        // Entry level limitations: A.2 63)
        // If the data types match, then this implementation requires only entry level support.
        final String wildcards = Arrays.stream(columnNames).map(v -> "?").collect(Collectors.joining(",", "(", ")"));
        String columnNameString = Arrays.stream(columnNames).map(column -> delimitIdentifier(column, dialectParameters))
            .collect(Collectors.joining(", "));
        return new SQLQuery("INSERT INTO " + createFullName(schemaObject, dialectParameters) + " (" + columnNameString
            + ") VALUES " + wildcards);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createPivotStatement(final PivotParameters pivotParameters,
        final DBDialectParameters dialectParameters) {
        final SQLQuery query = pivotParameters.getQuery();
        final String queryString = query.getQuery();
        final List<String> groupByColumns = pivotParameters.getGroupByColumns();
        final Map<DataColumnSpec, Set<Object>> pivotElements = pivotParameters.getPivotElements();
        final List<Pair<String, DBAggregationFunction>> aggValues = pivotParameters.getAggregationValues();
        final PivotColumnNameGenerator pivotColGenerator = pivotParameters.getPivotColName();

        final List<PivotColumnData> pivotColumnData = getPivotDataQueries(pivotElements, dialectParameters);
        // FIXME: This needs to (also) be the result of the evaluation of conformance with the standard.
        final boolean caseCaseBeUsed = dialectParameters.isCaseSupported();
        final String outerSelectStatement = caseCaseBeUsed
            ? createOuterSelectStatementForCasePivot(queryString, groupByColumns, pivotColumnData, aggValues,
                pivotColGenerator, dialectParameters)
            : createOuterSelectStatement(queryString, groupByColumns, pivotColumnData, aggValues, pivotColGenerator,
                dialectParameters);
        final StringBuilder innerStatement = caseCaseBeUsed
            ? createInnerStatementForCasePivot(queryString, groupByColumns, pivotColumnData, aggValues,
                pivotColGenerator, dialectParameters)
            : createInnerStatement(queryString, groupByColumns, pivotColumnData, aggValues, pivotColGenerator,
                dialectParameters);
        final String outerGroupByStatement = caseCaseBeUsed
            ? createOuterGroupByStatementForCasePivot(queryString, groupByColumns, pivotColumnData, aggValues,
                pivotColGenerator, dialectParameters)
            : createOuterGroupByStatement(queryString, groupByColumns, pivotColumnData, aggValues, pivotColGenerator,
                dialectParameters);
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
    public SQLQuery createSelectStatement(final String schema, final String name,
        final DBDialectParameters dialectParameters) {
        return new SQLQuery("SELECT * FROM " + createFullName(schema, name, dialectParameters));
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
        final String[] whereColumns, final DBDialectParameters dialectParameters) {
        // Intermediate level limitations: A.1 57)
        // Entry level limitations: A.2 65)
        // Because none of the values is a query from the updated table
        // then this implementation requires intermediate level support.
        // If the data types also match, then this implementation requires only entry level support.
        final StringBuilder query =
            new StringBuilder("UPDATE ").append(createFullName(schemaObject, dialectParameters)).append(" SET ")
                .append(Arrays.stream(setColumns)
                    .map(columnName -> delimitIdentifier(columnName, dialectParameters) + " = ?")
                    .collect(Collectors.joining(",")))
                .append(" WHERE ")
                .append(Arrays.stream(whereColumns).map(column -> delimitIdentifier(column, dialectParameters) + " = ?")
                    .collect(Collectors.joining(" AND ")));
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
    public SQLQuery forMetadataOnly(final SQLQuery sql, final DBDialectParameters dialectParameters) {
        // Intermediate level limitations: A.1 6)
        // Entry level limitations: A.2 7) 20)
        // FIXME: Intermediate (and entry) level SQL does not support derived tables as table references.
        return new SQLQuery(
            "SELECT * FROM (" + sql.getQuery() + ") " + getTempTableName(dialectParameters) + " WHERE 1 = 0");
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
    public SQLQuery getTableExistsStatement(final DBSchemaObject schemaObject,
        final DBDialectParameters dialectParameters) {
        return new SQLQuery("SELECT 0 FROM " + createFullName(schemaObject, dialectParameters) + " WHERE 1 = 0");
    }

    /**
     * @param query input query.
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return Inner SQL statement
     */
    protected StringBuilder createInnerStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator, final DBDialectParameters dialectParameters) {

        final StringBuilder aggregationValueBuilder = new StringBuilder();
        int idx = 1;
        for (Pair<String, DBAggregationFunction> entry : aggValues) {
            final String columnName = entry.getFirst();
            final String sqlFragment = entry.getSecond().getSQLFragment("A", columnName, this, dialectParameters);
            aggregationValueBuilder.append(sqlFragment + " c" + idx + ", ");
            idx++;
        }
        deleteTheLastCommaFromStringBuilder(aggregationValueBuilder);

        StringBuilder columnsGroupBy = new StringBuilder();
        StringBuilder columnsGroupByOperator = new StringBuilder();
        ArrayList<String> columnsGroupByOuterSelection = new ArrayList<>(groupByColumnsList.size());

        idx = 1;
        for (final String columnName : groupByColumnsList) {
            final String quotedColumnName = delimitIdentifier(columnName, dialectParameters);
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
            final String identifier = delimitIdentifier("P_" + idx, dialectParameters);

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
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return Inner SQL statement
     */
    protected StringBuilder createInnerStatementForCasePivot(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator, final DBDialectParameters dialectParameters) {

        final StringBuilder innerStatementBuilder = new StringBuilder();
        for (final PivotColumnData pivotData : pivotColumnDatas) {
            final StringBuilder caseStatement = new StringBuilder();
            for (Pair<String, DBAggregationFunction> entry : aggValues) {
                String columnName = entry.getFirst();
                DBAggregationFunction aggMethod = entry.getSecond();
                caseStatement.append(", ");
                caseStatement.append(aggMethod.getSQLFragment4SubQuery("T", "CASE WHEN " + pivotData.getQuery()
                    + " THEN " + delimitIdentifier(columnName, dialectParameters) + " END", this, dialectParameters));
                caseStatement.append(" ");
                caseStatement.append(
                    delimitIdentifier(pivotColGenerator.createColumnName(columnName, aggMethod, pivotData.getValues()),
                        dialectParameters));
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
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return Outer GROUP BY statement
     */
    protected String createOuterGroupByStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator, final DBDialectParameters dialectParameters) {
        StringBuilder outerGroupByStatement = new StringBuilder();
        for (String columnName : groupByColumnsList) {
            final String quotedColumnName = "T." + delimitIdentifier(columnName, dialectParameters);
            outerGroupByStatement.append(quotedColumnName).append(", ");
        }
        for (int i = 1; i < pivotColumnDatas.size() + 1; i++) {
            String identifier = delimitIdentifier("P_" + i, dialectParameters);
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
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return Outer GROUP BY statement
     */
    protected String createOuterGroupByStatementForCasePivot(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator, final DBDialectParameters dialectParameters) {
        return createOuterSelectStatementForCasePivot(query, groupByColumnsList, pivotColumnDatas, aggValues,
            pivotColGenerator, dialectParameters);
    }

    /**
     * @param query input query.
     * @param groupByColumnsList Name of columns used for GROUP BY
     * @param pivotColumnDatas A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     * @param aggValues Aggregation columns and corresponding functions
     * @param pivotColGenerator Column name generator
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return Outer SELECT statement
     */
    protected String createOuterSelectStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator, final DBDialectParameters dialectParameters) {

        String groupbyColumns =
            groupByColumnsList.stream().map(columnName -> "T." + delimitIdentifier(columnName, dialectParameters))
                .collect(Collectors.joining(", "));

        StringBuilder outerSelectStatement = new StringBuilder(groupbyColumns);

        int idx = 1;
        for (PivotColumnData pivotColumnData : pivotColumnDatas) {
            String identifier = delimitIdentifier("P_" + idx, dialectParameters);
            int j = 1;
            for (Pair<String, DBAggregationFunction> pair : aggValues) {
                outerSelectStatement.append(", ");
                String pivotColName =
                    pivotColGenerator.createColumnName(pair.getFirst(), pair.getSecond(), pivotColumnData.getValues());
                String columnIdentifier = identifier + ".c" + j;
                outerSelectStatement.append(columnIdentifier).append(" ")
                    .append(delimitIdentifier(pivotColName, dialectParameters));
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
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return Outer SELECT statement
     */
    protected String createOuterSelectStatementForCasePivot(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotColumnNameGenerator pivotColGenerator, final DBDialectParameters dialectParameters) {

        final String outerSelectStatement =
            groupByColumnsList.stream().map(columnName -> "T." + delimitIdentifier(columnName, dialectParameters))
                .collect(Collectors.joining(", "));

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
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return A list of {@link PivotColumnData}s containing all combinations of values in pivot columns
     */
    protected List<PivotColumnData> getPivotDataQueries(final Map<DataColumnSpec, Set<Object>> pivotElements,
        final DBDialectParameters dialectParameters) {
        List<DataColumnSpec> columnSpecs = new LinkedList<>(pivotElements.keySet());
        final List<PivotColumnData> pivotColumnDatas = new LinkedList<>();
        getPivotColumnData(pivotElements, columnSpecs, null, null, pivotColumnDatas, dialectParameters);
        return pivotColumnDatas;
    }

    private String createGroupByAggregationColumnName(final String tableName, final String origName,
        final DBAggregationFunction function, final GroupByParameters groupByParameters,
        final DBDialectParameters dialectParameters) {
        StringBuilder builder =
            new StringBuilder(function.getSQLFragment(tableName, origName, this, dialectParameters));
        builder.append(" AS ");
        builder.append(
            delimitIdentifier(groupByParameters.getColumnNameCreator().apply(origName, function), dialectParameters));
        return builder.toString();
    }

    private void getPivotColumnData(final Map<DataColumnSpec, Set<Object>> pivotElements,
        final List<DataColumnSpec> columnSpecs, final List<Object> parentVals, final List<DataColumnSpec> parentCols,
        final List<PivotColumnData> pivotColumnDatas, final DBDialectParameters dialectParameters) {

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
                getPivotColumnData(pivotElements, restColNames, myVals, myCols, pivotColumnDatas, dialectParameters);
            } else {
                pivotColumnDatas.add(new PivotColumnData(this, dialectParameters, myCols, myVals));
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
