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
package org.knime.database.dialect;

import org.knime.database.DBType;
import org.knime.database.model.DBSchemaObject;

/**
 * Central interface for types that implement the support for a database dialect.
 *
 * @author Noemi Balassa
 */
public interface DBDialect {
    /**
     * The accompanying description for the {@linkplain #NAME_DEFAULT default} abstract dialect.
     */
    public static final String DESCRIPTION_DEFAULT = "Find automatically";

    /**
     * The name of the default abstract dialect.
     */
    public static final String NAME_DEFAULT = "default";

    /**
     * Gets the full name of a {@link DBSchemaObject}.
     *
     * @param schemaObject the {@link DBSchemaObject} whose full name to get.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the full name of the table that can be used in SQL statements
     */
    String createFullName(DBSchemaObject schemaObject, DBDialectParameters dialectParameters);

    /**
     * @param schema the optional schema of the object.
     * @param name the name of the object whose qualified or local name to produce.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the qualified name of object with {@code name} if the {@code schema} is specified, otherwise the object's
     *         local name.
     * @throws NullPointerException if {@code name} is {@code null}.
     * @throws IllegalArgumentException if {@code name} is empty or contains only whitespace.
     */
    String createFullName(String schema, String name, DBDialectParameters dialectParameters);

    /**
     * Gets a dialect-specific DDL (Data Definition Language) statement creator object.
     *
     * @return an object that implements the methods of {@link DBDataDefinitionLanguage}.
     */
    DBDataDefinitionLanguage dataDefinition();

    /**
     * Gets a dialect-specific DML (Data Manipulation Language) statement creator object.
     *
     * @return an object that implements the methods of {@link DBDataManipulationLanguage}.
     */
    DBDataManipulationLanguage dataManipulation();

    /**
     * Delimits an identifier if delimiting is enabled.
     *
     * @param identifier the identifier to delimit.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return if delimiting is enabled then the delimited {@code identifier}, otherwise the {@code identifier} without
     *         any change.
     * @throws NullPointerException if {@code identifier} is {@code null}.
     */
    String delimitIdentifier(String identifier, DBDialectParameters dialectParameters);

    /**
     * Enrich a name of temporary table if it is needed. For example the # symbol will be added to the name for the
     * MSSQLServer database.
     *
     * @param tempTable the base temporary table name to enrich.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the enriched name of temporary table that can be used in SQL statements
     */
    String enrichTempTableName(String tempTable, DBDialectParameters dialectParameters);

    /**
     * Gets the description of this dialect.
     *
     * @return the short description of this dialect.
     */
    String getDescription();

    /**
     * Gets the unique name of this dialect.
     *
     * @return the name that identifies this dialect.
     */
    String getName();

    /**
     * Returns a random name for a temporary table.
     *
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return a random table name
     */
    String getTempTableName(DBDialectParameters dialectParameters);

    /**
     *
     * @return representation of IF NOT EXISTS SQL keywords
     * @deprecated Needs to be moved to properties or added directly to dialects with support for this syntax.
     */
    @Deprecated
    String ifNotExists();

    /**
     * Tells whether this dialect is compatible with the queried database type or not.
     * <p>
     * This is a best-effort estimation on dialects' part, but complete functional parity may not be guaranteed.
     * </p>
     *
     * @param databaseType the database type whose compatibility to query.
     * @return {@code true} iff this {@linkplain DBDialect dialect} can be expected to be compatible with the
     *         {@link DBType database type}.
     */
    boolean supports(DBType databaseType);

    /**
     *
     * @return is database support IF NOT EXISTS statement
     * @deprecated Needs to be moved to capabilities.
     */
    @Deprecated
    boolean supportsIfNotExists();

    /**
     *
     * @return representation of TEMPORARY SQL keyword
     */
    String temporary();
}
