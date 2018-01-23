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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.api.statement;

import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.model.DBTableName;
import org.knime.database.api.statement.groupby.GroupByParameters;
import org.knime.database.api.statement.pivot.PivotParameters;

/**
 * Interface that provides methods to create predefined complex SQL statements e.g. to create a new table.
 *
 * @author Tobias Koetter, KNIME
 */
public interface DBStatementGenerator {

    /**
     * @return the {@link DBTableStatementCreator}
     */
    DBTableStatementCreator getDBTableStatementCreator();

    /**
     * Returns the {@link SQLQuery} to check if a table exists if no query is returned the DB provides means to deal
     * with existing tables in the create table statement e.g. CREAT TABLE IF NOT EXISTS.
     *
     * @param table
     * @return the {@link SQLQuery} to check if a table exists
     */
    SQLQuery getTableExistsStatement(DBTableName table);

    /**
     * @param table the {@link DBTableName} that describes the table that should be deleted
     * @param cascade <code>true</code> if the cascade option should be used
     * @return the {@link SQLQuery} statement to drop the given table
     */
    SQLQuery getDropTableStatement(DBTableName table, boolean cascade);

    /**
     * @param table the {@link DBTableName} name of the table to create
     * @param sql the {@link SQLQuery} that should be used to create the table
     * @return the array of {@link SQLQuery} statements that creates a table with the given name from the given sql
     *         query
     */
    SQLQuery[] getCreateTableAsSelectStatement(DBTableName table, SQLQuery sql);

    /**
     * @param schema the optional schema of the table
     * @param table the table to select
     * @return {@link SQLQuery} with the select statement
     */
    SQLQuery createSelectTableStatement(String schema, String table);
    //TK_TODO: We might want to introduce a table name container that contains schema and table

    /**
     * @param table the optional schema of the table
     * @param columnNames column names where to insert
     * @return the insert statement
     */
    SQLQuery createInsertStatement(DBTableName table, String[] columnNames);

    /**
     * @param table the optional schema of the table
     * @param setColumns columns to set in update statement
     * @param whereColumns where columns in update statement
     * @return the update statement
     */
    SQLQuery createUpdateStatement(DBTableName table, String[] setColumns, String[] whereColumns);

    /**
     * @param table the optional schema of the table
     * @param whereColumns where columns in delete statement
     * @return the delete statement
     */
    SQLQuery createDeleteStatement(DBTableName table, String[] whereColumns);

    /**
     * @param pivotParameters - all parameters that need to create the pivot statement
     * @return the pivot statement
     */
    SQLQuery createPivotStatement(PivotParameters pivotParameters);


    /**
     * @param groupByParameters - all parameters that need to create the group by statement
     * @return the group by statement
     */
    SQLQuery createGroupByStatement(GroupByParameters groupByParameters);

    /**
     * Modifies the query so that it does not return any rows. This is usually used for just getting the result's
     * metadata from the database.
     *
     * @param sql any valid SQL query
     * @return an SQL query
     */
    SQLQuery forMetadataOnly(SQLQuery sql);


    /**
     * @param query
     * @param columns
     * @param strings
     * @return select with distinct
     */
    SQLQuery createDistinctSelectFromQuery(SQLQuery query, String... columns);

}
