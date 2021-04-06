/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.dialect.impl;

import static org.knime.database.attribute.AttributeCollection.Accessibility.EDITABLE;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.util.Pair;
import org.knime.database.SQLCommand;
import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.attribute.AttributeGroup;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBJoinFromClauseParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectFactoryParameters;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.DBSortItem;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.dialect.SortOrder;
import org.knime.database.dialect.groupby.GroupByParameters;
import org.knime.database.dialect.impl.pivot.PivotColumnData;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.model.DBCatalogObject;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBColumnContainer;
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
     * {@link DBSQLDialectFactory} that produces {@link SQL92DBSQLDialect} instances.
     *
     * @author Noemi Balassa
     */
    public static class Factory implements DBSQLDialectFactory {
        @Override
        public DBSQLDialect createDialect(final DBSQLDialectFactoryParameters parameters) {
            return new SQL92DBSQLDialect(this,
                new DBSQLDialectParameters(Objects.requireNonNull(parameters, "parameters").getSessionReference()));
        }

        @Override
        public AttributeCollection getAttributes() {
            return ATTRIBUTES;
        }

        @Override
        public String getDescription() {
            return DESCRIPTION;
        }

        @Override
        public String getId() {
            return ID;
        }

        @Override
        public String getName() {
            return NAME;
        }
    }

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
     *
     * @see #forMetadataOnly(SQLQuery)
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE;

    /**
     * Attribute that indicates the capability to insert into a table via a select statement.
     *
     * @see #createInsertAsSelectStatement(DBSchemaObject, SQLQuery, String...)
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT;

    /**
     * Attribute that indicates {@code CASE} expression capability.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_EXPRESSION_CASE;

    /**
     * Attribute that indicates the capability to use MINUS operation.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_MINUS_OPERATION;

    /**
     * Attribute that indicates the capability to support multiple catalogues e.g. databases within the same statement.
     * @since 4.4
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_MULTI_DBS;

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
     * Attribute that contains the literal keyword or keyword for {@code CREATE [ ( GLOBAL | LOCAL ) TEMPORARY ] TABLE}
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
     * Attribute that specifies if the identifier delimiting should be done only for identifier with spaces.
     */
    public static final Attribute<Boolean> ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES;

    /**
     * Attribute that contains the replacement for non-word identifier characters.
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT;

    /**
     * Attribute that indicates to replace non-word characters in identifiers.
     */
    public static final Attribute<Boolean> ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS;

    /**
     * Attribute that contains the keyword between the table/view name or derived table and the correlation name in
     * table reference expressions.
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD;

    /**
     * Attribute that contains the keyword between the two queries in case of minus operation.
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD;

    /**
     * The {@link AttributeCollection} of this {@link DBSQLDialect}.
     *
     * @see Factory#getAttributes()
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
        ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT =
            builder.add(Accessibility.EDITABLE, "knime.db.dialect.sql.insert_into_table_with_select", false,
                "Insert into table from query", "Whether insertion into a table via a select statement is supported "
                    + "e.g. INSERT INTO T1 (C1) (SELECT C1 FROM T2 )");
        ATTRIBUTE_CAPABILITY_EXPRESSION_CASE =
            builder.add(Accessibility.EDITABLE, "knime.db.dialect.sql.capability.expression.case", false,
                "CASE expressions", "Whether CASE expressions are allowed in generated statements.");
        ATTRIBUTE_CAPABILITY_MINUS_OPERATION =
            builder.add(Accessibility.HIDDEN, "knime.db.dialect.sql.capability.operation.minus", false,
                "Minus operation", "Whether MINUS set operations are supported or not.");
        ATTRIBUTE_CAPABILITY_MULTI_DBS =
                builder.add(Accessibility.EDITABLE, "knime.db.dialect.sql.capability.multi.dbs", false,
                    "Support multiple databases", "Whether multiple databases are supported in a single statement.");

        // Syntax
        builder.setGroup("knime.db.dialect.syntax", "Dialect syntax");
        ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING = builder.add(Accessibility.EDITABLE,
            "knime.db.dialect.sql.delimiter.identifier.closing", "\"", "Identifier delimiter (closing)", null);
        ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING = builder.add(Accessibility.EDITABLE,
            "knime.db.dialect.sql.delimiter.identifier.opening", "\"", "Identifier delimiter (opening)", null);
        ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES = builder.add(Accessibility.EDITABLE,
            "knime.db.dialect.sql.identifier.delimiting.onlyspaces", false, "Delimit only identifier with spaces",
            "If selected only identifiers e.g. columns or table names with spaces are delimited.");
        ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT =
            builder.add(EDITABLE, "knime.db.dialect.sql.identifier.replace.character.non_word.replacement", "",
                "Identifier non-word character replacement",
                "The replacement for non-word characters in identifiers when their replacement is enabled."
                    + " An empty value results in the removal of non-word characters.");
        ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS =
            builder.add(EDITABLE, "knime.db.dialect.sql.identifier.replace.character.non_word.enabled", false,
                "Replace non-word characters in identifiers",
                "Whether to replace non-word characters in identifiers, e.g. table or column names. Non-word characters"
                    + " include all characters other than alphanumeric characters (a-z, A-Z, 0-9) and underscore (_).");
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
        ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD =
            builder.add(Accessibility.HIDDEN, "knime.db.dialect.sql.minus_operator.keyword", "",
                "Minues operator keyword", "The keyword between two quries in case of minus operation");
        ATTRIBUTES = builder.build();
    }

    /**
     * The {@linkplain #getId() ID} of the {@link SQL92DBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getId()
     * @see SQL92DBSQLDialect.Factory#getId()
     */
    public static final String ID = "sql92";

    /**
     * The {@linkplain #getDescription() description} of the {@link SQL92DBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getDescription()
     * @see SQL92DBSQLDialect.Factory#getDescription()
     */
    static final String DESCRIPTION = "SQL-92";

    /**
     * The {@linkplain #getName() name} of the {@link SQL92DBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getName()
     * @see SQL92DBSQLDialect.Factory#getName()
     */
    static final String NAME = "SQL-92";

    /**
     * Pattern for matching any identifier that does not contains any spaces.
     */
    protected static final Pattern IDENTIFIER_WIHTOUT_SPACES = Pattern.compile("^[\\w\\d]+$");

    private final DBSQLDialectFactory m_factory;

    /**
     * The parameters that control statement creation.
     * <p>
     * <strong>DO NOT</strong> use this field directly. Call {@link #getDialectParameters()}.
     * </p>
     */
    private final DBSQLDialectParameters m_parameters;

    /**
     * Constructs a {@link SQL92DBSQLDialect} object.
     *
     * @param factory the factory that produces the instance.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected SQL92DBSQLDialect(final DBSQLDialectFactory factory, final DBSQLDialectParameters dialectParameters) {
        m_factory = Objects.requireNonNull(factory, "factory");
        m_parameters = Objects.requireNonNull(dialectParameters, "dialectParameters");
    }

    @Deprecated
    @Override
    public String createFullName(final DBSchemaObject schemaObject) {
        return createFullName(schemaObject.getSchemaName(), schemaObject.getName());
    }

    @Override
    public String createFullName(final DBCatalogObject catalogObject) {
        return createFullName(Objects.requireNonNull(catalogObject, "catalogObject").getCatalogName(),
            catalogObject.getSchemaName(), catalogObject.getName());
    }

    @Deprecated
    @Override
    public String createFullName(final String schema, final String name) {
        return createFullName(null, schema, name);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createFullName(final String catalog, final String schema, final String name) {
        if (StringUtils.isBlank(Objects.requireNonNull(name, "name"))) {
            throw new IllegalArgumentException("name must not be " + (name.isEmpty() ? "empty." : "whitespace only."));
        }
        final StringBuilder buf = new StringBuilder();
        if (StringUtils.isNotBlank(catalog)) {
            buf.append(delimit(catalog));
            buf.append('.');
        }
        if (StringUtils.isNotBlank(schema)) {
            buf.append(delimit(schema));
            buf.append('.');
        }
        buf.append(delimit(name));
        return buf.toString();
    }

    @Override
    public DataDefinitionLanguage dataDefinition() {
        return this;
    }

    @Override
    public DataManipulationLanguage dataManipulation() {
        return this;
    }

    @Override
    public String getDescription() {
        return m_factory.getDescription();
    }

    @Override
    public String getId() {
        return m_factory.getId();
    }

    @Override
    public String getName() {
        return m_factory.getName();
    }

    // Utility

    @Override
    public String asColumn(final String expression, final String columnName) {
        if (StringUtils.isBlank(Objects.requireNonNull(expression, "expression"))) {
            throw new IllegalArgumentException(
                "expression must not be " + (expression.isEmpty() ? "empty." : "whitespace only."));
        }
        if (StringUtils.isBlank(Objects.requireNonNull(columnName, "columnName"))) {
            throw new IllegalArgumentException(
                "columnName must not be " + (columnName.isEmpty() ? "empty." : "whitespace only."));
        }
        return expression + " AS " + delimit(columnName);
    }

    private StringBuilder asColumn(final StringBuilder buffer, final String columnName) {
        return buffer.append(" AS ").append(delimit(columnName));
    }

    @Override
    public String asTable(final String expression, final String correlationName) {
        if (StringUtils.isBlank(Objects.requireNonNull(expression, "expression"))) {
            throw new IllegalArgumentException(
                "expression must not be " + (expression.isEmpty() ? "empty." : "whitespace only."));
        }
        if (StringUtils.isBlank(Objects.requireNonNull(correlationName, "correlationName"))) {
            throw new IllegalArgumentException(
                "correlationName must not be " + (correlationName.isEmpty() ? "empty." : "whitespace only."));
        }
        final String keyword =
            getDialectParameters().getAttributeValues().get(ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD);
        final int keywordLength = keyword.length();
        final StringBuilder buffer = new StringBuilder(
            expression.length() + (keywordLength > 0 ? keywordLength + 2 : 1) + correlationName.length())
                .append(expression);
        return asTable(buffer, keyword, correlationName).toString();
    }

    private StringBuilder asTable(final StringBuilder buffer, final String asKeyword, final String correlationName) {
        final String keyword = asKeyword == null
            ? getDialectParameters().getAttributeValues().get(ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD) : asKeyword;
        if (!keyword.isEmpty()) {
            buffer.append(' ').append(keyword);
        }
        return buffer.append(' ').append(delimit(correlationName));
    }

    @Override
    public String delimit(final String identifier) {
        Objects.requireNonNull(identifier, "identifier");
        final DBSQLDialectParameters parameters = getDialectParameters();
        String result = identifier;
        final AttributeValueRepository attributeValues = parameters.getAttributeValues();
        if (attributeValues.get(ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS)) {
            result = result.replaceAll("\\W",
                attributeValues.get(ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT));
        }
        if (parameters.isIdentifierDelimitingEnabled()
            && (!parameters.isDelimitIdentifierWithSpacesOnly() || identifierContainsSpaces(result))) {
            result = parameters.getOpeningDelimiter() + result + parameters.getClosingDelimiter();
        }
        return result;
    }

    /**
     * Helper method that checks if the given identifier contains spaces.
     *
     * @param identifier the identifier to check
     * @return {@code true} if the identifier contains a space other wise {@code false}
     */
    private static boolean identifierContainsSpaces(final String identifier) {
        return !IDENTIFIER_WIHTOUT_SPACES.matcher(identifier).matches();
    }

    @Override
    public String getUnqualifiedColumnName(final String columnName) {
        Objects.requireNonNull(columnName, "columnName");
        return columnName;
    }

    @Override
    public String columnAs(final DBTable table, final String column, final String expression) {
        return createFullName(table) + "." + delimit(column) + " AS " + delimit(expression);

    }

    @Override
    public String enrichTempTableName(final String tempTable) {
        return tempTable;
    }

    @Override
    public String getTempTableName() {
        return "tempTable_" + ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);
    }

    // DDL

    @Override
    public SQLCommand[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql) {
        // Not part of the standard.
        throw new UnsupportedOperationException("CREATE TABLE AS SELECT is not part of the SQL-92 syntax.");
    }

    @Override
    public SQLCommand getCreateTableStatement(final CreateTableParameters parameters) {
        final StringBuilder builder = new StringBuilder();
        appendTableDefinitionStart(builder, parameters);
        builder.append(" (");
        appendColumnDefinitions(builder, parameters);
        if (parameters.getUniqueConstraints().length > 0) {
            builder.append(", ");
            appendConstraintDefinitions(builder, parameters);
        }
        builder.append(')');
        if (!StringUtils.isBlank(parameters.getAdditionalSQLStatement())) {
            builder.append(" ").append(parameters.getAdditionalSQLStatement());
        }
        return new SQLCommand(builder.toString());
    }

    @Deprecated
    @Override
    public SQLCommand getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade) {
        return getDropTableStatement(new DefaultDBColumnContainer(schemaObject), cascade);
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
    public SQLCommand getDropTableStatement(final DBCatalogObject catalogObject, final boolean cascade) {
        // Not supported at entry level.
        if (!getDialectParameters().getAttributeValues().get(ATTRIBUTE_CAPABILITY_DROP_TABLE)) {
            throw new UnsupportedOperationException("DROP TABLE is not part of the language.");
        }
        final StringBuilder statement = new StringBuilder("DROP TABLE ").append(createFullName(catalogObject));
        if (cascade) {
            statement.append(" CASCADE");
        }
        return new SQLCommand(statement.toString());
    }

    @Deprecated
    @Override
    public SQLCommand[] getReplaceTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql) {
        return getReplaceTableAsSelectStatement(new DefaultDBColumnContainer(schemaObject), sql);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>11.3 &lt;table definition&gt;</li>
     * </ul>
     */
    @Override
    public SQLCommand[] getReplaceTableAsSelectStatement(final DBCatalogObject schemaObject, final SQLQuery sql) {
        final SQLCommand[] createTableAsSelectStatements = getCreateTableAsSelectStatement(schemaObject, sql);
        final int createTableAsSelectStatementCount = createTableAsSelectStatements.length;
        final SQLCommand[] result = new SQLCommand[createTableAsSelectStatementCount + 1];
        result[0] = getDropTableStatement(schemaObject, true);
        System.arraycopy(createTableAsSelectStatements, 0, result, 1, createTableAsSelectStatementCount);
        return result;
    }

    /**
     * Appends the start of a table definition to the statement.
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992)
     * </p>
     * <ul>
     * <li>11.3 &lt;table definition&gt;</li>
     * </ul>
     *
     * @param statement the {@link StringBuilder} containing the statement to append to.
     * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
     */
    protected void appendTableDefinitionStart(final StringBuilder statement, final CreateTableParameters parameters) {
        statement.append("CREATE ");
        final DBSchemaObject schemaObject = parameters.getTableName();
        final String tableName;
        if (parameters.isTemporary()) {
            // Temporary table not supported below full level.
            final String temporary =
                getDialectParameters().getAttributeValues().get(ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY);
            if (!temporary.isEmpty()) {
                statement.append(temporary).append(' ');
            }
            tableName = enrichTempTableName(schemaObject.getName());
        } else {
            tableName = schemaObject.getName();
        }
        statement.append("TABLE ");
        if (parameters.isIfNotExists()) {
            final String ifNotExists =
                getDialectParameters().getAttributeValues().get(ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS);
            if (StringUtils.isNotBlank(ifNotExists)) {
                statement.append(ifNotExists).append(' ');
            }
        }
        statement.append(createFullName(schemaObject.getSchemaName(), tableName));
    }

    /**
     * Appends the column definitions to a table definition statement.
     *
     * @param statement the {@link StringBuilder} containing the statement to append to.
     * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
     */
    protected void appendColumnDefinitions(final StringBuilder statement, final CreateTableParameters parameters) {
        boolean separate = false;
        for (final DBColumn column : parameters.getColumns()) {
            if (separate) {
                statement.append(", ");
            } else {
                separate = true;
            }
            statement.append(delimit(column.getName())).append(' ').append(column.getType());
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
     */
    protected void appendConstraintDefinitions(final StringBuilder statement, final CreateTableParameters parameters) {
        boolean separateConstraints = false;
        for (DBUniqueConstraint key : parameters.getUniqueConstraints()) {
            if (separateConstraints) {
                statement.append(", ");
            } else {
                separateConstraints = true;
            }
            // Constraint name can not be defined in Entry SQL.
            if (getDialectParameters().getAttributeValues()
                .get(ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME)) {
                statement.append("CONSTRAINT ").append(delimit(key.getName())).append(' ');
            }
            statement.append(key.isPrimaryKey() ? "PRIMARY KEY" : "UNIQUE").append(" (");
            boolean separateColumns = false;
            for (final DBColumn column : key.getColumns()) {
                if (separateColumns) {
                    statement.append(", ");
                } else {
                    separateColumns = true;
                }
                statement.append(delimit(column.getName()));
            }
            statement.append(')');
        }
    }

    // DML

    @Deprecated
    @Override
    public SQLCommand createDeleteStatement(final DBSchemaObject schemaObject, final String... whereColumns) {
        return createDeleteStatement(new DefaultDBColumnContainer(schemaObject), whereColumns);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Database Language SQL (ISO/IEC 9075:1992) 13.7 &lt;delete statement: searched&gt;
     * </p>
     */
    @Override
    public SQLCommand createDeleteStatement(final DBCatalogObject catalogObject, final String... whereColumns) {
        Objects.requireNonNull(catalogObject, "schemaObject");
        Objects.requireNonNull(whereColumns, "whereColumns");
        // Intermediate (and entry) level SQL says the table in the from clause must not
        // be a table that is identified in a from clause of any search condition subquery.
        // No such constructs are used, so this method applies to all levels.
        final StringBuilder query =
            new StringBuilder("DELETE FROM ").append(createFullName(catalogObject)).append(" WHERE ");
        final String whereColumnString = Arrays.stream(whereColumns)
            .map(columnName -> delimit(columnName).concat(" = ?")).collect(Collectors.joining(" AND "));
        query.append(whereColumnString);
        return new SQLCommand(query.toString());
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
        Objects.requireNonNull(query, "query");
        // Intermediate level limitations: A.1 6)
        // Entry level limitations: A.2 7)
        // Intermediate (and entry) level SQL does not support derived tables as table references.
        if (!getDialectParameters().getAttributeValues().get(ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE)) {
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
        final String columnNames = Arrays.stream(columns).map(this::delimit).collect(Collectors.joining(", "));
        return new SQLQuery(asTable("SELECT DISTINCT " + columnNames + " FROM (" + query.getQuery() + "\n)", "T"));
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
        final String tableName = groupByParameters.getTableName().getName();
        final String query = groupByParameters.getQuery().getQuery();
        final List<String> groupByColumns = groupByParameters.getGroupByColumns();
        final List<Pair<String, DBAggregationFunction>> aggValues = groupByParameters.getAggregationValues();

        final String groupByColumnString = groupByColumns.stream().map(this::delimit).collect(Collectors.joining(", "));

        String countStarColumnString = "";
        if (groupByParameters.isAddCountStar()) {
            countStarColumnString = asColumn("COUNT(*)", groupByParameters.getCountStarColumnName());
        }

        final String aggregationColumns = aggValues.stream()
            .map(p -> createGroupByAggregationColumnName(tableName, p.getFirst(), p.getSecond(), groupByParameters))
            .collect(Collectors.joining(", "));

        final String columns = Stream.of(groupByColumnString, countStarColumnString, aggregationColumns)
            .filter(s -> !s.isEmpty()).collect(Collectors.joining(", "));

        final StringBuilder builder =
            new StringBuilder("SELECT ").append(columns).append(" FROM (").append(query).append("\n)");
        asTable(builder, null, tableName);
        if (!groupByColumns.isEmpty()) {
            builder.append(" GROUP BY ");
            builder.append(groupByColumnString);
        }

        final SQLQuery groupByQuery = new SQLQuery(builder.toString());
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
    public SQLPart selectCount() {
        return new SQLPart("SELECT COUNT(1) ");
    }

    @Override
    public SQLPart getCountFunction() {
        return new SQLPart("COUNT(1) ");
    }

    @Override
    public SQLPart groupBy() {
        return new SQLPart("GROUP BY ");
    }

    @Override
    public SQLPart orderBy(final DBSortItem[] sortItems) {

        final StringBuilder orderByClauseBuilder = new StringBuilder("ORDER BY ");

        for (int i = 0; i < sortItems.length; i++) {
            final DBSortItem item = sortItems[i];
            orderByClauseBuilder.append(delimit(item.getColumnName()));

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
    public SQLPart fromWithJoin(final DBJoinFromClauseParameters joinParameters) {

        final String leftTable = joinParameters.getLeftTable();
        final String rightTable = joinParameters.getRightTable();

        final StringBuilder queryBuilder =
            new StringBuilder("FROM (" + joinParameters.getLeftQuery().getQuery() + "\n) " + leftTable);

        queryBuilder.append(" " + joinParameters.getJoinType().getSql() + " ("
            + joinParameters.getRightQuery().getQuery() + "\n) " + rightTable);

        if (joinParameters.getLeftJoinOnColumns().length > 0) {
            final String joinPart = createJoinPart(joinParameters, leftTable, rightTable);
            queryBuilder.append(" ON " + joinPart);
        }

        return new SQLPart(queryBuilder.toString());
    }

    private String createJoinPart(final DBJoinFromClauseParameters joinParameters, final String delimitedTableLeft,
        final String delimitedTableRight) {

        final String[] delimitedLeftJoinOn = delimitArray(joinParameters.getLeftJoinOnColumns());
        final String[] delimitedRightJoinOn = delimitArray(joinParameters.getRightJoinOnColumns());

        final StringBuilder joinPart = new StringBuilder();

        for (int i = 0; i < delimitedLeftJoinOn.length; i++) {
            joinPart.append(delimitedTableLeft + "." + delimitedLeftJoinOn[i] + "=" + delimitedTableRight + "."
                + delimitedRightJoinOn[i]);
            if (i + 1 < delimitedLeftJoinOn.length) {
                joinPart.append(joinParameters.getJoinOnColumnsConnection());
            }
        }
        return joinPart.toString();
    }

    @Deprecated
    @Override
    public SQLCommand createInsertStatement(final DBSchemaObject table, final String... columnNames) {
        return createInsertStatement(new DefaultDBTable(table.getName(), table.getSchemaName()), columnNames);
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
    public SQLCommand createInsertStatement(final DBTable table, final String... columnNames) {
        // Intermediate level limitations: A.1 55)
        // Entry level limitations: A.2 63)
        // If the data types match, then this implementation requires only entry level support.
        final String wildcards = Arrays.stream(columnNames).map(v -> "?").collect(Collectors.joining(",", "(", ")"));
        final String columnNameString = Arrays.stream(columnNames).map(this::delimit).collect(Collectors.joining(", "));
        return new SQLCommand(
            "INSERT INTO " + createFullName(table) + " (" + columnNameString + ") VALUES " + wildcards);
    }

    @Deprecated
    @Override
    public SQLCommand createInsertAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery query,
        final String... columnNames) {
        return createInsertAsSelectStatement(new DefaultDBTable(schemaObject.getName(), schemaObject.getSchemaName()),
            query, columnNames);
    }

    @Override
    public SQLCommand createInsertAsSelectStatement(final DBTable table, final SQLQuery query,
        final String... columnNames) {
        if (!getDialectParameters().getAttributeValues().get(ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT)) {
            throw new UnsupportedOperationException("Insert into table from a query is not supported.");
        }
        final String columnsList = Arrays.stream(columnNames).map(c -> delimit(c)).collect(Collectors.joining(", "));
        final String insert =
            String.format("INSERT INTO %s(%s) (%s)", createFullName(table), columnsList, query.getQuery());
        return new SQLCommand(insert);
    }

    @Override
    public SQLQuery createPivotStatement(final PivotParameters pivotParameters) {
        final SQLQuery query = pivotParameters.getQuery();
        final String queryString = query.getQuery();
        final List<String> groupByColumns = pivotParameters.getGroupByColumns();
        final Map<DataColumnSpec, Set<Object>> pivotElements = pivotParameters.getPivotElements();
        final List<Pair<String, DBAggregationFunction>> aggValues = pivotParameters.getAggregationValues();
        final List<PivotColumnData> pivotColumnData = getPivotDataQueries(pivotElements);
        final String outerSelectStatement;
        final StringBuilder innerStatement;
        final String outerGroupByStatement;
        // This needs could also be the result of the evaluation of conformance with the standard.
        if (getDialectParameters().getAttributeValues().get(ATTRIBUTE_CAPABILITY_EXPRESSION_CASE)) {
            outerSelectStatement = createOuterSelectStatementForCasePivot(groupByColumns);
            innerStatement = createInnerStatementForCasePivot(outerSelectStatement, queryString, pivotColumnData,
                aggValues, pivotParameters);
            outerGroupByStatement = createOuterSelectStatementForCasePivot(groupByColumns);
        } else {
            outerSelectStatement =
                createOuterSelectStatement(queryString, groupByColumns, pivotColumnData, aggValues, pivotParameters);
            innerStatement = createInnerStatement(queryString, groupByColumns, pivotColumnData, aggValues);
            outerGroupByStatement = createOuterGroupByStatement(groupByColumns, pivotColumnData, aggValues);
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
     * @deprecated
     */
    @Deprecated
    @Override
    public SQLQuery createSelectStatement(final String schema, final String name) {
        return new SQLQuery("SELECT * FROM " + createFullName(schema, name));
    }
    @Override
    public SQLQuery createSelectStatement(final DBColumnContainer container) {
        return new SQLQuery("SELECT * FROM " + createFullName(container));
    }

    @Override
    public SQLQuery createLimitQuery(final SQLQuery query, final long count) {
        return new SQLQuery(asTable(selectAll().getPart() + "FROM (" + query.getQuery() + "\n) ", getTempTableName())
            + " LIMIT " + count);
    }

    @Override
    public SQLQuery createLimitQueryWithOffset(final SQLQuery query, final long offset, final long count) {
        if (offset == 0) {
            return createLimitQuery(query, count);
        }
        // Not part of the standard.
        throw new UnsupportedOperationException("OFFSET is not part of the SQL-92 syntax.");
    }

    @Deprecated
    @Override
    public SQLCommand createUpdateStatement(final DBSchemaObject schemaObject, final String[] setColumns,
        final String[] whereColumns) {
        return createUpdateStatement(new DefaultDBTable(schemaObject.getName(), schemaObject.getSchemaName()),
            setColumns, whereColumns);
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
    public SQLCommand createUpdateStatement(final DBTable table, final String[] setColumns,
        final String[] whereColumns) {
        // Intermediate level limitations: A.1 57)
        // Entry level limitations: A.2 65)
        // Because none of the values is a query from the updated table
        // then this implementation requires intermediate level support.
        // If the data types also match, then this implementation requires only entry level support.
        final StringBuilder query = new StringBuilder("UPDATE ").append(createFullName(table)).append(" SET ")
            .append(Arrays.stream(setColumns).map(columnName -> delimit(columnName) + " = ?")
                .collect(Collectors.joining(",")))
            .append(" WHERE ").append(Arrays.stream(whereColumns).map(column -> delimit(column) + " = ?")
                .collect(Collectors.joining(" AND ")));
        return new SQLCommand(query.toString());
    }

    @Deprecated
    @Override
    public SQLCommand[] createMergeStatement(final DBSchemaObject schemaObject, final String[] setColumns,
        final String[] whereColumns) {
        return createMergeStatement(new DefaultDBTable(schemaObject.getName(), schemaObject.getSchemaName()),
            setColumns, whereColumns);
    }

    @Override
    public SQLCommand[] createMergeStatement(final DBTable table, final String[] setColumns,
        final String[] whereColumns) {
        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        return new SQLCommand[]{createUpdateStatement(table, setColumns, whereColumns),
            createInsertStatement(table, columns)};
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
        // Intermediate (and entry) level SQL does not support derived tables as table references.
        // Intermediate level limitations: A.1 6)
        // Entry level limitations: A.2 7) 20)
        if (!getDialectParameters().getAttributeValues().get(ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE)) {
            throw new UnsupportedOperationException("The table reference cannot be a derived table.");
        }
        return new SQLQuery(asTable("SELECT * FROM (" + sql.getQuery() + "\n)", getTempTableName()) + " WHERE 1 = 0");
    }

    @Deprecated
    @Override
    public SQLQuery getTableExistsStatement(final DBSchemaObject schemaObject) {
        return getTableExistsStatement(new DefaultDBTable(schemaObject.getName(), schemaObject.getSchemaName()));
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
    public SQLQuery getTableExistsStatement(final DBTable table) {
        return new SQLQuery("SELECT 0 FROM " + createFullName(table) + " WHERE 1 = 0");
    }

    @Override
    public SQLCommand createRenameCommand(final String schema, final String sourceTableName,
        final String targetTableName) {
        return new SQLCommand("ALTER TABLE " + createFullName(schema, sourceTableName) + " RENAME TO "
            + createFullName(schema, targetTableName));
    }

    /**
     * Gets the session-specific parameters for this dialect.
     *
     * @return the {@link DBSQLDialectParameters} that contains the session-specific parameters for the this
     *         {@link DBSQLDialect}.
     */
    protected DBSQLDialectParameters getDialectParameters() {
        return m_parameters;
    }

    private StringBuilder createInnerStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues) {

        final StringBuilder aggregationValueBuilder = new StringBuilder();
        int idx = 1;
        for (Pair<String, DBAggregationFunction> entry : aggValues) {
            final String columnName = entry.getFirst();
            final String sqlFragment = entry.getSecond().getSQLFragment("A", columnName, this);
            aggregationValueBuilder.append(sqlFragment + " c" + idx + ", ");
            idx++;
        }
        deleteTheLastCommaFromStringBuilder(aggregationValueBuilder);

        final StringBuilder columnsGroupBy = new StringBuilder();
        final StringBuilder columnsGroupByOperator = new StringBuilder();
        final ArrayList<String> columnsGroupByOuterSelection = new ArrayList<>(groupByColumnsList.size());

        idx = 1;
        for (final String columnName : groupByColumnsList) {
            final String quotedColumnName = delimit(columnName);
            columnsGroupBy.append(quotedColumnName + " g" + idx).append(", ");
            columnsGroupByOuterSelection.add("T." + quotedColumnName);
            columnsGroupByOperator.append(quotedColumnName).append(", ");
            idx++;
        }
        deleteTheLastCommaFromStringBuilder(columnsGroupByOperator);

        final StringBuilder innerStatement = new StringBuilder();

        idx = 1;
        for (PivotColumnData pivotData : pivotColumnDatas) {
            innerStatement.append(" LEFT JOIN ");
            innerStatement.append("(SELECT ").append(columnsGroupBy).append(aggregationValueBuilder).append(" FROM (")
                .append(query).append("\n)");
            asTable(innerStatement, null, "A").append(" WHERE ").append(pivotData.getWhereClauseCondition());
            if (columnsGroupByOperator.length() > 0) {
                innerStatement.append(" GROUP BY ").append(columnsGroupByOperator);
            }

            innerStatement.append(')');
            final String identifier = "P_" + idx;
            asTable(innerStatement, null, identifier);
            idx++;
            final StringBuilder onStatement = new StringBuilder();
            for (int i = 1; i < columnsGroupByOuterSelection.size() + 1; i++) {
                if (i != 1) {
                    onStatement.append(" AND ");
                }
                onStatement.append("(").append(columnsGroupByOuterSelection.get(i - 1)).append("=")
                    .append(delimit(identifier)).append(".g").append(i);
                onStatement.append(" OR (").append(columnsGroupByOuterSelection.get(i - 1)).append(" IS NULL AND ")
                    .append(delimit(identifier)).append(".g").append(i).append(" IS NULL)").append(")");
            }
            if (onStatement.length() > 0) {
                innerStatement.append(" ON ").append(onStatement);
            }
        }

        return innerStatement;
    }

    private StringBuilder createInnerStatementForCasePivot(final String outerSelectStatement, final String query,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotParameters pivotParameters) {

        final StringBuilder innerStatementBuilder = new StringBuilder();
        final boolean noGroupByColumns = outerSelectStatement.isEmpty();
        boolean separate = !noGroupByColumns;
        for (final PivotColumnData pivotData : pivotColumnDatas) {
            final StringBuilder caseStatement = new StringBuilder();
            final TriFunction<String, DBAggregationFunction, List<Object>, String> columnNameCreator =
                pivotParameters.getColumnNameCreator();
            for (Pair<String, DBAggregationFunction> entry : aggValues) {
                final String columnName = entry.getFirst();
                final DBAggregationFunction aggMethod = entry.getSecond();
                if (separate) {
                    caseStatement.append(", ");
                } else {
                    separate = true;
                }
                caseStatement.append(aggMethod.getSQLFragment4SubQuery("T",
                    "CASE WHEN " + pivotData.getWhereClauseCondition() + " THEN " + delimit(columnName) + " END",
                    this));
                caseStatement.append(" ");
                caseStatement.append(delimit(columnNameCreator.apply(columnName, aggMethod, pivotData.getValues())));
            }
            innerStatementBuilder.append(caseStatement);
        }

        final boolean noColumns = noGroupByColumns && innerStatementBuilder.length() == 0;
        if (noColumns) {
            asColumn(innerStatementBuilder.append("NULL"), "NULL");
        }
        asTable(innerStatementBuilder.append(" FROM (").append(query).append("\n)"), null, "T");
        if (noColumns) {
            innerStatementBuilder.append(" WHERE 1 = 0");
        }
        return innerStatementBuilder;
    }

    private String createOuterGroupByStatement(final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues) {
        final StringBuilder outerGroupByStatement = new StringBuilder();
        for (String columnName : groupByColumnsList) {
            final String quotedColumnName = "T." + delimit(columnName);
            outerGroupByStatement.append(quotedColumnName).append(", ");
        }
        for (int i = 1; i < pivotColumnDatas.size() + 1; i++) {
            final String identifier = delimit("P_" + i);
            for (int j = 1; j < aggValues.size() + 1; j++) {
                outerGroupByStatement.append(identifier).append(".c").append(j).append(", ");
            }
        }
        deleteTheLastCommaFromStringBuilder(outerGroupByStatement);
        return outerGroupByStatement.toString();
    }

    private String createOuterSelectStatement(final String query, final List<String> groupByColumnsList,
        final List<PivotColumnData> pivotColumnDatas, final List<Pair<String, DBAggregationFunction>> aggValues,
        final PivotParameters pivotParameters) {
        final String groupbyColumns =
            groupByColumnsList.stream().map(columnName -> "T." + delimit(columnName)).collect(Collectors.joining(", "));
        final StringBuilder outerSelectStatement = new StringBuilder(groupbyColumns);
        final TriFunction<String, DBAggregationFunction, List<Object>, String> columnNameCreator =
            pivotParameters.getColumnNameCreator();
        int idx = 1;
        boolean separate = !groupbyColumns.isEmpty();
        for (PivotColumnData pivotColumnData : pivotColumnDatas) {
            final String identifier = delimit("P_" + idx);
            int j = 1;
            for (Pair<String, DBAggregationFunction> pair : aggValues) {
                if (separate) {
                    outerSelectStatement.append(", ");
                } else {
                    separate = true;
                }
                final String pivotColName =
                    columnNameCreator.apply(pair.getFirst(), pair.getSecond(), pivotColumnData.getValues());
                final String columnIdentifier = identifier + ".c" + j;
                outerSelectStatement.append(columnIdentifier).append(" ").append(delimit(pivotColName));
                j++;
            }
            idx++;
        }

        final boolean noColumns = outerSelectStatement.length() == 0;
        if (noColumns) {
            asColumn(outerSelectStatement.append("NULL"), "NULL");
        }
        asTable(outerSelectStatement.append(" FROM (").append(query).append("\n)"), null, "T");
        if (noColumns) {
            outerSelectStatement.append(" WHERE 1 = 0");
        }
        return outerSelectStatement.toString();
    }

    private String createOuterSelectStatementForCasePivot(final List<String> groupByColumnsList) {
        final String delimitedQualifierPrefix = delimit("T") + '.';
        final String outerSelectStatement = groupByColumnsList.stream()
            .map(columnName -> delimitedQualifierPrefix.concat(delimit(columnName))).collect(Collectors.joining(", "));
        return outerSelectStatement;
    }

    /**
     * Deletes the last comma if any from the given parameter.
     *
     * @param outerSelectStatement the statements from which to delete the trailing comma.
     */
    protected void deleteTheLastCommaFromStringBuilder(final StringBuilder outerSelectStatement) {
        final int newLength = outerSelectStatement.length() - 2;
        if (newLength > 0) {
            outerSelectStatement.setLength(newLength);
        }
    }

    /**
     * Assembles the data for pivot queries.
     *
     * @param pivotElements Columns and corresponding elements used as pivot
     * @return a list of {@link PivotColumnData} objects that contain all combinations of values in pivot columns
     */
    protected List<PivotColumnData> getPivotDataQueries(final Map<DataColumnSpec, Set<Object>> pivotElements) {
        final List<DataColumnSpec> columnSpecs = new LinkedList<>(pivotElements.keySet());
        final List<PivotColumnData> pivotColumnDatas = new LinkedList<>();
        getPivotColumnData(pivotElements, columnSpecs, null, null, pivotColumnDatas);
        return pivotColumnDatas;
    }

    private String createGroupByAggregationColumnName(final String tableName, final String origName,
        final DBAggregationFunction function, final GroupByParameters groupByParameters) {
        return asColumn(function.getSQLFragment(tableName, origName, this),
            groupByParameters.getColumnNameCreator().apply(origName, function));
    }

    /**
     * Delimits identifiers if delimiting is enabled.
     *
     * @param identifiers the identifiers to delimit
     * @return if delimiting is enabled then the delimited identifiers, otherwise the identifiers without any change.
     */
    private String[] delimitArray(final String[] array) {
        return Arrays.stream(array).map(s -> delimit(s)).toArray(String[]::new);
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
                pivotColumnDatas.add(new PivotColumnData(this, myCols, myVals));
            }
        }
    }

    private static StringBuilder getResultStatement(final String outerSelectStatement,
        final StringBuilder innerStatement, final String outerGroupByStatement) {
        final StringBuilder result = new StringBuilder();
        result.append(" SELECT ").append(outerSelectStatement).append(innerStatement);
        if (!outerGroupByStatement.isEmpty()) {
            result.append(" GROUP BY ").append(outerGroupByStatement);
        }
        return result;
    }

}
