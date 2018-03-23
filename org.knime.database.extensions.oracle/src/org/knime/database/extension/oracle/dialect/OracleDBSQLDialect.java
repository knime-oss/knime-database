/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.extension.oracle.dialect;

import java.util.Arrays;
import java.util.stream.Collectors;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.model.DBSchemaObject;

/**
 * {@link DBSQLDialect} for Oracle databases.
 *
 * @author Noemi Balassa, KNIME.com
 */
@SuppressWarnings("boxing")
public class OracleDBSQLDialect extends SQL92DBSQLDialect {
    /**
     * Attribute that indicates the capability to define names for {@code CONSTRAINT} definitions in
     * {@code CREATE TABLE} statements.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME;

    /**
     * Attribute that indicates the capability to drop tables.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_DROP_TABLE
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_DROP_TABLE;

    /**
     * Attribute that indicates the capability of table references being derived tables.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE;

    /**
     * Attribute that indicates {@code CASE} expression capability.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_EXPRESSION_CASE
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_EXPRESSION_CASE;

    /**
     * Attribute that indicates the capability of database random function.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_RANDOM
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_RANDOM;

    /**
     * Attribute that contains the keyword between the table/view name or derived table and the correlation name in
     * table reference expressions.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD
     */
    public static final Attribute<String> ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of this} {@link DBSQLDialect}.
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(SQL92DBSQLDialect.ATTRIBUTES);
        // Capabilities
        builder.setGroup(SQL92DBSQLDialect.ATTRIBUTE_GROUP_CAPABILITIES);
        ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME = builder.add(Accessibility.READ_ONLY,
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME, true);
        ATTRIBUTE_CAPABILITY_DROP_TABLE =
            builder.add(Accessibility.HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DROP_TABLE, true);
        ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE = builder.add(Accessibility.READ_ONLY,
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE, true);
        ATTRIBUTE_CAPABILITY_EXPRESSION_CASE =
            builder.add(Accessibility.READ_ONLY, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE, true);
        ATTRIBUTE_CAPABILITY_RANDOM =
                builder.add(Accessibility.READ_ONLY, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_RANDOM, true);
        // Etc.
        builder.setGroup(null);
        ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD =
            builder.add(Accessibility.EDITABLE, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD, "");
        ATTRIBUTES = builder.build();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return "Oracle SQL dialect";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "oracle";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supports(final DBType databaseType) {
        return databaseType.getName().startsWith("oracle");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AttributeCollection getAttributes() {
        return ATTRIBUTES;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql,
        final DBSQLDialectParameters dialectParameters) {
        return new SQLQuery[]{new SQLQuery(
            "CREATE TABLE " + createFullName(schemaObject, dialectParameters) + " AS (" + sql.getQuery() + ')')};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] createMergeStatement(final DBSchemaObject schemaObject, final String[] setColumns,
        final String[] whereColumns, final DBSQLDialectParameters dialectParameters) {

        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        final StringBuilder query = new StringBuilder("MERGE INTO ")
            .append(createFullName(schemaObject, dialectParameters)).append(" d USING ( SELECT ")
            .append(Arrays.stream(columns).map(column -> "? " + delimit(column, dialectParameters))
                .collect(Collectors.joining(",")))
            .append(" FROM dual) t ON (")
            .append(Arrays.stream(whereColumns).map(column -> delimit(column, dialectParameters))
                .map(column -> "d." + column + "= t." + column).collect(Collectors.joining(" AND ")))
            .append(") WHEN MATCHED THEN UPDATE SET ")
            .append(Arrays.stream(setColumns).map(column -> delimit(column, dialectParameters))
                .map(column -> "d." + column + "= t." + column).collect(Collectors.joining(",")))
            .append("WHEN NOT MATCHED THEN INSERT (")
            .append(Arrays.stream(columns).map(column -> delimit(column, dialectParameters))
                .collect(Collectors.joining(",")))
            .append(") VALUES (").append(Arrays.stream(columns).map(column -> "t." + delimit(column, dialectParameters))
                .collect(Collectors.joining(",")))
            .append(")");
        return new SQLQuery[]{new SQLQuery(query.toString())};

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade,
        final DBSQLDialectParameters dialectParameters) {
        final StringBuilder statement =
            new StringBuilder("DROP TABLE ").append(createFullName(schemaObject, dialectParameters));
        if (cascade) {
            statement.append(" CASCADE CONSTRAINTS");
        }
        return new SQLQuery(statement.toString());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery limitRows(final SQLQuery query, final long count,
        final DBSQLDialectParameters dialectParameters) {
        return new SQLQuery("SELECT * FROM (" + query.getQuery() + ") " + getTempTableName(dialectParameters)
            + " WHERE rownum <= " + count);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery randomRows(final SQLQuery query, final long count,
        final DBSQLDialectParameters dialectParameters) {
        return limitRows(new SQLQuery(query.getQuery() + " ORDER BY dbms_random.value"), count, dialectParameters);
    }

}
