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

import java.util.Map;

import org.knime.database.DBType;
import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.dialect.groupby.GroupByParameters;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.impl.DefaultDBTable;

/**
 * Central interface for types that implement the support for a database dialect.
 *
 * @author Noemi Balassa
 */
public interface DBSQLDialect {
    /**
     * Methods for creating DDL (Data Definition Language) statements.
     *
     * @author Noemi Balassa
     */
    interface DataDefinitionLanguage {
        /**
         * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return the {@link SQLQuery} that creates a new table
         */
        SQLQuery getCreateTableStatement(CreateTableParameters parameters, DBSQLDialectParameters dialectParameters);

        /**
         * @param schemaObject the {@link DBSchemaObject} with the name of the table to create.
         * @param sql the {@link SQLQuery} that should be used to create the table
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return the array of {@link SQLQuery} statements that creates a table with the given name from the given sql
         *         query
         */
        SQLQuery[] getCreateTableAsSelectStatement(DBSchemaObject schemaObject, SQLQuery sql,
            DBSQLDialectParameters dialectParameters);

        /**
         * Creates a DROP TABLE statement.
         *
         * @param schemaObject the {@link DBSchemaObject} that describes the table that should be deleted.
         * @param cascade <code>true</code> if the cascade option should be used
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return the {@link SQLQuery} statement to drop the given table
         */
        SQLQuery getDropTableStatement(DBSchemaObject schemaObject, boolean cascade,
            DBSQLDialectParameters dialectParameters);
    }

    /**
     * Methods for creating DML (Data Manipulation Language) statements.
     *
     * @author Noemi Balassa
     */
    interface DataManipulationLanguage {
        /**
         * @param schemaObject the schema object for which to create the statement.
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @param whereColumns where columns in delete statement
         * @return the delete statement
         */
        SQLQuery createDeleteStatement(DBSchemaObject schemaObject, DBSQLDialectParameters dialectParameters,
            String... whereColumns);

        /**
         * Creates a count query from original one.
         *
         * @param query the original query
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return select with a count query
         */
        SQLQuery createCountFromQuery(SQLQuery query, DBSQLDialectParameters dialectParameters);

        /**
         * Returns a query with distinct values and occurrences from a column in the original query.
         *
         * @param query the original query
         * @param column the name of the stratified column
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return select with a stratified count query
         */
        SQLQuery createStratifiedCountQuery(SQLQuery query, String column, DBSQLDialectParameters dialectParameters);

        /**
         * Creates stratified query.
         *
         * @param query the original query
         * @param column the name of the stratified column
         * @param useRandomSampling if sampling is random
         * @param classValuesAndLimits the distinct values from column with occurrences
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return with a stratified query
         */
        SQLQuery createStratifiedQuery(SQLQuery query, String column, boolean useRandomSampling,
            Map<Object, Long> classValuesAndLimits, DBSQLDialectParameters dialectParameters);

        /**
         * @param query
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @param columns
         * @return select with distinct
         */
        SQLQuery createDistinctSelectFromQuery(SQLQuery query, DBSQLDialectParameters dialectParameters,
            String... columns);

        /**
         * Limit rows in the original query.
         *
         * @param query the original query to limit
         * @param count the limit value
         * @param dialectParameters the dialect-specific parameters controlling statement creation
         * @return a select with limited rows
         */
        SQLQuery limitRows(SQLQuery query, long count, DBSQLDialectParameters dialectParameters);

        /**
         * Limit rows with a random ordering if supported by the database.
         *
         * @param query the original query to limit
         * @param count the limit value
         * @param dialectParameters the dialect-specific parameters controlling statement creation
         * @return a select with random and limited rows
         */
        SQLQuery randomRows(SQLQuery query, long count, DBSQLDialectParameters dialectParameters);

        /**
         * @param groupByParameters - all parameters that need to create the group by statement
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return the group by statement
         */
        SQLQuery createGroupByStatement(GroupByParameters groupByParameters, DBSQLDialectParameters dialectParameters);

        /**
         * Creates a select all clause with all columns.
         *
         * @return the {@link SQLPart} select all clause with all columns
         */
        SQLPart selectAll();

        /**
         * Creates a select all clause with given columns.
         *
         * @param columns the columns that should be selected
         * @return the {@link SQLPart} select clause with given columns
         */
        SQLPart selectColumns(String columns);

