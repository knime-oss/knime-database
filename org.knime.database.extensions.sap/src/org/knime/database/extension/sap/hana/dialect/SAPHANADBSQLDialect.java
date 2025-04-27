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

package org.knime.database.extension.sap.hana.dialect;

import static org.knime.database.attribute.AttributeCollection.Accessibility.HIDDEN;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLCommand;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectFactoryParameters;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;

/**
 * {@link DBSQLDialect} for SAP HANA databases.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class SAPHANADBSQLDialect extends SQL92DBSQLDialect {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SAPHANADBSQLDialect.class);

    /**
     * {@link DBSQLDialectFactory} that produces {@link SAPHANADBSQLDialect} instances.
     *
     * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
     */
    public static class Factory implements DBSQLDialectFactory {
        @Override
        public DBSQLDialect createDialect(final DBSQLDialectFactoryParameters parameters) {
            final DBSessionReference sessionReference =
                Objects.requireNonNull(parameters, "parameters").getSessionReference();
            return new SAPHANADBSQLDialect(this, new DBSQLDialectParameters(sessionReference), sessionReference);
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
     *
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

        ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME, true);

        ATTRIBUTE_CAPABILITY_DROP_TABLE = builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DROP_TABLE, true);

        ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE, true);

        ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT, true);

        ATTRIBUTE_CAPABILITY_EXPRESSION_CASE =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE, true);

        ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES, false);

        ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT, "");

        ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS, false);

        ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS, "");

        ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD, "AS");

        ATTRIBUTE_CAPABILITY_MINUS_OPERATION =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_MINUS_OPERATION, true);

        ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY, "CREATE GLOBAL TEMPORARY");

        ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD =
            builder.add(HIDDEN, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_MINUS_OPERATOR_KEYWORD, "EXCEPT");

        ATTRIBUTES = builder.build();
    }

    /**
     * The {@linkplain #getId() ID} of the {@link SAPHANADBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getId()
     * @see SAPHANADBSQLDialect.Factory#getId()
     */
    @SuppressWarnings("hiding")
    public static final String ID = "saphana";

    /**
     * The {@linkplain #getDescription() description} of the {@link SAPHANADBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getDescription()
     * @see SAPHANADBSQLDialect.Factory#getDescription()
     */
    static final String DESCRIPTION = "SAP HANA SQL dialect";

    /**
     * The {@linkplain #getName() name} of the {@link SAPHANADBSQLDialect} instances.
     *
     * @see DBSQLDialectFactory#getName()
     * @see SAPHANADBSQLDialect.Factory#getName()
     */
    static final String NAME = "SAP HANA";

    private final DBSessionReference m_sessionReference;

    /**
     * Constructs an {@link SAPHANADBSQLDialect} object.
     *
     * @param factory the factory that produces the instance.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @param sessionReference {@link DBSessionReference} required to create the select statement
     */
    protected SAPHANADBSQLDialect(final DBSQLDialectFactory factory, final DBSQLDialectParameters dialectParameters,
        final DBSessionReference sessionReference) {
        super(factory, dialectParameters);
        m_sessionReference = sessionReference;
    }

    @Override
    public SQLCommand[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql) {
        return new SQLCommand[]{
            new SQLCommand("CREATE TABLE " + createFullName(schemaObject) + " AS (\n" + sql.getQuery() + "\n)")};
    }

    @Override
    public SQLQuery createLimitQueryWithOffset(final SQLQuery query, final long offset, final long count) {
        return new SQLQuery(asTable(selectAll().getPart() + "FROM (" + query.getQuery() + "\n)", getTempTableName())
            + " LIMIT " + count + " OFFSET " + offset);
    }

    @Override
    public SQLQuery createSelectStatement(final DBColumnContainer container) {
        final DBSession dbSession = m_sessionReference.get();
        final DBMetadataReader metadataReader = dbSession.getAgent(DBMetadataReader.class);
        try {
            final DBTableSpec spec = metadataReader.getDBTableSpec(new ExecutionMonitor(), container);
            final StringBuilder buf = new StringBuilder("SELECT ");
            boolean first = true;
            boolean hasAlias = false;
            final Set<String> colNames = new HashSet<>();
            for (DBColumn col : spec) {
                if (!first) {
                    buf.append(", ");
                } else {
                    first = false;
                }
                final String colPart;
                if (col.getAlias().isPresent()) {
                    hasAlias = true;
                    final String alias = col.getAlias().get();
                    final var parameter = getDialectParameters();
                    String escapedAlias = alias;
                    if (parameter.isIdentifierDelimitingEnabled() && "\"".equals(parameter.getOpeningDelimiter())) {
                        escapedAlias = alias.replace("\"", "\"\"");
                    }
                    colPart = asColumn(delimit(col.getName()), uniquifyAndAdd(colNames, escapedAlias));
                } else {
                    colPart = delimit(uniquifyAndAdd(colNames, col.getName()));
                }
                buf.append(colPart);
            }
            buf.append(" FROM ");
            buf.append(createFullName(container));
            if (hasAlias) {
                return new SQLQuery(buf.toString());
            }
        } catch (CanceledExecutionException | SQLException ex) {
            LOGGER.debug("Error fetching columns for select statement");
        }
        //in case no column has an alias or an error occurs return the default SELECT * statement
        return super.createSelectStatement(container);
    }

    private static String uniquifyAndAdd(final Set<String> colNames, final String colName) {
        //copied and adapted from DataTableSpec.getUniqueColumnName()
        int uniquifier = 1;
        String result = colName;
        while (colNames.contains(result)) {
            result = colName + " (#" + uniquifier + ")";
            uniquifier++;
        }
        colNames.add(result);
        return result;
    }

}
