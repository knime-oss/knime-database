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

package org.knime.database.agent.writer.impl;

import static org.knime.database.connection.transaction.Transaction.Status.ACTIVE;

import java.sql.BatchUpdateException;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.convert.java.DataCellToJavaConverter;
import org.knime.core.data.convert.map.CellValueConsumer;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.MappingException;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.impl.dml.DefaultDMLResult;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBParameters;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.util.DataRows;

/**
 * The default executor implementation for the {@link DBWriter}.
 *
 * @author Mor Kalla
 */
public class DefaultDatabaseWriterExecutor {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDatabaseWriterExecutor.class);

    /**
     * Executes database data manipulation statement.
     *
     * @param executionData the properties of execution
     * @param fillProperties the properties of prepared statement filling
     * @param dmlStatusSender the status and warning sender
     * @return DMLResult the result of execution
     * @throws SQLException if a database throws an exception
     * @throws CanceledExecutionException if the user canceled the execution
     * @throws ExecutionException if something else happen during execution
     */
    public DMLResult execute(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusSender dmlStatusSender)
        throws SQLException, CanceledExecutionException, ExecutionException {
        try {
            final DMLResult dmlResult;
            if (executionData.isBatchMode()) {
                dmlResult = executeInBatchMode(executionData, fillProperties, dmlStatusSender);
            } else {
                dmlResult = executeInSingleMode(executionData, fillProperties, dmlStatusSender);
            }
            executionData.getLocalTransaction().commit();
            return dmlResult;
        } catch (SQLException e) {
            if (executionData.isFailOnError()) {
                throw e;
            } else {
                final DefaultDMLResult dmlResult = new DefaultDMLResult();
                showAndStoreWarning("Error during preparation", dmlResult);
                return dmlResult;
            }
        }
    }

    /**
     * Iterates through rows and execute in single mode.
     *
     * @param executionData the properties of execution
     * @param fillProperties the properties of prepared statement filling
     * @param dmlStatusSender the status sender
     * @return result of execution
     * @throws SQLException if a database throws an exception
     * @throws CanceledExecutionException if the user canceled the execution
     * @throws ExecutionException if something else happen during execution
     */
    protected DMLResult executeInSingleMode(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusSender dmlStatusSender)
        throws SQLException, CanceledExecutionException, ExecutionException {

        final DefaultDMLResult dmlResult = new DefaultDMLResult();
        final RowInput rowInput = fillProperties.getRowInput();
        final long rowCount = fillProperties.getRowCount();
        final ExecutionMonitor exec = executionData.getExecutionMonitor();

        long count = 0;

        DataRow row;
        try (DBDestination ps = new DBDestination(executionData.createPreparedStatementFromStatement());
                DBDestination psMergeInsert = executionData.isMultiStepMerge()
                    ? new DBDestination(executionData.createInsertPreparedStatementFromInsertForMergeStatement())
                    : null) {
            try {
                while ((row = rowInput.poll()) != null) {
                    try {

                        setProgress(rowCount, exec, count);

                        exec.checkCanceled();
                        fillValuesToDBDestinationWithMapping(ps, row, executionData, fillProperties);
                        int result = ps.getPreparedStatment().executeUpdate();

                        count++;

                        if (executionData.isMultiStepMerge() && result == 0 && psMergeInsert != null) {
                            fillValuesToDBDestinationWithMapping(psMergeInsert, row, executionData, fillProperties);
                            result = psMergeInsert.getPreparedStatment().executeUpdate();
                        }

                        dmlStatusSender.sendStatusToListeners(row, result);
                        if (executionData.getSession().getAttributeValues()
                            .get(DefaultDBWriter.ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR)) {
                            commitIfNotFailOnError(executionData);
                        }
                    } catch (CanceledExecutionException e) {
                        rollBackOrCommitBasedOnFailOnError(executionData);
                        throw e;
                    } catch (SQLException e) {
                        dmlStatusSender.sendStatusToListeners(row, 0, e);
                        final String errorMsg =
                            "Error while adding row #(" + row.getKey() + "), reason: " + e.getMessage();
                        handleErrors(executionData, e, errorMsg, dmlResult);
                    }
                }
            } catch (final MappingException mappingException) {
                final Throwable cause = mappingException.getCause();
                throw cause == null ? mappingException : cause;
            }
        } catch (Error | RuntimeException | CanceledExecutionException | ExecutionException | SQLException error) {
            throw error;
        } catch (final InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
        } catch (final Throwable throwable) {
            throw new RuntimeException(throwable);
        }
        return dmlResult;
    }

    private static void setProgress(final long rowCount, final ExecutionMonitor exec, final long count) {
        if (hasValidRowCount(rowCount)) {
            exec.setProgress(1.0 * count / rowCount, "Writing row #" + count);
        } else {
            exec.setMessage("Writing row #" + count);
        }
    }

    /**
     * Iterates through rows and execute in batch mode.
     *
     * @param executionData the properties of execution
     * @param fillProperties the properties of prepared statement filling
     * @param dmlStatusSender the status sender
     * @return result of execution
     * @throws SQLException if a database throws an exception
     * @throws CanceledExecutionException if the user canceled the execution
     * @throws ExecutionException if something else happen during execution
     */
    protected DMLResult executeInBatchMode(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusSender dmlStatusSender)
        throws SQLException, CanceledExecutionException, ExecutionException {

        final DefaultDMLResult dmlResult = new DefaultDMLResult();
        final ExecutionMonitor exec = executionData.getExecutionMonitor();
        final int batchSize = executionData.getBatchSize();
        final RowInput rowInput = fillProperties.getRowInput();
        final long rowCount = fillProperties.getRowCount();
        final double batchCount = Math.ceil(rowCount / (double)batchSize);
        long currentBatch = 0;

        final boolean commitEachIfNotToFailOnError = executionData.getSession().getAttributeValues()
            .get(DefaultDBWriter.ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR);
        DataRow row;
        final List<DataRow> cachedDataRows = new ArrayList<>();
        int count = 0;
        try (DBDestination ps = new DBDestination(executionData.createPreparedStatementFromStatement());
                DBDestination psMergeInsert = executionData.isMultiStepMerge()
                    ? new DBDestination(executionData.createInsertPreparedStatementFromInsertForMergeStatement())
                    : null) {
            try {
                final BatchStatements batchStatements = new BatchStatements(ps, psMergeInsert);
                while ((row = rowInput.poll()) != null) {
                    try {
                        exec.checkCanceled();
                        fillValuesToDBDestinationWithMapping(ps, row, executionData, fillProperties);
                        cachedDataRows.add(row);
                        ps.getPreparedStatment().addBatch();
                        count++;

                        if (batchSize == count) {
                            try {
                                setBatchProgress(exec, rowCount, batchCount, currentBatch);
                                executeBatchAndSendStatuses(batchStatements, executionData, fillProperties,
                                    cachedDataRows, dmlStatusSender);
                                currentBatch++;

                                if (commitEachIfNotToFailOnError) {
                                    commitIfNotFailOnError(executionData);
                                }
                            } finally {
                                ps.getPreparedStatment().clearBatch();
                                cachedDataRows.clear();
                                count = 0;
                            }
                        }
                    } catch (CanceledExecutionException e) {
                        rollBackOrCommitBasedOnFailOnError(executionData);
                        throw e;
                    } catch (SQLException e) {
                        final String errorMsg = "Error while adding rows #" + (count - executionData.getBatchSize())
                            + " - #" + count + ", reason: " + e.getMessage();
                        handleErrors(executionData, e, errorMsg, dmlResult);
                    }
                }

                setBatchProgress(exec, rowCount, batchCount, currentBatch);
                executeLeftOverRows(executionData, batchStatements, fillProperties, cachedDataRows, dmlStatusSender,
                    dmlResult);
            } catch (final MappingException mappingException) {
                final Throwable cause = mappingException.getCause();
                throw cause == null ? mappingException : cause;
            }
        } catch (Error | RuntimeException | CanceledExecutionException | ExecutionException | SQLException error) {
            throw error;
        } catch (final InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
        } catch (final Throwable throwable) {
            throw new RuntimeException(throwable);
        }
        return dmlResult;
    }

    private static void setBatchProgress(final ExecutionMonitor exec, final long rowCount, final double batchCount,
        final long currentBatch) {
        if (hasValidRowCount(rowCount)) {
            exec.setProgress(currentBatch / batchCount, "Writing batch #" + currentBatch);
        } else {
            exec.setMessage("Writing batch #" + currentBatch);
        }
    }

    private static boolean hasValidRowCount(final long rowCount) {
        return rowCount > 0;
    }

    private static void commitIfNotFailOnError(final ExecutionData executionData) throws SQLException {
        if (!executionData.isFailOnError()) {
            executionData.getLocalTransaction().commit();
        }
    }

    /**
     * Executes database data manipulation statement in batch mode and send statuses.
     *
     * @param batchStatements the properties of execution
     * @param executionData the properties of execution
     * @param fillProperties the properties of prepared statement filling
     * @param cachedDataRows the rows to execute in batch mode
     * @param dmlStatusSender the status and warning sender
     * @throws Exception if an error occurs
     */
    @SuppressWarnings("resource")
    protected void executeBatchAndSendStatuses(final BatchStatements batchStatements, final ExecutionData executionData,
        final FillProperties fillProperties, final List<DataRow> cachedDataRows,
        final DefaultDMLStatusSender dmlStatusSender) throws Exception {

        int[] results = null;
        final DBDestination ps = batchStatements.getPreparedStatement();
        try {
            results = ps.getPreparedStatment().executeBatch();

            if (batchStatements.isMultiStepMerge()) {
                final DBDestination destInsert = batchStatements.getInsertForMergePreparedStatement();
                results =
                    executeInsertForNonUpdatedRows(destInsert, executionData, fillProperties, cachedDataRows, results);
            }

            dmlStatusSender.sendStatusesToListeners(cachedDataRows, results, null);
        } catch (SQLException e) {
            if (e instanceof BatchUpdateException) {
                results = ((BatchUpdateException)e).getUpdateCounts();
            }
            dmlStatusSender.sendStatusesToListeners(cachedDataRows, results, e);
            throw e;
        }

    }

    /**
     * Inserts rows that hadn't been updated while batch execution in merge mode.
     *
     * @param dest the {@link PreparedStatement} for merge insert
     * @param executionData the properties of execution
     * @param fillProperties the properties of prepared statement filling
     * @param cachedDataRows the rows that was executed in batch mode
     * @param results the result array before database execution
     * @return the result array after database execution
     * @throws Exception if an error occurs
     */
    protected int[] executeInsertForNonUpdatedRows(final DBDestination dest, final ExecutionData executionData,
        final FillProperties fillProperties, final List<DataRow> cachedDataRows, final int[] results) throws Exception {

        final Set<DataCellGroup> alreadyInsertedRowsInThisBatch = new HashSet<>();
        for (int i = 0; i < results.length; i++) {
            if (results[i] == 0) {
                final DataCellGroup currentRowDataCellGroup =
                    getDataCellGroupFromWhereAndSetColumns(fillProperties, cachedDataRows, i);
                if (alreadyInsertedRowsInThisBatch.add(currentRowDataCellGroup)) {
                    fillValuesToDBDestinationWithMapping(dest, cachedDataRows.get(i), executionData, fillProperties);
                    results[i] = dest.getPreparedStatment().executeUpdate();
                }
            }
        }
        return results;
    }

    private static DataCellGroup getDataCellGroupFromWhereAndSetColumns(final FillProperties fillProperties,
        final List<DataRow> cachedDataRows, final int currentRowIdx) {

        final int dataLenght = fillProperties.getCellIndices().length;
        final DataCell[] dataCells = new DataCell[dataLenght];
        for (int j = 0; j < dataLenght; j++) {
            dataCells[j] = cachedDataRows.get(currentRowIdx).getCell(j);
        }
        return new DataCellGroup(dataCells);
    }

    /**
     * Executes rows, which were not executed because the count is less than batch size in batch mode.
     *
     * @param executionData the properties of execution
     * @param batchStatements the {@link PreparedStatement}s which were collected in a batch
     * @param fillProperties the properties of prepared statement filling
     * @param cachedDataRows the rows that havent's executed yet
     * @param dmlStatusSender the status and warning sender
     * @param dmlResult the result of execution
     * @throws SQLException if a database throw an exception
     * @throws CanceledExecutionException if the user canceled the execution
     */
    protected void executeLeftOverRows(final ExecutionData executionData, final BatchStatements batchStatements,
        final FillProperties fillProperties, final List<DataRow> cachedDataRows,
        final DefaultDMLStatusSender dmlStatusSender, final DefaultDMLResult dmlResult)
        throws SQLException, CanceledExecutionException {

        final int count = cachedDataRows.size();
        try {
            executionData.getExecutionMonitor().checkCanceled();
            if (count != 0) {
                executeBatchAndSendStatuses(batchStatements, executionData, fillProperties, cachedDataRows,
                    dmlStatusSender);
            }
        } catch (CanceledExecutionException | SQLException exception) {
            throw exception;
        } catch (final Exception exception) {
            final String errorMsg = "Error while adding rows #" + (count - executionData.getBatchSize()) + " - #"
                + count + ", reason: " + exception.getMessage();
            handleErrors(executionData, exception, errorMsg, dmlResult);
        }
    }

    /**
     * Fills {@link PreparedStatement} based on fillProperties from row.
     *
     * @param dest the {@link DBDestination} to fill
     * @param row the {@link DataRow} that contains the data
     * @param executionData the properties of execution
     * @param fillProperties the fillProperties with converters
     * @throws Exception if an error occurs
     */
    protected void fillValuesToDBDestinationWithMapping(final DBDestination dest, final DataRow row,
        final ExecutionData executionData, final FillProperties fillProperties) throws Exception {
        final ConsumptionPath[] consumptionPaths = fillProperties.getConsumptionPaths();
        final int mappingLength = consumptionPaths.length;
        final DBParameters<DBDestination, DBSource>[] dataTypeMappingParameters =
            DBParameters.createDefault(mappingLength, executionData.getSession());
        final DataCellToJavaConverter<?, ?>[] converter = fillProperties.getConverter();
        final CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>[] consumer =
                fillProperties.getConsumer();
        final DataRow transformedRow = DataRows.transform(row, fillProperties.getCellIndices());
        for (int i = 0; i < mappingLength; i++) {
            try {
                final DataCell cell = transformedRow.getCell(i);
                final Object cellValue = cell.isMissing() ? null : converter[i].convertUnsafe(cell);
                consumer[i].consumeCellValue(dest, cellValue, dataTypeMappingParameters[i]);
            } catch (final Exception e) {
                final Throwable cause = e.getCause();
                final String message = cause != null ? cause.getMessage() : "Data type mapping exception";
                throw new MappingException(message, cause);
            }
        }
    }

    /**
     * Rolls back any changes if the "Fail on error" is checked or commits them otherwise.
     *
     * @param executionData the properties of execution
     * @throws SQLException if a database throws an exception
     */
    protected void rollBackOrCommitBasedOnFailOnError(final ExecutionData executionData) throws SQLException {
        if (executionData.isFailOnError()) {
            rollBack(executionData);
        } else {
            executionData.getLocalTransaction().commit();
        }
    }

    /**
     * Rollbacks with error handling and logging.
     *
     * @param executionData the properties of execution
     * @throws SQLException if a database throws an exception
     */
    protected void rollBack(final ExecutionData executionData) throws SQLException {
        final boolean transactionActive = executionData.getLocalTransaction().getStatus() == ACTIVE;
        try {
            executionData.getLocalTransaction().rollback();
            LOGGER.debug("Transaction rollback complete (transaction active: " + transactionActive + ").");
        } catch (Throwable ex) {
            LOGGER.info("Transaction rollback failed (transaction active: " + transactionActive + "). Rollback error: "
                + ex.getMessage(), ex);
        }
    }

    /**
     * Handles errors based on FailOnError state.
     *
     * @param executionData the properties of execution
     * @param exception the {@link Exception} that threw
     * @param errorMsg the error message to log and add to result
     * @param dmlResult the result of execution, add the warnings to it
     * @throws SQLException if a database throws an exception
     */
    protected void handleErrors(final ExecutionData executionData, final Exception exception, final String errorMsg,
        final DefaultDMLResult dmlResult) throws SQLException {
        showAndStoreWarning(errorMsg, dmlResult);
        if (executionData.isFailOnError()) {
            rollBack(executionData);
            throw new SQLException(errorMsg, exception);
        } else {
            executionData.getLocalTransaction().commit();
        }
    }

    private static void showAndStoreWarning(final String errorMsg, final DefaultDMLResult dmlResult) {
        LOGGER.info(errorMsg);
        dmlResult.addWarning(errorMsg);
    }

    /**
     * A container for the {@link PreparedStatement}s to be used in the batch execution mode.
     */
    private static class BatchStatements {

        private final DBDestination m_preparedStatement;

        private final DBDestination m_insertMergeStatement;

        /**
         * Constructor for class BatchStatements.
         *
         * @param preparedStatement
         * @param insertMergeStatement
         */
        BatchStatements(final DBDestination preparedStatement, final DBDestination insertMergeStatement) {
            m_preparedStatement = preparedStatement;
            m_insertMergeStatement = insertMergeStatement;
        }

        /**
         * Gets the prepared statement.
         *
         * @return the {@link PreparedStatement} object
         */
        public DBDestination getPreparedStatement() {
            return m_preparedStatement;
        }

        /**
         * Gets the insert prepared statement for merge statement.
         *
         * @return the {@link PreparedStatement} object
         */
        public DBDestination getInsertForMergePreparedStatement() {
            return m_insertMergeStatement;
        }

        /**
         * Gets if manual merge needed or not.
         *
         * @return {@code true} if manual merge needed
         */
        public boolean isMultiStepMerge() {
            return m_insertMergeStatement != null;
        }

    }

}
