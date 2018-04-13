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
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.util.Pair;
import org.knime.database.DBType;
import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.agent.node.manipulation.sorter.SortOrder;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.attribute.AttributeGroup;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBJoinFromClauseParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.DBSortItem;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.dialect.groupby.GroupByParameters;
import org.knime.database.dialect.impl.pivot.PivotColumnData;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.util.TriFunction;

/**
 * Implementation of the SQL-92 database dialect.
 *
 * @author Noemi Balassa
 */
public class SQL92DBSQLDialect
    implements DBSQLDialect, DBSQLDialect.DataDefinitionLanguage, DBSQLDialect.DataManipulationLanguage {
    /**
     * Attribute that indicates the capability to define names for {@code CONSTRAINT} definitions in
     * {@code CREATE TABLE} statements.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME;

    /**
     * Attribute that indicates the capability to drop tables.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_DROP_TABLE;

    /**
     * Attribute that indicates the capability of table references being derived tables.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE;

    /**
     * Attribute that indicates {@code CASE} expression capability.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_EXPRESSION_CASE;

    /**
     * Attribute that indicates the capability of database random function.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_RANDOM;

    /**
     * The {@linkplain AttributeGroup attribute group} {@linkplain AttributeGroup#getTitle() titled}
     * <i>Capabilities</i>.
     */
    public static final AttributeGroup ATTRIBUTE_GROUP_CAPABILITIES;

    /**
     * Attribute that contains the literal syntax for the {@code IF NOT EXISTS} condition for {@code CREATE TABLE}
     * statements. {@linkplain String#isEmpty() Empty} if the condition is not supported.
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS;

    /**
     * Attribute that contains the literal keyword or keyword for {@code CREATE [ { GLOBAL | LOCAL } TEMPORARY ] TABLE}
     * statements.
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY;

    /**
     * Attribute that contains the closing identifier delimiter, e.g.&nbsp;{@code "} or {@code ]}.
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING;

    /**
     * Attribute that contains the opening identifier delimiter, e.g.&nbsp;{@code "} or {@code [}.
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING;

    /**
     * Attribute that contains the keyword between the table/view name or derived table and the correlation name in
     * table reference expressions.
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of this} {@link DBSQLDialect}.
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder();
        // Capabilities
        ATTRIBUTE_GROUP_CAPABILITIES = builder.setGroup("knime.db.dialect.capabilities", "Dialect capabilities");
        ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME = builder.add(Accessibility.EDITABLE,
            "knime.db.dialect.sql.create_table.define_constraint_name", true, "CREATE TABLE CONSTRAINT name",
            "Whether names can be defined for CONSTRAINT definitions in CREATE TABLE statements.");
        ATTRIBUTE_CAPABILITY_DROP_TABLE = builder.add(Accessibility.EDITABLE, "knime.db.dialect.sql.drop_table", false,
            "DROP TABLE statement", "Whether DROP TABLE statements are part of the language.");
        ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE =
            builder.add(Accessibility.EDITABLE, "knime.db.dialect.sql.table_reference.derived_table", true,
                "Derived table reference", "Whether table references can be derived tables.");
        ATTRIBUTE_CAPABILITY_EXPRESSION_CASE =
            builder.add(Accessibility.EDITABLE, "knime.db.dialect.sql.capability.expression.case", false,
                "CASE expressions", "Whether CASE expressions are allowed in generated statements.");
        ATTRIBUTE_CAPABILITY_RANDOM = builder.add(Accessibility.READ_ONLY, "knime.db.dialect.sql.capability.random",
            false, "Supports random", "Whether RANDOM sampling are allowed in generated statements.");
        // Etc.
        builder.setGroup(null);
        ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING = builder.add(Accessibility.EDITABLE,
            "knime.db.dialect.sql.delimiter.identifier.closing", "\"", "Closing identifier delimiter", null);
        ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING = builder.add(Accessibility.EDITABLE,
            "knime.db.dialect.sql.delimiter.identifier.opening", "\"", "Opening identifier delimiter", null);
        ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS = builder.add(Accessibility.EDITABLE,
            "knime.db.dialect.sql.create_table.if_not_exists", "", "CREATE TABLE \"if not exists\" syntax",
            "The syntax for the table creation statement condition \"if not exists\"."
                + "<br>If empty, no such statement will automatically be created, though"
                + "<br>the same behavior may still be non-atomically achieved by nodes.");
        ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD =
            builder.add(Accessibility.EDITABLE, "knime.db.dialect.sql.table_reference.keyword", "AS",
                "Table reference keyword", "The keyword before correlation names in table references.");
        ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY =
            builder.add(Accessibility.EDITABLE, "knime.db.dialect.sql.create.table.temporary",
                // Could be non-null ({ GLOBAL | LOCAL } TEMPORARY) only if full support to SQL-92 is indicated.
                "GLOBAL TEMPORARY", "CREATE \"temporary\" TABLE syntax",
                "The keyword or keywords for creating temporary tables.");
        ATTRIBUTES = builder.build();
    }

    /**
     * The singleton {@link SQL92DBSQLDialect} instance.
     */
    private static final SQL92DBSQLDialect INSTANCE = new SQL92DBSQLDialect();

    /**
     * Gets the singleton {@link SQL92DBSQLDialect} instance.
     *
     * @return the only instance of {@link SQL92DBSQLDialect}.
     */
    public static DBSQLDialect getInstance() {
        return INSTANCE;
    }

    /**
     * Constructs a {@link SQL92DBSQLDialect} object.
     */
    protected SQL92DBSQLDialect() {
        // Only for limiting visibility.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createFullName(final DBSchemaObject schemaObject, final DBSQLDialectParameters dialectParameters) {
        return createFullName(Objects.requireNonNull(schemaObject, "table").getSchemaName(), schemaObject.getName(),
            dialectParameters);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createFullName(final String schema, final String name,
        final DBSQLDialectParameters dialectParameters) {
        if (StringUtils.isBlank(Objects.requireNonNull(name, "name"))) {
            throw new IllegalArgumentException("name must not be " + (name.isEmpty() ? "empty." : "whitespace only."));
        }
        final String delimitedTableName = delimit(name, dialectParameters);
        return StringUtils.isBlank(schema) ? delimitedTableName
            : delimit(schema, dialectParameters) + '.' + delimitedTableName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataDefinitionLanguage dataDefinition() {
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataManipulationLanguage dataManipulation() {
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

    /**
     * {@inheritDoc}
     */
    @Override
    public AttributeCollection getAttributes() {
        return ATTRIBUTES;
    }

    // Utility

    /**
     * {@inheritDoc}
     */
    @Override
    public String asColumn(final String expression, final String columnName,
        final DBSQLDialectParameters dialectParameters) {
        if (StringUtils.isBlank(Objects.requireNonNull(expression, "expression"))) {
            throw new IllegalArgumentException(
                "expression must not be " + (expression.isEmpty() ? "empty." : "whitespace only."));
        }
        if (StringUtils.isBlank(Objects.requireNonNull(columnName, "columnName"))) {
            throw new IllegalArgumentException(
                "columnName must not be " + (columnName.isEmpty() ? "empty." : "whitespace only."));
        }
        return expression + " AS " + delimit(columnName, dialectParameters);
    }

    private StringBuilder asColumn(final StringBuilder buffer, final String columnName,
        final DBSQLDialectParameters dialectParameters) {
        return buffer.append(" AS ").append(delimit(columnName, dialectParameters));
    }

    @Override
    public String asTable(final String expression, final String correlationName,
        final DBSQLDialectParameters dialectParameters) {
        if (StringUtils.isBlank(Objects.requireNonNull(expression, "expression"))) {
            throw new IllegalArgumentException(
                "expression must not be " + (expression.isEmpty() ? "empty." : "whitespace only."));
        }
        if (StringUtils.isBlank(Objects.requireNonNull(correlationName, "correlationName"))) {
            throw new IllegalArgumentException(
                "correlationName must not be " + (correlationName.isEmpty() ? "empty." : "whitespace only."));
        }
        final String keyword = dialectParameters.getAttributeValues().get(ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD);
        final int keywordLength = keyword.length();
        final StringBuilder buffer = new StringBuilder(
            expression.length() + (keywordLength > 0 ? keywordLength + 2 : 1) + correlationName.length())
                .append(expression);
        return asTable(buffer, keyword, correlationName, dialectParameters).toString();
    }

    private StringBuilder asTable(final StringBuilder buffer, final String asKeyword, final String correlationName,
        final DBSQLDialectParameters dialectParameters) {
        final String keyword = asKeyword == null
            ? dialectParameters.getAttributeValues().get(ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD) : asKeyword;
        if (!keyword.isEmpty()) {
            buffer.append(' ').append(keyword);
        }
        return buffer.append(' ').append(delimit(correlationName, dialectParameters));
    }

    @Override
    public String delimit(final String identifier, final DBSQLDialectParameters dialectParameters) {
        Objects.requireNonNull(identifier, "identifier");
        final String result;
        if (dialectParameters.isIdentifierDelimitingEnabled()) {
            result = dialectParameters.getOpeningDelimiter() + identifier + dialectParameters.getClosingDelimiter();
        } else {
            result = identifier;
        }
        return result;
    }

    @Override
    public String[] delimitArray(final String[] array, final DBSQLDialectParameters dialectParameters) {
        return Arrays.stream(array).map(s -> delimit(s, dialectParameters)).toArray(String[]::new);
    }

    @Override
    public String delimitTable(final DefaultDBTable table, final DBSQLDialectParameters dialectParameters) {
        final String schema = table.getSchemaName();
        final String delimitedSchema = schema == null ? "" : delimit(schema, dialectParameters);
        final String delimitedTable = delimit(table.getName(), dialectParameters);
        return Stream.of(delimitedSchema, delimitedTable).filter(s -> !s.isEmpty()).collect(Collectors.joining("."));
    }

    @Override
    public String columnAs(final DefaultDBTable table, final String column, final String expression,
        final DBSQLDialectParameters dialectParameters) {
        return delimitTable(table, dialectParameters) + "." + delimit(column, dialectParameters) + " AS "
            + delimit(expression, dialectParameters);

    }

    @Override
    public String enrichTempTableName(final String tempTable, final DBSQLDialectParameters dialectParameters) {
        return tempTable;
    }

    @Override
    public String getTempTableName(final DBSQLDialectParameters dialectParameters) {
        return "tempTable_" + ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);
    }

    // DDL

    @Override
    public SQLQuery getCreateTableStatement(final CreateTableParameters parameters,
        final DBSQLDialectParameters dialectParameters) {
        final StringBuilder builder = new StringBuilder();
        appendTableDefinitionStart(builder, parameters, dialectParameters);
        builder.append(" (");
        appendColumnDefinitions(builder, parameters, dialectParameters);
        if (parameters.getUniqueConstraints().length > 0) {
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
        final DBSQLDialectParameters dialectParameters) {
        // Not part of the standard.
        throw new UnsupportedOperationException("CREATE TABLE AS SELECT is not part of the SQL-92 syntax.");
    }

    /**
     * {@inheritDoc}
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>11.18 &lt;drop table statement&gt;</li>
     * </ul>
     */
    @Override
    public SQLQuery getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade,
        final DBSQLDialectParameters dialectParameters) {
        // Not supported at entry level.
        if (!dialectParameters.getAttributeValues().get(ATTRIBUTE_CAPABILITY_DROP_TABLE)) {
            throw new UnsupportedOperationException("DROP TABLE is not part of the language.");
        }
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
     * <li>11.3 &lt;table definition&gt;</li>
     * </ul>
     *
     * @param statement the {@link StringBuilder} containing the statement to append to.
     * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected void appendTableDefinitionStart(final StringBuilder statement, final CreateTableParameters parameters,
        final DBSQLDialectParameters dialectParameters) {
        statement.append("CREATE ");
        final DBSchemaObject schemaObject = parameters.getTableName();
        final String tableName;
        if (parameters.isTemporary()) {
            // Temporary table not supported below full level.
            final String temporary =
                dialectParameters.getAttributeValues().get(ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY);
            if (!temporary.isEmpty()) {
                statement.append(temporary).append(' ');
            }
            tableName = enrichTempTableName(schemaObject.getName(), dialectParameters);
        } else {
            tableName = schemaObject.getName();
        }
        statement.append("TABLE ");
        if (parameters.isIfNotExists()) {
            final String ifNotExists =
                dialectParameters.getAttributeValues().get(ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS);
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
        final DBSQLDialectParameters dialectParameters) {
        boolean separate = false;
        for (final DBColumn column : parameters.getColumns()) {
            if (separate) {
                statement.append(", ");
            } else {
                separate = true;
            }
            statement.append(delimit(column.getName(), dialectParameters)).append(' ').append(column.getType());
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
        final DBSQLDialectParameters dialectParameters) {
        boolean separateConstraints = false;
        for (DBUniqueConstraint key : parameters.getUniqueConstraints()) {
            if (separateConstraints) {
                statement.append(", ");
            } else {
                separateConstraints = true;
            }
            // Constraint name can not be defined in Entry SQL.
            if (dialectParameters.getAttributeValues().get(ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME)) {
                statement.append("CONSTRAINT ").append(delimit(key.getName(), dialectParameters)).append(' ');
            }
            statement.append(key.isPrimaryKey() ? "PRIMARY KEY" : "UNIQUE").append(" (");
            boolean separateColumns = false;
            for (final DBColumn column : key.getColumns()) {
                if (separateColumns) {
                    statement.append(", ");
                } else {
                    separateColumns = true;
                }
                statement.append(delimit(column.getName(), dialectParameters));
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
        final DBSQLDialectParameters dialectParameters, final String... whereColumns) {
        Objects.requireNonNull(schemaObject, "schemaObject");
        Objects.requireNonNull(whereColumns, "whereColumns");
        // Intermediate (and entry) level SQL says the table in the from clause must not
        // be a table that is identified in a from clause of any search condition subquery.
        // No such constructs are used, so this method applies to all levels.
        final StringBuilder query =
            new StringBuilder("DELETE FROM ").append(createFullName(schemaObject, dialectParameters)).append(" WHERE");
        final String whereColumnString =
            Arrays.stream(whereColumns).map(columnName -> delimit(columnName, dialectParameters).concat(" = ?"))
                .collect(Collectors.joining(" AND "));
        query.append(whereColumnString);
        return new SQLQuery(query.toString());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createCountFromQuery(final SQLQuery query, final DBSQLDialectParameters dialectParameters) {
        return new SQLQuery("SELECT COUNT(1) FROM (" + query.getQuery() + ") " + getTempTableName(dialectParameters));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createStratifiedCountQuery(final SQLQuery query, final String column,
        final DBSQLDialectParameters dialectParameters) {

        final String quatedClassName = delimit(column, dialectParameters);
        final String tableName = getTempTableName(dialectParameters);
        return new SQLQuery("SELECT " + tableName + "." + quatedClassName + ", COUNT(1) FROM (" + query.getQuery()
            + ") " + tableName + " GROUP BY " + tableName + "." + quatedClassName);

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createStratifiedQuery(final SQLQuery query, final String column, final boolean useRandomSampling,
        final Map<Object, Long> classValuesAndLimits, final DBSQLDialectParameters dialectParameters) {

        final String tableName = getTempTableName(dialectParameters);
        final String delimitedColumn = delimit(column, dialectParameters);

        final StringBuilder resultQuery = new StringBuilder("SELECT * FROM (");
        int counter = 0;
        for (Map.Entry<Object, Long> classes : classValuesAndLimits.entrySet()) {
            final Object className = classes.getKey();
            final long valueToLimit = classes.getValue().longValue();

            final String valueEqulation = className == null ? " is null" : "='" + className + "'";

            final SQLQuery sql = new SQLQuery("SELECT * FROM (" + query + ") " + tableName + " WHERE " + tableName + "."
                + delimitedColumn + valueEqulation);

            SQLQuery limitQuery = useRandomSampling ? randomRows(sql, valueToLimit, dialectParameters)
                : limitRows(sql, valueToLimit, dialectParameters);

            resultQuery.append(limitQuery);

            if (counter < classValuesAndLimits.size() - 1) {
                resultQuery.append(") A \n UNION ALL SELECT * FROM (");
            } else {
                resultQuery.append(") A");
            }
            counter++;
        }
        return new SQLQuery(resultQuery.toString());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery limitRows(final SQLQuery query, final long count, final DBSQLDialectParameters dialectParameters) {
        return new SQLQuery(
            "SELECT * FROM (" + query.getQuery() + ") " + getTempTableName(dialectParameters) + " LIMIT " + count);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery randomRows(final SQLQuery query, final long count, final DBSQLDialectParameters dialectParameters) {
        return limitRows(query, count, dialectParameters);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992) 6.3 &lt;table reference&gt;
     * </p>
     */
    @Override
    public SQLQuery createDistinctSelectFromQuery(final SQLQuery query, final DBSQLDialectParameters dialectParameters,
        final String... columns) {
        Objects.requireNonNull(query, "query");
        // Intermediate level limitations: A.1 6)
        // Entry level limitations: A.2 7)
        // Intermediate (and entry) level SQL does not support derived tables as table references.
        if (!dialectParameters.getAttributeValues().get(ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE)) {
            throw new UnsupportedOperationException("The table reference cannot be a derived table.");
        }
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
            Arrays.stream(columns).map(column -> delimit(column, dialectParameters)).collect(Collectors.joining(", "));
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
        final DBSQLDialectParameters dialectParameters) {
        final String tableName = groupByParameters.getTableName().getName();
        final String query = groupByParameters.getQuery().getQuery();
        final List<String> groupByColumns = groupByParameters.getGroupByColumns();
        final List<Pair<String, DBAggregationFunction>> aggValues = groupByParameters.getAggregationValues();

        final String groupByColumnString =
            groupByColumns.stream().map(column -> delimit(column, dialectParameters)).collect(Collectors.joining(", "));

        String countStarColumnString = "";
        if (groupByParameters.isAddCountStar()) {
            countStarColumnString = asColumn("COUNT(*)", groupByParameters.getCountStarColumnName(), dialectParameters);
        }

        final String aggregationColumns = aggValues.stream().map(p -> createGroupByAggregationColumnName(tableName,
            p.getFirst(), p.getSecond(), groupByParameters, dialectParameters)).collect(Collectors.joining(", "));

        String columns = Stream.of(groupByColumnString, countStarColumnString, aggregationColumns)
            .filter(s -> !s.isEmpty()).collect(Collectors.joining(", "));

        StringBuilder builder =
            new StringBuilder("SELECT ").append(columns).append(" FROM (").append(query).append(')');
        asTable(builder, null, tableName, dialectParameters);
        if (!groupByColumns.isEmpty()) {
            builder.append(" GROUP BY ");
            builder.append(groupByColumnString);
        }

        SQLQuery groupByQuery = new SQLQuery(builder.toString());
        return groupByQuery;
    }

    @Override
    public SQLPart selectAll() {
        return new SQLPart("SELECT * ");
    }

    @Override
    public SQLPart selectColumns(final String columns) {
        return new SQLPart("SELECT " + columns + " ");
    }

    @Override
    public SQLPart orderBy(final DBSortItem[] sortItems, final DBSQLDialectParameters dialectParameters) {

        final StringBuilder orderByClauseBuilder = new StringBuilder("ORDER BY ");

        for (int i = 0; i < sortItems.length; i++) {
            final DBSortItem item = sortItems[i];
            orderByClauseBuilder.append(delimit(item.getColumnName(), dialectParameters));

            if (item.getSortOrder() == SortOrder.DESCENDING) {
                orderByClauseBuilder.append(" DESC");
            }

            if (i + 1 < sortItems.length) {
                orderByClauseBuilder.append(", ");
            }
        }

        return new SQLPart(orderByClauseBuilder.toString());
    }

    @Override
    public SQLPart fromWithJoin(final DBJoinFromClauseParameters joinParameters,
        final DBSQLDialectParameters dialectParameters) {

        final String leftTable = joinParameters.getLeftTable();
        final String rightTable = joinParameters.getRightTable();

        final StringBuilder queryBuilder =
            new StringBuilder("FROM (" + joinParameters.getLeftQuery().getQuery() + ") " + leftTable);

        queryBuilder.append(" " + joinParameters.getJoinKeyword() + " (" + joinParameters.getRightQuery().getQuery()
            + ") " + rightTable);

        if (joinParameters.getLeftJoinOnColumns().length > 0) {
            final String joinPart = createJoinPart(joinParameters, dialectParameters, leftTable, rightTable);
            queryBuilder.append(" ON " + joinPart);
        }

        return new SQLPart(queryBuilder.toString());
    }

    private String createJoinPart(final DBJoinFromClauseParameters joinParameters,
        final DBSQLDialectParameters dialectParameters, final String delimitedTableLeft,
        final String delimitedTableRight) {

        final String[] delimitedLeftJoinOn = delimitArray(joinParameters.getLeftJoinOnColumns(), dialectParameters);
        final String[] delimitedRightJoinOn = delimitArray(joinParameters.getRightJoinOnColumns(), dialectParameters);

        StringBuilder joinPart = new StringBuilder();

        for (int i = 0; i < delimitedLeftJoinOn.length; i++) {
            joinPart.append(delimitedTableLeft + "." + delimitedLeftJoinOn[i] + "=" + delimitedTableRight + "."
                + delimitedRightJoinOn[i]);
            if (i + 1 < delimitedLeftJoinOn.length) {
                joinPart.append(joinParameters.getJoinOnColumnsConnection());
            }
        }
        return joinPart.toString();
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
        final DBSQLDialectParameters dialectParameters, final String... columnNames) {
        // Intermediate level limitations: A.1 55)
        // Entry level limitations: A.2 63)
        // If the data types match, then this implementation requires only entry level support.
        final String wildcards = Arrays.stream(columnNames).map(v -> "?").collect(Collectors.joining(",", "(", ")"));
        String columnNameString = Arrays.stream(columnNames).map(column -> delimit(column, dialectParameters))
            .collect(Collectors.joining(", "));
        return new SQLQuery("INSERT INTO " + createFullName(schemaObject, dialectParameters) + " (" + columnNameString
            + ") VALUES " + wildcards);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createPivotStatement(final PivotParameters pivotParameters,
        final DBSQLDialectParameters dialectParameters) {
        final SQLQuery query = pivotParameters.getQuery();
        final String queryString = query.getQuery();
        final List<String> groupByColumns = pivotParameters.getGroupByColumns();
        final Map<DataColumnSpec, Set<Object>> pivotElements = pivotParameters.getPivotElements();
        final List<Pair<String, DBAggregationFunction>> aggValues = pivotParameters.getAggregationValues();
        final List<PivotColumnData> pivotColumnData = getPivotDataQueries(pivotElements, dialectParameters);
        final String outerSelectStatement;
        final StringBuilder innerStatement;
        final String outerGroupByStatement;
        // This needs could also be the result of the evaluation of conformance with the standard.
        if (dialectParameters.getAttributeValues().get(ATTRIBUTE_CAPABILITY_EXPRESSION_CASE)) {
            outerSelectStatement = createOuterSelectStatementForCasePivot(queryString, groupByColumns, pivotColumnData,
                aggValues, dialectParameters);
            innerStatement = createInnerStatementForCasePivot(outerSelectStatement, queryString, groupByColumns,
                pivotColumnData, aggValues, pivotParameters, dialectParameters);
            outerGroupByStatement = createOuterSelectStatementForCasePivot(queryString, groupByColumns, pivotColumnData,
                aggValues, dialectParameters);
        } else {
            outerSelectStatement = createOuterSelectStatement(queryString, groupByColumns, pivotColumnData, aggValues,
                pivotParameters, dialectParameters);
            innerStatement = createInnerStatement(queryString, groupByColumns, pivotColumnData, aggValues,
                pivotParameters, dialectParameters);
            outerGroupByStatement =
                createOuterGroupByStatement(queryString, groupByColumns, pivotColumnData, aggValues, dialectParameters);
        }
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
        final DBSQLDialectParameters dialectParameters) {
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
        final String[] whereColumns, final DBSQLDialectParameters dialectParameters) {
        // Intermediate level limitations: A.1 57)
        // Entry level limitations: A.2 65)
        // Because none of the values is a query from the updated table
        // then this implementation requires intermediate level support.
        // If the data types also match, then this implementation requires only entry level support.
        final StringBuilder query =
            new StringBuilder("UPDATE ").append(createFullName(schemaObject, dialectParameters)).append(" SET ")
                .append(Arrays.stream(setColumns).map(columnName -> delimit(columnName, dialectParameters) + " = ?")
                    .collect(Collectors.joining(",")))
                .append(" WHERE ").append(Arrays.stream(whereColumns)
                    .map(column -> delimit(column, dialectParameters) + " = ?").collect(Collectors.joining(" AND ")));
        return new SQLQuery(query.toString());
    }

    @Override
    public SQLQuery[] createMergeStatement(final DBSchemaObject schemaObject, final String[] setColumns,
        final String[] whereColumns, final DBSQLDialectParameters dialectParameters) {
        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        return new SQLQuery[]{createUpdateStatement(schemaObject, setColumns, whereColumns, dialectParameters),
            createInsertStatement(schemaObject, dialectParameters, columns)};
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
    public SQLQuery forMetadataOnly(final SQLQuery sql, final DBSQLDialectParameters dialectParameters) {
        // Intermediate (and entry) level SQL does not support derived tables as table references.
        // Intermediate level limitations: A.1 6)
        // Entry level limitations: A.2 7) 20)
        if (!dialectParameters.getAttributeValues().get(ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE)) {
            throw new UnsupportedOperationException("The table reference cannot be a derived table.");
        }
        return new SQLQuery("SELECT * FROM "
            + asTable('(' + sql.getQuery() + ')', getTempTableName(dialectParameters), dialectParameters)
            + " WHERE 1 = 0");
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
        final DBSQLDialectParameters dialectParameters) {
        return new SQLQuery("SELECT 0 FROM " + createFullName(schemaObject, dialectParameters) + " WHERE 1 = 0");
    }

    private StringBuilder createInnerStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotParameters pivotParameters, final DBSQLDialectParameters dialectParameters) {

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
            final String quotedColumnName = delimit(columnName, dialectParameters);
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
            innerStatement.append("(SELECT ").append(columnsGroupBy).append(aggregationValueBuilder).append(" FROM (")
                .append(query).append(')');
            asTable(innerStatement, null, "A", dialectParameters).append(" WHERE ")
                .append(pivotData.getWhereClauseCondition());
            if (columnsGroupByOperator.length() > 0) {
                innerStatement.append(" GROUP BY ").append(columnsGroupByOperator);
            }

            innerStatement.append(')');
            final String identifier = "P_" + idx;
            asTable(innerStatement, null, identifier, dialectParameters);
            idx++;
            StringBuilder onStatement = new StringBuilder();
            for (int i = 1; i < columnsGroupByOuterSelection.size() + 1; i++) {
                if (i != 1) {
                    onStatement.append(" AND ");
                }
                onStatement.append("(").append(columnsGroupByOuterSelection.get(i - 1)).append("=")
                    .append(delimit(identifier, dialectParameters)).append(".g").append(i).append(")");
            }
            if (onStatement.length() > 0) {
                innerStatement.append(" ON ").append(onStatement);
            }
        }

        return innerStatement;
    }

    private StringBuilder createInnerStatementForCasePivot(final String outerSelectStatement, final String query,
        final List<String> groupByColumnsList, final List<PivotColumnData> pivotColumnDatas,
        final List<Pair<String, DBAggregationFunction>> aggValues, final PivotParameters pivotParameters,
        final DBSQLDialectParameters dialectParameters) {

        final StringBuilder innerStatementBuilder = new StringBuilder();
        final boolean noGroupByColumns = outerSelectStatement.isEmpty();
        boolean separate = !noGroupByColumns;
        for (final PivotColumnData pivotData : pivotColumnDatas) {
            final StringBuilder caseStatement = new StringBuilder();
            final TriFunction<String, DBAggregationFunction, List<Object>, String> columnNameCreator =
                pivotParameters.getColumnNameCreator();
            for (Pair<String, DBAggregationFunction> entry : aggValues) {
                String columnName = entry.getFirst();
                DBAggregationFunction aggMethod = entry.getSecond();
                if (separate) {
                    caseStatement.append(", ");
                } else {
                    separate = true;
                }
                caseStatement
                    .append(aggMethod.getSQLFragment4SubQuery("T", "CASE WHEN " + pivotData.getWhereClauseCondition()
                        + " THEN " + delimit(columnName, dialectParameters) + " END", this, dialectParameters));
                caseStatement.append(" ");
                caseStatement.append(
                    delimit(columnNameCreator.apply(columnName, aggMethod, pivotData.getValues()), dialectParameters));
            }
            innerStatementBuilder.append(caseStatement);
        }

        final boolean noColumns = noGroupByColumns && innerStatementBuilder.length() == 0;
        if (noColumns) {
            asColumn(innerStatementBuilder.append("NULL"), "NULL", dialectParameters);
        }
        asTable(innerStatementBuilder.append(" FROM (").append(query).append(')'), null, "T", dialectParameters);
        if (noColumns) {
            innerStatementBuilder.append(" WHERE 1 = 0");
        }
        return innerStatementBuilder;
    }

    private String createOuterGroupByStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final DBSQLDialectParameters dialectParameters) {
        StringBuilder outerGroupByStatement = new StringBuilder();
        for (String columnName : groupByColumnsList) {
            final String quotedColumnName = "T." + delimit(columnName, dialectParameters);
            outerGroupByStatement.append(quotedColumnName).append(", ");
        }
        for (int i = 1; i < pivotColumnDatas.size() + 1; i++) {
            String identifier = delimit("P_" + i, dialectParameters);
            for (int j = 1; j < aggValues.size() + 1; j++) {
                outerGroupByStatement.append(identifier).append(".c").append(j).append(", ");
            }
        }
        deleteTheLastCommaFromStringBuilder(outerGroupByStatement);
        return outerGroupByStatement.toString();
    }

    private String createOuterSelectStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotParameters pivotParameters, final DBSQLDialectParameters dialectParameters) {
        String groupbyColumns = groupByColumnsList.stream()
            .map(columnName -> "T." + delimit(columnName, dialectParameters)).collect(Collectors.joining(", "));
        StringBuilder outerSelectStatement = new StringBuilder(groupbyColumns);
        final TriFunction<String, DBAggregationFunction, List<Object>, String> columnNameCreator =
            pivotParameters.getColumnNameCreator();
        int idx = 1;
        boolean separate = !groupbyColumns.isEmpty();
        for (PivotColumnData pivotColumnData : pivotColumnDatas) {
            String identifier = delimit("P_" + idx, dialectParameters);
            int j = 1;
            for (Pair<String, DBAggregationFunction> pair : aggValues) {
                if (separate) {
                    outerSelectStatement.append(", ");
                } else {
                    separate = true;
                }
                String pivotColName =
                    columnNameCreator.apply(pair.getFirst(), pair.getSecond(), pivotColumnData.getValues());
                String columnIdentifier = identifier + ".c" + j;
                outerSelectStatement.append(columnIdentifier).append(" ")
                    .append(delimit(pivotColName, dialectParameters));
                j++;
            }
            idx++;
        }

        final boolean noColumns = outerSelectStatement.length() == 0;
        if (noColumns) {
            asColumn(outerSelectStatement.append("NULL"), "NULL", dialectParameters);
        }
        asTable(outerSelectStatement.append(" FROM (").append(query).append(')'), null, "T", dialectParameters);
        if (noColumns) {
            outerSelectStatement.append(" WHERE 1 = 0");
        }
        return outerSelectStatement.toString();
    }

    private String createOuterSelectStatementForCasePivot(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final DBSQLDialectParameters dialectParameters) {
        final String delimitedQualifierPrefix = delimit("T", dialectParameters) + '.';
        final String outerSelectStatement = groupByColumnsList.stream()
            .map(columnName -> delimitedQualifierPrefix.concat(delimit(columnName, dialectParameters)))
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
        final DBSQLDialectParameters dialectParameters) {
        List<DataColumnSpec> columnSpecs = new LinkedList<>(pivotElements.keySet());
        final List<PivotColumnData> pivotColumnDatas = new LinkedList<>();
        getPivotColumnData(pivotElements, columnSpecs, null, null, pivotColumnDatas, dialectParameters);
        return pivotColumnDatas;
    }

    private String createGroupByAggregationColumnName(final String tableName, final String origName,
        final DBAggregationFunction function, final GroupByParameters groupByParameters,
        final DBSQLDialectParameters dialectParameters) {
        return asColumn(function.getSQLFragment(tableName, origName, this, dialectParameters),
            groupByParameters.getColumnNameCreator().apply(origName, function), dialectParameters);
    }

    private void getPivotColumnData(final Map<DataColumnSpec, Set<Object>> pivotElements,
        final List<DataColumnSpec> columnSpecs, final List<Object> parentVals, final List<DataColumnSpec> parentCols,
        final List<PivotColumnData> pivotColumnDatas, final DBSQLDialectParameters dialectParameters) {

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
