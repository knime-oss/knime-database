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
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.database.SQLQuery;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectFactoryParameters;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.model.DBSchemaObject;

/**
 * {@link DBSQLDialect} for Oracle databases.
 *
 * @author Noemi Balassa
 */
@SuppressWarnings("boxing")
public class OracleDBSQLDialect extends SQL92DBSQLDialect {
    /**
     * {@link DBSQLDialectFactory} that produces {@link OracleDBSQLDialect} instances.
     * 
     * @author Noemi Balassa
     */
    public static class Factory implements DBSQLDialectFactory {
        @Override
        public DBSQLDialect createDialect(final DBSQLDialectFactoryParameters parameters) {
            return new OracleDBSQLDialect(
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
     * Attribute that indicates {@code CASE} expression capability.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_EXPRESSION_CASE
     */
    @SuppressWarnings("hiding")
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_EXPRESSION_CASE;

    /**
     * Attribute that indicates the capability of database random function.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_CAPABILITY_RANDOM
     */
    @SuppressWarnings("hiding")
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_RANDOM;

    /**
     * Attribute that contains the keyword between the table/view name or derived table and the correlation name in
     * table reference expressions.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD;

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
     * The {@linkplain #getDescription() description} of the {@link OracleDBSQLDialect} instances.
     * 
     * @see DBSQLDialectFactory#getDescription()
     * @see OracleDBSQLDialect.Factory#getDescription()
     */
    static final String DESCRIPTION = "Oracle SQL dialect";

    /**
     * The {@linkplain #getName() name} of the {@link OracleDBSQLDialect} instances.
     * 
     * @see DBSQLDialectFactory#getName()
     * @see OracleDBSQLDialect.Factory#getName()
     */
    @SuppressWarnings("hiding")
    static final String NAME = "oracle";

    /**
     * Constructs an {@link OracleDBSQLDialect} object.
     * 
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected OracleDBSQLDialect(final DBSQLDialectParameters dialectParameters) {
        super(dialectParameters);
    }

    @Override
    public String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql) {
        return new SQLQuery[]{
            new SQLQuery("CREATE TABLE " + createFullName(schemaObject) + " AS (" + sql.getQuery() + ')')};
    }

    @Override
    public SQLQuery[] createMergeStatement(final DBSchemaObject schemaObject, final String[] setColumns,
        final String[] whereColumns) {

        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        final StringBuilder query =
            new StringBuilder("MERGE INTO ").append(createFullName(schemaObject)).append(" d USING ( SELECT ")
                .append(Arrays.stream(columns).map(column -> "? " + delimit(column)).collect(Collectors.joining(",")))
                .append(" FROM dual) t ON (")
                .append(Arrays.stream(whereColumns).map(column -> delimit(column))
                    .map(column -> "d." + column + "= t." + column).collect(Collectors.joining(" AND ")))
                .append(") WHEN MATCHED THEN UPDATE SET ")
                .append(Arrays.stream(setColumns).map(column -> delimit(column))
                    .map(column -> "d." + column + "= t." + column).collect(Collectors.joining(",")))
                .append("WHEN NOT MATCHED THEN INSERT (")
                .append(Arrays.stream(columns).map(column -> delimit(column)).collect(Collectors.joining(",")))
                .append(") VALUES (")
                .append(Arrays.stream(columns).map(column -> "t." + delimit(column)).collect(Collectors.joining(",")))
                .append(")");
        return new SQLQuery[]{new SQLQuery(query.toString())};

    }

    @Override
    public SQLQuery getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade) {
        final StringBuilder statement = new StringBuilder("DROP TABLE ").append(createFullName(schemaObject));
        if (cascade) {
            statement.append(" CASCADE CONSTRAINTS");
        }
        return new SQLQuery(statement.toString());
    }

    @Override
    public SQLQuery limitRows(final SQLQuery query, final long count) {
        return new SQLQuery(
            "SELECT * FROM (" + query.getQuery() + ") " + getTempTableName() + " WHERE rownum <= " + count);
    }

    @Override
    public SQLQuery randomRows(final SQLQuery query, final long count) {
        return limitRows(new SQLQuery(query.getQuery() + " ORDER BY dbms_random.value"), count);
    }

}
