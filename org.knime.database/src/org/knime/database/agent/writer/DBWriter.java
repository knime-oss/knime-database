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

package org.knime.database.agent.writer;

import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.DBDataObject;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.model.DBTable;

/**
 * Interface that provides methods to insert, update and delete data into/in/from the database.
 *
 * @author Tobias Koetter, KNIME
 */
public interface DBWriter {

    //constructor with DBConnection, TransactionHandler, KNIMEProperties

    /**
     * Inserts data into the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param table the {@link DBTable} that describes the table where rows should be inserted
     * @param params {@link InsertParameters}
     * @return {@link DMLResult} with information about the query execution
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @throws SQLException if something happens while inserting data
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws ExecutionException if there is a problem while polling rows
     */
    DMLResult insert(ExecutionMonitor exec, DBTable table, InsertParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException;

    /**
     * Updates data in the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param table the {@link DBTable} that describes the table where rows should be updated
     * @param params {@link UpdateParameters}
     * @return {@link DMLResult} with information about the query execution
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @throws SQLException if something happens while updating data
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws ExecutionException if there is a problem while polling rows
     */
    DMLResult update(ExecutionMonitor exec, DBTable table, UpdateParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException;

    /**
     * Merges data in the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param table the {@link DBTable} that describes the table where rows should be merged
     * @param params {@link MergeParameters}
     * @return {@link DMLResult} with information about the query execution
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @throws SQLException if something happens while merging data
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws ExecutionException if there is a problem while polling rows
     */
    DMLResult merge(ExecutionMonitor exec, DBTable table, MergeParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException;

    /**
     * Deletes data from the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param table the {@link DBTable} that describes the table where rows should be deleted
     * @param params {@link DeleteParameters}
     * @return {@link DMLResult} with information about the query execution
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @throws SQLException if something happens while deleting data
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws ExecutionException if there is a problem while polling rows
     */
    DMLResult delete(ExecutionMonitor exec, DBTable table, DeleteParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException;

    /**
     * Deletes data from the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param params {@link ParameterizedWriteParameters}
     * @return {@link DMLResult} with information about the query execution
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @throws SQLException if something happens while deleting data
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws ExecutionException if there is a problem while polling rows
     * @since 4.7
     */
    default DMLResult manipulate(final ExecutionMonitor exec, final ParameterizedWriteParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {
        throw new UnsupportedOperationException("Parameterized manipulation not supported by this database");
    }

    /**
     * Creates and executes and insert command as a select.
     *
     * @param executionMonitor the {@link ExecutionMonitor} to provide progress and cancellation
     * @param targetTable the table to insert into
     * @param sourceDBData source object for query and columns to be used in the insert
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException on SQL failure
     */
    void insertAsSelect(ExecutionMonitor executionMonitor, DBTable targetTable, DBDataObject sourceDBData)
        throws CanceledExecutionException, SQLException;
}
