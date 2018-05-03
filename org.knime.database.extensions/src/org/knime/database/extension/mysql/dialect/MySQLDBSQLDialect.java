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

package org.knime.database.extension.mysql.dialect;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
 * {@link DBSQLDialect} for MySQL databases.
 *
 * @author Noemi Balassa
 */
public class MySQLDBSQLDialect extends SQL92DBSQLDialect {
    /**
     * {@link DBSQLDialectFactory} that produces {@link MySQLDBSQLDialect} instances.
     * 
     * @author Noemi Balassa
     */
    public static class Factory implements DBSQLDialectFactory {
        @Override
        public DBSQLDialect createDialect(final DBSQLDialectFactoryParameters parameters) {
            return new MySQLDBSQLDialect(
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
     * Attribute that contains the literal syntax for the {@code IF NOT EXISTS} condition for {@code CREATE TABLE}
     * statements. {@linkplain String#isEmpty() Empty} if the condition is not supported.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS;

    /**
     * Attribute that contains the literal keyword or keyword for {@code CREATE [ { GLOBAL | LOCAL } TEMPORARY ] TABLE}
     * statements.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY;

    /**
     * Attribute that contains the closing identifier delimiter, e.g.&nbsp;{@code "} or {@code ]}.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING;

    /**
     * Attribute that contains the opening identifier delimiter, e.g.&nbsp;{@code "} or {@code [}.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING;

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
        ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS = builder.add(Accessibility.EDITABLE,
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS, "IF NOT EXISTS");
        ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY =
            builder.add(Accessibility.EDITABLE, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY, "TEMPORARY");
        ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING =
            builder.add(Accessibility.EDITABLE, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING, "`");
        ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING =
            builder.add(Accessibility.EDITABLE, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING, "`");
        ATTRIBUTES = builder.build();
    }

    /**
     * The {@linkplain #getDescription() description} of the {@link MySQLDBSQLDialect} instances.
     * 
     * @see DBSQLDialectFactory#getDescription()
     * @see MySQLDBSQLDialect.Factory#getDescription()
     */
    static final String DESCRIPTION = "MySQL SQL dialect";

    /**
     * The {@linkplain #getName() name} of the {@link MySQLDBSQLDialect} instances.
     * 
     * @see DBSQLDialectFactory#getName()
     * @see MySQLDBSQLDialect.Factory#getName()
     */
    @SuppressWarnings("hiding")
    static final String NAME = "mysql";

    /**
     * Constructs a {@link MySQLDBSQLDialect} object.
     * 
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected MySQLDBSQLDialect(final DBSQLDialectParameters dialectParameters) {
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

    // pattern that matches all(?) SQL queries for which we must NOT append a LIMIT without wrapping the query first
    private static final Pattern PATTERN_UNSAVE_LIMIT = Pattern
        .compile("(?i)(?:LIMIT\\s+\\d+|PROCEDURE\\s+\\S+|INTO\\s+\\S+|FOR\\s+UPDATE|LOCK\\s+IN\\s+SHARE\\s+MODE)");

    @Override
    public SQLQuery limitRows(final SQLQuery query, final long count) {
        final String sql = query.getQuery();
        final Matcher m = PATTERN_UNSAVE_LIMIT.matcher(sql);
        return m.find() ? super.limitRows(query, count) : new SQLQuery(sql + " LIMIT 0");
    }

    @Override
    public SQLQuery randomRows(final SQLQuery query, final long count) {
        return new SQLQuery(
            "SELECT * FROM (" + query.getQuery() + ") " + getTempTableName() + " ORDER BY RAND() LIMIT " + count);
    }

}