        /**
         * Creates an ORDER BY clause with columns and orders.
         *
         * @param sortItems the {@link DBSortItem}s that should be in the ORDER BY clause
         * @param dialectParameters the dialect-specific parameters controlling statement creation
         * @return the order by clause with the columns and orders
         */
        SQLPart orderBy(DBSortItem[] sortItems, DBSQLDialectParameters dialectParameters);

        /**
         * Creates a FROM clause with join.
         *
         * @param parameters query parameters
         * @param dialectParameters the dialect-specific parameters controlling statement creation
         * @return the FROM clause with join
         */
        SQLPart fromWithJoin(DBJoinFromClauseParameters parameters, DBSQLDialectParameters dialectParameters);

        /**
         * @param schemaObject the schema object for which to create the statement.
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @param columnNames column names where to insert
         * @return the insert statement
         */
        SQLQuery createInsertStatement(DBSchemaObject schemaObject, DBSQLDialectParameters dialectParameters,
            String... columnNames);

        /**
         * Creates a SQL statement for pivoting.
         *
         * @param pivotParameters all parameters needed to create the pivot statement.
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return an SQL query that applies pivoting to the input query.
         */
        SQLQuery createPivotStatement(PivotParameters pivotParameters, DBSQLDialectParameters dialectParameters);

        /**
         * @param schema the optional schema of the object.
         * @param name the name of the object.
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return the {@link SQLQuery} containing the select statement.
         */
        SQLQuery createSelectStatement(String schema, String name, DBSQLDialectParameters dialectParameters);

        /**
         * @param schemaObject the schema object for which to create the statement.
         * @param setColumns columns to set in update statement
         * @param whereColumns where columns in update statement
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return the update statement
         */
        SQLQuery createUpdateStatement(DBSchemaObject schemaObject, String[] setColumns, String[] whereColumns,
            DBSQLDialectParameters dialectParameters);

        /**
         * @param schemaObject the schema object for which to create the statement.
         * @param setColumns columns to set in merge statement
         * @param whereColumns where columns in merge statement
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return array of {@link SQLQuery}, where if only one element inside the array it's a valid merge statement,
         *         if it's a second element there, it's an update and insert pair for default sql92
         */
        SQLQuery[] createMergeStatement(DBSchemaObject schemaObject, String[] setColumns, String[] whereColumns,
            DBSQLDialectParameters dialectParameters);

        /**
         * Modifies the query so that it does not return any rows. This is usually used for just getting the result's
         * metadata from the database.
         *
         * @param sql any valid SQL query
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return an SQL query
         */
        SQLQuery forMetadataOnly(SQLQuery sql, DBSQLDialectParameters dialectParameters);

        /**
         * Returns the {@link SQLQuery} to check if a table exists if no query is returned the DB provides means to deal
         * with existing tables in the create table statement e.g. CREAT TABLE IF NOT EXISTS.
         *
         * @param schemaObject the schema object for which to create the statement.
         * @param dialectParameters the dialect-specific parameters controlling statement creation.
         * @return the {@link SQLQuery} to check if a table exists
         */
        SQLQuery getTableExistsStatement(DBSchemaObject schemaObject, DBSQLDialectParameters dialectParameters);
    }

    /**
     * The accompanying description for the {@linkplain #NAME_DEFAULT default} abstract dialect.
     */
    String DESCRIPTION_DEFAULT = "Find automatically";

    /**
     * The name of the default abstract dialect.
     */
    String NAME_DEFAULT = "default";

    /**
     * Creates a new derived column expression that assigns a column name to the argument expression.
     *
     * @param expression the expression to assign a column name to.
     * @param columnName the column name to assign to {@code expression}.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return a derived column expression string that assigns {@code columnName} to {@code expression}.
     * @throws NullPointerException if {@code expression}, {@code columnName}, or {@code dialectParameters} is
     *             {@code null}.
     * @throws IllegalArgumentException if either {@code expression} or {@code columnName} is
     *             {@linkplain String#isEmpty() empty} or whitespace only.
     */
    String asColumn(String expression, String columnName, DBSQLDialectParameters dialectParameters);

