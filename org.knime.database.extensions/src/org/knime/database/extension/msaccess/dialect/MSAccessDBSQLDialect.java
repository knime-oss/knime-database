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
package org.knime.database.extension.msaccess.dialect;

import java.util.Objects;

import org.knime.database.SQLCommand;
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
 * The dialect for Microsoft Access database based on the UCanAcces driver.
 * 
 * @see <a href="http://ucanaccess.sourceforge.net/site.html#home">UCanAcces</a>
 * @author Gal Rubinstein
 *
 */
public class MSAccessDBSQLDialect extends SQL92DBSQLDialect {

    /**
     * {@link DBSQLDialectFactory} that produces {@link MSAccessDBSQLDialect} instances.
     *
     * @author Gal Rubinstein
     */
    public static class Factory implements DBSQLDialectFactory {
        @Override
        public DBSQLDialect createDialect(final DBSQLDialectFactoryParameters parameters) {
            return new MSAccessDBSQLDialect(this,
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
     * The {@linkplain #getId() ID} of the {@link MSAccessDBSQLDialect} instances.
     *
     * @see MSAccessDBSQLDialect#getId()
     * @see MSAccessDBSQLDialect.Factory#getId()
     */
    @SuppressWarnings("hiding")
    public static final String ID = "msaccess";

    /**
     * The {@linkplain #getDescription() description} of the {@link MSAccessDBSQLDialect} instances.
     *
     * @see MSAccessDBSQLDialect#getDescription()
     * @see MSAccessDBSQLDialect.Factory#getDescription()
     */
    static final String DESCRIPTION = "Microsoft Access (UCanAccess) Dialect";

    /**
     * The {@linkplain #getName() name} of the {@link MSAccessDBSQLDialect} instances.
     *
     * @see MSAccessDBSQLDialect#getName()
     * @see MSAccessDBSQLDialect.Factory#getName()
     */
    static final String NAME = "Microsoft Access";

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
     * Attribute that contains the keyword between the two queries in case of minus operation.
     *
     * @see SQL92DBSQLDialect#ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD
     *
     */
    @SuppressWarnings("hiding")
    public static final Attribute<String> ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD;

    /**
     * Attribute that contains the closing identifier delimiter, e.g.&nbsp;{@code "} or {@code ]}.
     */
    public static final Attribute<String> MS_ACCESS_ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING;

    /**
     * Attribute that contains the opening identifier delimiter, e.g.&nbsp;{@code "} or {@code [}.
     */
    public static final Attribute<String> MS_ACCESS_ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING;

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
        ATTRIBUTE_CAPABILITY_MINUS_OPERATION =
            builder.add(Accessibility.HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_MINUS_OPERATION, true);
        // Etc.
        builder.setGroup(null);
        //U Can Access library does not support 'if not exists' in DDL statements
        ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS =
            builder.add(Accessibility.EDITABLE, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS, "");
        ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD =
            builder.add(Accessibility.HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD, "MINUS");
        MS_ACCESS_ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING = builder.add(Accessibility.EDITABLE,
            ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING.getId(), "`", "Identifier delimiter (closing)", null);
        MS_ACCESS_ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING = builder.add(Accessibility.EDITABLE,
            ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING.getId(), "`", "Identifier delimiter (opening)", null);
        ATTRIBUTES = builder.build();
    }

    /**
     * Constructs an {@link MSAccessDBSQLDialect} object.
     *
     * @param factory the factory that produces the instance.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    protected MSAccessDBSQLDialect(final DBSQLDialectFactory factory, final DBSQLDialectParameters dialectParameters) {
        super(factory, dialectParameters);
    }

    @Override
    public String createFullName(final String schema, final String name) {
        // Schema name is not supported by the UCanAccess driver.
        return super.createFullName(null, name);
    }

    @Override
    public SQLQuery forMetadataOnly(final SQLQuery sql) {
        final String tmpTableName = getTempTableName();
        final StringBuilder sb = new StringBuilder().append("WITH ");
        sb.append(tmpTableName).append(" AS (");
        sb.append(sql.getQuery()).append(") SELECT * FROM ");
        sb.append(tmpTableName).append(" WHERE 1=0");
        return new SQLQuery(sb.toString());
    }

    @Override
    public SQLCommand getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade) {
        // Microsoft Access does not support the cascade option.
        return super.getDropTableStatement(schemaObject, false);
    }

    @Override
    public SQLCommand[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql) {
        return new SQLCommand[]{
            new SQLCommand("CREATE TABLE " + createFullName(schemaObject) + " AS (" + sql.getQuery() + ")  WITH DATA")};
    }

}
