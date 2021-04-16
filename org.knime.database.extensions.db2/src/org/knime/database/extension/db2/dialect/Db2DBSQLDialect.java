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

package org.knime.database.extension.db2.dialect;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.database.SQLCommand;
import org.knime.database.SQLQuery;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectFactoryParameters;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.extension.db2.agent.Db2DBSampling;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.DBTable;

/**
 * {@link DBSQLDialect} for DB2 databases.
 *
 * @author Noemi Balassa
 */
public class Db2DBSQLDialect extends SQL92DBSQLDialect {
    /**
     * {@link DBSQLDialectFactory} that produces {@link Db2DBSQLDialect} instances.
     *
     * @author Noemi Balassa
     */
    public static class Factory implements DBSQLDialectFactory {
        @Override
        public DBSQLDialect createDialect(final DBSQLDialectFactoryParameters parameters) {
            return new Db2DBSQLDialect(this,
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
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME
     */
    @SuppressWarnings("hiding")
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME;

    /**
     * Attribute that indicates the capability to drop tables.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_DROP_TABLE
     */
    @SuppressWarnings("hiding")
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_DROP_TABLE;

    /**
     * Attribute that indicates the capability of table references being derived tables.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE
     */
    @SuppressWarnings("hiding")
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE;

    /**
     * Attribute that indicates the capability to insert into a table via a select statement.
     * @see #createInsertAsSelectStatement(DBSchemaObject, SQLQuery, String...)
     */
    @SuppressWarnings("hiding")
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT;

    /**
     * Attribute that indicates {@code CASE} expression capability.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_EXPRESSION_CASE
     */
    @SuppressWarnings("hiding")
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_EXPRESSION_CASE;

    /**
     * Attribute that indicates the capability to use MINUS operation.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_MINUS_OPERATION
     */
    @SuppressWarnings("hiding")
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_MINUS_OPERATION;

    /**
     * Attribute that contains the literal syntax for the {@code IF NOT EXISTS} condition for {@code CREATE TABLE}
     * statements. {@linkplain String#isEmpty() Empty} if the condition is not supported.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS;

    /**
     * Attribute that contains the literal keyword or keyword for {@code CREATE [ ( GLOBAL | LOCAL ) TEMPORARY ] TABLE}
     * statements.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY;

    /**
     * Attribute that contains the keyword between the two queries in case of minus operation.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD
     *
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD;

    /**
     * The {@link AttributeCollection} of this {@link DBSQLDialect}.
     *
     * @see Factory#getAttributes()
     */
    @SuppressWarnings("hiding")
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(SQL92DBSQLDialect.ATTRIBUTES);
        // Capabilities
        builder.setGroup(SQL92DBSQLDialect.ATTRIBUTE_GROUP_CAPABILITIES);

        ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME, true);

        ATTRIBUTE_CAPABILITY_DROP_TABLE = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DROP_TABLE, true);

        ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE, true);

        ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT, true);

        ATTRIBUTE_CAPABILITY_EXPRESSION_CASE = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE, true);

        ATTRIBUTE_CAPABILITY_MINUS_OPERATION = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_MINUS_OPERATION, true);

        // Etc.
        ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS);

        ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY, "DECLARE GLOBAL TEMPORARY");

        ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD = builder.add(Accessibility.HIDDEN,
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD, "MINUS");

        ATTRIBUTES = builder.build();
    }

    /**
     * The {@linkplain #getId() ID} of the {@link Db2DBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getId()
     * @see Db2DBSQLDialect.Factory#getId()
     */
    @SuppressWarnings("hiding")
    public static final String ID = "db2";

    /**
     * The {@linkplain #getDescription() description} of the {@link Db2DBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getDescription()
     * @see Db2DBSQLDialect.Factory#getDescription()
     */
    static final String DESCRIPTION = "IBM Db2";

    /**
     * The {@linkplain #getName() name} of the {@link Db2DBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getName()
     * @see Db2DBSQLDialect.Factory#getName()
     */
    static final String NAME = "IBM Db2";

    /**
     * Constructs an {@link Db2DBSQLDialect} object.
     *
     * @param factory the factory that produces the instance.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected Db2DBSQLDialect(final DBSQLDialectFactory factory, final DBSQLDialectParameters dialectParameters) {
        super(factory, dialectParameters);
    }

    @Override
    protected void appendTableDefinitionStart(final StringBuilder statement, final CreateTableParameters parameters) {
        final DBSchemaObject schemaObject = parameters.getTableName();
        final String tableName;
        if (parameters.isTemporary()) {
            final String temporary =
                getDialectParameters().getAttributeValues().get(ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY);
            if (!temporary.isEmpty()) {
                statement.append(temporary).append(' ');
            }
            tableName = enrichTempTableName(schemaObject.getName());
        } else {
            statement.append("CREATE ");
            tableName = schemaObject.getName();
        }
        statement.append("TABLE ");
        statement.append(createFullName(schemaObject.getCatalogName(), schemaObject.getSchemaName(), tableName));
    }

    @Override
    protected void appendColumnDefinitions(final StringBuilder statement, final CreateTableParameters parameters) {

        final Set<String> constrainedColumns = Stream.of(parameters.getUniqueConstraints())
            .flatMap(c -> c.getColumns().stream()).map(DBColumn::getName).collect(Collectors.toSet());

        boolean separate = false;
        for (final DBColumn column : parameters.getColumns()) {
            if (separate) {
                statement.append(", ");
            } else {
                separate = true;
            }
            statement.append(delimit(column.getName())).append(' ').append(column.getType());
            // Append the "NOT NULL" modifier for columns used in unique constraints.
            // https://www.ibm.com/support/knowledgecenter/en/SSEPEK_10.0.0/codes/src/tpc/n542.html
            if (column.isNotNull() || constrainedColumns.contains(column.getName())) {
                statement.append(" NOT NULL");
            }
        }
    }

    @Override
    public SQLCommand[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql) {
        final String fullSchemaObjectName = createFullName(schemaObject);
        return new SQLCommand[]{
            new SQLCommand("CREATE TABLE " + fullSchemaObjectName + " AS (" + sql.getQuery() + "\n) WITH NO DATA"),
            new SQLCommand("INSERT INTO " + fullSchemaObjectName + " (" + sql.getQuery() + "\n)")};
    }

    @Override
    public SQLCommand getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade) {
        // Db2 does not support the cascade option.
        return super.getDropTableStatement(schemaObject, false);
    }

    @Override
    public SQLCommand createRenameCommand(final DBTable sourceTable, final DBTable targetTable) {
        return new SQLCommand("RENAME TABLE " + createFullName(sourceTable) + " TO "
                + createFullName(targetTable));
    }

    @Deprecated
    @Override
    public SQLCommand createRenameCommand(final String schema, final String sourceTableName,
        final String targetTableName) {
        return new SQLCommand("RENAME TABLE " + createFullName(schema, sourceTableName) + " TO "
            + createFullName(schema, targetTableName));
    }

    @Override
    public SQLQuery createLimitQuery(final SQLQuery query, final long count) {
        final String queryString = Db2DBSampling.appendBracketsForLimitedQuery(query.getQuery());
        return new SQLQuery(queryString + " FETCH FIRST " + count + " ROWS ONLY");
    }

    @Override
    public SQLQuery createLimitQueryWithOffset(final SQLQuery query, final long offset, final long count) {
        return new SQLQuery(asTable(selectAll().getPart() + "FROM (" + query.getQuery() + "\n)", getTempTableName())
            + " LIMIT " + count + " OFFSET " + offset);
    }
}
