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
 */

package org.knime.database.agent.ddl;

import java.sql.SQLException;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLCommand;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.model.DBTable;

/**
 * Interface that provides methods to manipulate objects in the DB e.g. by executing DDL statements such as create or
 * drop table statements.
 *
 * @author Tobias Koetter, KNIME
 */
public interface DBStructureManipulator {

    /**
     * Drops a database table.
     *
     * @param executionMonitor {@link ExecutionMonitor} to provide progress and cancellation
     * @param parameters {@link DropTableParameters} that describes the table that should be deleted
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException if any SQL exception was thrown by database
     */
    void dropTable(ExecutionMonitor executionMonitor, DropTableParameters parameters)
        throws CanceledExecutionException, SQLException;

    /**
     * Creates a database table.
     *
     * @param executionMonitor {@link ExecutionMonitor} to provide progress and cancellation
     * @param parameters {@link CreateTableParameters} contains required information to create new DB table
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException if any SQL exception was thrown by database
     */
    void createTable(ExecutionMonitor executionMonitor, CreateTableParameters parameters)
        throws CanceledExecutionException, SQLException;

    /**
     * Creates a database table by means of the "AS SELECT" statement.
     *
     * @param executionMonitor {@link ExecutionMonitor} to provide progress and cancellation
     * @param table the {@link DBTable} that describes the table that should be created
     * @param sql the {@link SQLQuery} that should be used to create the table
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException if any SQL exception was thrown by database
     */
    void createTableAsSelect(ExecutionMonitor executionMonitor, DBTable table, SQLQuery sql)
        throws CanceledExecutionException, SQLException;

    /**
     * Rename a table.
     *
     * @param executionMonitor {@link ExecutionMonitor} to provide progress and cancellation
     * @param sourceTable the source {@link DBTable} name.
     * @param targetTable the target {@link DBTable} name.
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException if any SQL exception was thrown by database
     */
    void renameTable(ExecutionMonitor executionMonitor, DBTable sourceTable, DBTable targetTable)
        throws CanceledExecutionException, SQLException;

    /**
     * Executes SQL statements.
     *
     * @param executionMonitor the {@link ExecutionMonitor} to provide progress and cancellation
     * @param statements the {@link SQLCommand}s that should be executed
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException if exception come from database
     */
    void executeStatements(ExecutionMonitor executionMonitor, SQLCommand... statements)
        throws CanceledExecutionException, SQLException;

    /**
     * Replaces an existing table with one that contains the result of a query.
     *
     * @param executionMonitor the {@link ExecutionMonitor} for propagating progress information and detecting
     *            cancellation.
     * @param table the table to be replaced.
     * @param sql the query whose result defines the replacement table's structure and is to be included as its content.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if a database error occurs.
     */
    void replaceTableAsSelect(ExecutionMonitor executionMonitor, DBTable table, SQLQuery sql)
        throws CanceledExecutionException, SQLException;

}
