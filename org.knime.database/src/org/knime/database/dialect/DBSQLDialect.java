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

package org.knime.database.dialect;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.SQLCommand;
import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.groupby.GroupByParameters;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.DBTable;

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
         * Creates a CREATE TABLE AS SELECT statement.
         *
         * @param schemaObject the {@link DBSchemaObject} with the name of the table to create.
         * @param sql the {@link SQLQuery} that should be used to create the table
         * @return the array of {@link SQLCommand} statements that create a table with the given name from the given SQL
         *         query
         */
        SQLCommand[] getCreateTableAsSelectStatement(DBSchemaObject schemaObject, SQLQuery sql);

        /**
         * Creates a CREATE TABLE statement.
         *
         * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
         * @return the {@link SQLQuery} that creates a new table
         */
        SQLCommand getCreateTableStatement(CreateTableParameters parameters);

        /**
         * Creates a DROP TABLE statement.
         *
         * @param schemaObject the {@link DBSchemaObject} that describes the table that should be deleted.
         * @param cascade <code>true</code> if the cascade option should be used
         * @return the {@link SQLQuery} statement to drop the given table
         */
        SQLCommand getDropTableStatement(DBSchemaObject schemaObject, boolean cascade);

        /**
         * Creates one or more statements that achieve the result of a [CREATE OR ]REPLACE TABLE AS SELECT statement,
         * with the precondition of the table already existing.
         * <p>
         * The precondition ensures that if a DROP statement is part of the produced statement sequence, it will not
         * fail.
         * </p>
         *
         * @param schemaObject the schema object for which to create the statement.
         * @param sql the SQL query whose result to create the replacement table with.
         * @return the SQL statement or statements replacing the exiting table with one that contains the result of the
         *         query argument.
         */
        SQLCommand[] getReplaceTableAsSelectStatement(DBSchemaObject schemaObject, SQLQuery sql);
    }

    /**
     * Methods for creating DML (Data Manipulation Language) statements.
     *
     * @author Noemi Balassa
     */
    interface DataManipulationLanguage {
        /**
         * Creates a DELETE statement.
         *
         * @param schemaObject the schema object for which to create the statement.
         * @param whereColumns where columns in delete statement
         * @return the delete statement
         */
        SQLCommand createDeleteStatement(DBSchemaObject schemaObject, String... whereColumns);

        /**
         * Creates a SELECT DISTINCT statement.
         *
         * @param query the original query
         * @param columns the name of the columns to be added to the select list
         * @return select with distinct
         */
        SQLQuery createDistinctSelectFromQuery(SQLQuery query, String... columns);

        /**
         * Creates a GROUP BY statement part.
         *
         * @param groupByParameters - all parameters that need to create the group by statement
         * @return the group by statement
         */
        SQLQuery createGroupByStatement(GroupByParameters groupByParameters);

        /**
         * Creates a select all clause with all columns.
         *
         * @return the {@link SQLPart} select all clause with all columns
         */
        SQLPart selectAll();

        /**
         * Creates a select clause with given columns.
         *
         * @param columns the columns that should be selected
         * @return the {@link SQLPart} select clause with given columns
         */
        SQLPart selectColumns(String columns);

        /**
         * Creates a select clause with a count function.
         *
         * @return the {@link SQLPart} select clause with a count function
         */
        SQLPart selectCount();

        /**
         * Gets the count function as a {@code SQLPart}.
         *
         * @return the {@link SQLPart} with a count function
         */
        SQLPart getCountFunction();

        /**
         * Gets a group by clause.
         *
         * @return the {@link SQLPart} with a group by clause
         */
        SQLPart groupBy();

        /**
         * Creates an ORDER BY clause with columns and orders.
         *
         * @param sortItems the {@link DBSortItem}s that should be in the ORDER BY clause
         * @return the order by clause with the columns and orders
         */
        SQLPart orderBy(DBSortItem[] sortItems);

        /**
         * Creates a FROM clause with join.
         *
         * @param parameters query parameters
         * @return the FROM clause with join
         */
        SQLPart fromWithJoin(DBJoinFromClauseParameters parameters);

        /**
         * Creates an INSERT statement.
         *
         * @param table the schema object for which to create the statement.
         * @param columnNames column names where to insert
         * @return the insert statement
         */
        SQLCommand createInsertStatement(DBSchemaObject table, String... columnNames);

        /**
         * Creates an INSERT INTO TABLE AS SELECT statement.
         *
         * @param schemaObject the schema object for which to create the statement.
         * @param query {@link SQLQuery} that returns the data to insert
         * @param columnNames the name of the columns in the order they are returned by the query
         * @return the insert into table as select ... statement
         */
        SQLCommand createInsertAsSelectStatement(DBSchemaObject schemaObject, SQLQuery query, String... columnNames);

        /**
         * Creates a SQL statement for pivoting.
         *
         * @param pivotParameters all parameters needed to create the pivot statement.
         * @return an SQL query that applies pivoting to the input query.
         */
        SQLQuery createPivotStatement(PivotParameters pivotParameters);

        /**
         * Creates a SELECT statement.
         *
         * @param container {@link DBColumnContainer} representing a view or table
         * @return the {@link SQLQuery} containing the select statement.
         * @since 4.4
         */
        default SQLQuery createSelectStatement(final DBColumnContainer container) {
            if (container.getCatalog().isPresent()) {
                throw new IllegalStateException("Overwrite this method for dbs that support catalogs");
            }
            return createSelectStatement(container.getSchemaName(), container.getName());
        }

        /**
         * Creates a SELECT statement.
         *
         * @param schema the optional schema of the object.
         * @param name the name of the object.
         * @return the {@link SQLQuery} containing the select statement.
         * @deprecated use {@link #createSelectStatement(DBColumnContainer)} instead
         */
        @Deprecated
        SQLQuery createSelectStatement(String schema, String name);

        /**
         * Creates a limit query.
         *
         * @param query the input query to limit
         * @param count the count to limit
         * @return the {@link SQLQuery} object with limited count
         */
        SQLQuery createLimitQuery(SQLQuery query, long count);

        /**
         * Creates a limit query with an offset.
         *
         * @param query the input query to limit
         * @param offset the number of rows to skip, i.e. starting with row offset+1
         * @param count the count to limit
         * @return the {@link SQLQuery} object with limited count
         * @throws UnsupportedOperationException if offset &gt; 0 and offset-queries are not supported by the database
         *             implementation
         */
        SQLQuery createLimitQueryWithOffset(SQLQuery query, long offset, long count)
            throws UnsupportedOperationException;

        /**
         * Create a rename statement.
         *
         * @param schema the optional schema of the object
         * @param sourceTableName source table name
         * @param targetTableName target table name
         * @return the {@link SQLCommand} containing the rename (ALTER) statement.
         * @deprecated see {@link #createRenameCommand(DBTable, DBTable)}
         */
        @Deprecated
        SQLCommand createRenameCommand(String schema, String sourceTableName, String targetTableName);


        /**
         * Create a rename statement.
         * @param sourceTable source table name
         * @param targetTable target table name
         * @return the {@link SQLCommand} containing the rename (ALTER) statement.
         * @since 4.4
         */
        default SQLCommand createRenameCommand(final DBTable sourceTable, final DBTable targetTable) {
            if (sourceTable.getCatalog().isPresent() || targetTable.getCatalog().isPresent()) {
                throw new IllegalStateException("Method not implemented for multi database support");
            }
            return createRenameCommand(sourceTable.getSchemaName(), sourceTable.getName(), targetTable.getName());
        }

        /**
         * Creates an UPDATE statement.
         *
         * @param schemaObject the schema object for which to create the statement.
         * @param setColumns columns to set in update statement
         * @param whereColumns where columns in update statement
         * @return the update statement
         */
        SQLCommand createUpdateStatement(DBSchemaObject schemaObject, String[] setColumns, String[] whereColumns);

        /**
         * Creates a MERGE statement.
         *
         * @param schemaObject the schema object for which to create the statement.
         * @param setColumns columns to set in merge statement
         * @param whereColumns where columns in merge statement
         * @return array of {@link SQLQuery}, where if only one element inside the array it's a valid merge statement,
         *         if it's a second element there, it's an update and insert pair for default sql92
         */
        SQLCommand[] createMergeStatement(DBSchemaObject schemaObject, String[] setColumns, String[] whereColumns);

        /**
         * Modifies the query so that it does not return any rows. This is usually used for just getting the result's
         * metadata from the database.
         *
         * @param sql any valid SQL query
         * @return an SQL query
         */
        SQLQuery forMetadataOnly(SQLQuery sql);

        /**
         * Returns the {@link SQLQuery} to check if a table exists if no query is returned the DB provides means to deal
         * with existing tables in the create table statement e.g. CREAT TABLE IF NOT EXISTS.
         *
         * @param schemaObject the schema object for which to create the statement.
         * @return the {@link SQLQuery} to check if a table exists
         */
        SQLQuery getTableExistsStatement(DBSchemaObject schemaObject);
    }

    /**
     * The accompanying description for the {@linkplain #ID_DEFAULT default} abstract dialect.
     */
    String DESCRIPTION_DEFAULT = "Find automatically";

    /**
     * The name of the default abstract dialect.
     */
    String ID_DEFAULT = "default";

    /**
     * Creates a new derived column expression that assigns a column name to the argument expression.
     *
     * @param expression the expression to assign a column name to.
     * @param columnName the column name to assign to {@code expression}.
     * @return a derived column expression string that assigns {@code columnName} to {@code expression}.
     * @throws NullPointerException if {@code expression} or {@code columnName} is {@code null}.
     * @throws IllegalArgumentException if either {@code expression} or {@code columnName} is
     *             {@linkplain String#isEmpty() empty} or whitespace only.
     */
    String asColumn(String expression, String columnName);

    /**
     * Creates a new table reference expression that assigns a correlation name to the argument expression.
     *
     * @param expression the expression to assign a correlation name to. Either a table/view name or a derived table.
     * @param correlationName the correlation name to assign to {@code expression}.
     * @return a table reference expression string that assigns {@code correlationName} name to {@code expression}.
     * @throws NullPointerException if {@code expression} or {@code correlationName} is {@code null}.
     * @throws IllegalArgumentException if either {@code expression} or {@code correlationName} is
     *             {@linkplain String#isEmpty() empty} or whitespace only.
     */
    String asTable(String expression, String correlationName);

    /**
     * Gets the full name of a {@link DBSchemaObject}.
     *
     * @param schemaObject the {@link DBSchemaObject} whose full name to get.
     * @return the full name of the table that can be used in SQL statements
     */
    String createFullName(DBSchemaObject schemaObject);

    /**
     * Creates a full name for a schema object.
     *
     * @param schema the optional schema of the object.
     * @param name the name of the object whose qualified or local name to produce.
     * @return the qualified name of object with {@code name} if the {@code schema} is specified, otherwise the object's
     *         local name.
     * @throws NullPointerException if {@code name} is {@code null}.
     * @throws IllegalArgumentException if {@code name} is empty or contains only whitespace.
     * @deprecated use {@link #createFullName(String, String, String)} instead
     */
    @Deprecated
    String createFullName(String schema, String name);

    /**
     * Creates a full name for a schema object.
     *
     * @param catalog the optional catalog of the object.
     * @param schema the optional schema of the object.
     * @param name the name of the object whose qualified or local name to produce.
     * @return the qualified name of object with {@code name} if the {@code schema} is specified, otherwise the object's
     *         local name.
     * @throws NullPointerException if {@code name} is {@code null}.
     * @throws IllegalArgumentException if {@code name} is empty or contains only whitespace.
     * @since 4.4
     */
    default String createFullName(final String catalog, final String schema, final String name) {
        if (StringUtils.isNotEmpty(catalog)) {
            throw new IllegalStateException("Overwrite this method for dbs that support catalogs");
        }
        return createFullName(schema, name);
    }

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
     * @return if delimiting is enabled then the delimited {@code identifier}, otherwise the {@code identifier} without
     *         any change.
     * @throws NullPointerException if {@code identifier} is {@code null}.
     */
    String delimit(String identifier);

    /**
     * Delimits a string value and escapes any characters in the value that require escaping.
     *
     * @param value the value to delimit and escape.
     * @return the delimited value with escaped value characters if necessary
     *
     * @throws NullPointerException if {@code value} is {@code null}.
     * @since 5.3
     */
    default String delimitStringValue(final String value) {
        final String escapedValue = value.replaceAll("'", "''");
        return "'" + escapedValue + "'";
    }

    /**
     * Returns the unqualified column name e.g. the column name without any quotes or qualifiers such as table name or
     * database name.
     *
     * @param columnName the column name where all qualifications such as table name or quotes should be removed
     * @return the unqualified column name
     * @throws NullPointerException if {@code columnName} is {@code null}.
     */
    String getUnqualifiedColumnName(String columnName);

    /**
     * Creates an expression with delimited column name with expression.
     *
     * @param table the {@link DBTable} object that contains the table name
     * @param column the column name
     * @param expression the given expression
     * @return the {@link SQLPart} contains a delimited column with expression
     */
    String columnAs(DBTable table, String column, String expression);

    /**
     * Enrich a name of temporary table if it is needed. For example the # symbol will be added to the name for the
     * MSSQLServer database.
     *
     * @param tempTable the base temporary table name to enrich.
     * @return the enriched name of temporary table that can be used in SQL statements
     */
    String enrichTempTableName(String tempTable);

    /**
     * Gets the description of this dialect.
     *
     * @return the short description of this dialect.
     */
    String getDescription();

    /**
     * Gets the unique identifier of this dialect.
     *
     * @return the unique ID of this dialect.
     */
    String getId();

    /**
     * Gets the short name of this dialect.
     *
     * @return the short name of this dialect.
     */
    String getName();

    /**
     * Returns a random name for a temporary table.
     *
     * @return a random table name
     */
    String getTempTableName();
}
