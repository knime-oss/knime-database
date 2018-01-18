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

import org.knime.database.SQLQuery;
import org.knime.database.dialect.groupby.GroupByParameters;
import org.knime.database.dialect.pivot.PivotParameters;
import org.knime.database.model.DBSchemaObject;

/**
 * Methods for creating DML (Data Manipulation Language) statements.
 *
 * @author Noemi Balassa
 */
public interface DBDataManipulationLanguage {
    /**
     * @param schemaObject the schema object for which to create the statement.
     * @param whereColumns where columns in delete statement
     * @return the delete statement
     */
    SQLQuery createDeleteStatement(DBSchemaObject schemaObject, String[] whereColumns);

    /**
     * @param query
     * @param columns
     * @param strings
     * @return select with distinct
     */
    SQLQuery createDistinctSelectFromQuery(SQLQuery query, String... columns);

    /**
     * @param groupByParameters - all parameters that need to create the group by statement
     * @return the group by statement
     */
    SQLQuery createGroupByStatement(GroupByParameters groupByParameters);

    /**
     * @param schemaObject the schema object for which to create the statement.
     * @param columnNames column names where to insert
     * @return the insert statement
     */
    SQLQuery createInsertStatement(DBSchemaObject schemaObject, String[] columnNames);

    /**
     * Creates a SQL statement for pivoting.
     *
     * @param pivotParameters all parameters needed to create the pivot statement.
     * @return an SQL query that applies pivoting to the input query.
     */
    SQLQuery createPivotStatement(PivotParameters pivotParameters);

    /**
     * @param schema the optional schema of the object.
     * @param name the name of the object.
     * @return the {@link SQLQuery} containing the select statement.
     */
    SQLQuery createSelectStatement(String schema, String name);

    /**
     * @param schemaObject the schema object for which to create the statement.
     * @param setColumns columns to set in update statement
     * @param whereColumns where columns in update statement
     * @return the update statement
     */
    SQLQuery createUpdateStatement(DBSchemaObject schemaObject, String[] setColumns, String[] whereColumns);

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