    /**
     * Creates a new table reference expression that assigns a correlation name to the argument expression.
     *
     * @param expression the expression to assign a correlation name to. Either a table/view name or a derived table.
     * @param correlationName the correlation name to assign to {@code expression}.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return a table reference expression string that assigns {@code correlationName} name to {@code expression}.
     * @throws NullPointerException if {@code expression}, {@code correlationName}, or {@code dialectParameters} is
     *             {@code null}.
     * @throws IllegalArgumentException if either {@code expression} or {@code correlationName} is
     *             {@linkplain String#isEmpty() empty} or whitespace only.
     */
    String asTable(String expression, String correlationName, DBSQLDialectParameters dialectParameters);

    /**
     * Gets the full name of a {@link DBSchemaObject}.
     *
     * @param schemaObject the {@link DBSchemaObject} whose full name to get.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the full name of the table that can be used in SQL statements
     */
    String createFullName(DBSchemaObject schemaObject, DBSQLDialectParameters dialectParameters);

    /**
     * @param schema the optional schema of the object.
     * @param name the name of the object whose qualified or local name to produce.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the qualified name of object with {@code name} if the {@code schema} is specified, otherwise the object's
     *         local name.
     * @throws NullPointerException if {@code name} is {@code null}.
     * @throws IllegalArgumentException if {@code name} is empty or contains only whitespace.
     */
    String createFullName(String schema, String name, DBSQLDialectParameters dialectParameters);

    /**
     * Gets a dialect-specific DDL (Data Definition Language) statement creator object.
     *
     * @return an object that implements the methods of {@link DataDefinitionLanguage}.
     */
    DataDefinitionLanguage dataDefinition();

    /**
     * Gets a dialect-specific DML (Data Manipulation Language) statement creator object.
     *
     * @return an object that implements the methods of {@link DataManipulationLanguage}.
     */
    DataManipulationLanguage dataManipulation();

    /**
     * Delimits an identifier if delimiting is enabled.
     *
     * @param identifier the identifier to delimit.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return if delimiting is enabled then the delimited {@code identifier}, otherwise the {@code identifier} without
     *         any change.
     * @throws NullPointerException if {@code identifier} is {@code null}.
     */
    String delimit(String identifier, DBSQLDialectParameters dialectParameters);

    /**
     * Delimits identifiers if delimiting is enabled.
     *
     * @param identifiers the identifiers to delimit
     * @param dialectParameters
     * @return if delimiting is enabled then the delimited identifiers, otherwise the identifiers without any change.
     */
    String[] delimitArray(String[] identifiers, DBSQLDialectParameters dialectParameters);

    /**
     * Delimits identifiers if delimiting is enabled.
     *
     * @param table the table to delimit
     * @param dialectParameters
     * @return if delimiting is enabled then the delimited table, otherwise the table without any change.
     */
    String delimitTable(DefaultDBTable table, DBSQLDialectParameters dialectParameters);

    /**
     * Creates an expression with delimited column name with expression.
     *
     * @param table the {@link DefaultDBTable} object that contains the table name
     * @param column the column name
     * @param expression the given expression
     * @param dialectParameters the dialect-specific parameters controlling statement creation
     * @return the {@link SQLPart} contains a delimited column with expression
     */
    String columnAs(DefaultDBTable table, String column, String expression, DBSQLDialectParameters dialectParameters);

    /**
     * Enrich a name of temporary table if it is needed. For example the # symbol will be added to the name for the
     * MSSQLServer database.
     *
     * @param tempTable the base temporary table name to enrich.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the enriched name of temporary table that can be used in SQL statements
     */
    String enrichTempTableName(String tempTable, DBSQLDialectParameters dialectParameters);

    /**
     * Gets the {@linkplain Attribute attributes} of this dialect.
     *
     * @return an {@link AttributeCollection} with this dialect's {@linkplain Attribute attributes}.
     */
    AttributeCollection getAttributes();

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
    String getTempTableName(DBSQLDialectParameters dialectParameters);

    /**
     * Tells whether this dialect is compatible with the queried database type or not.
     * <p>
     * This is a best-effort estimation on dialects' part, but complete functional parity may not be guaranteed.
     * </p>
     *
     * @param databaseType the database type whose compatibility to query.
     * @return {@code true} iff this {@linkplain DBSQLDialect dialect} can be expected to be compatible with the
     *         {@link DBType database type}.
     */
    boolean supports(DBType databaseType);
}
