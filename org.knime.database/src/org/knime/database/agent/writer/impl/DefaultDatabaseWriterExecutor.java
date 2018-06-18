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

package org.knime.database.agent.writer.impl;

import java.sql.BatchUpdateException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.impl.dml.DefaultDMLResult;
import org.knime.database.datatype.converter.KNIME2DBTypeConverter;
import org.knime.database.util.closeable.AutoSetAutoCommit;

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
    @SuppressWarnings("resource") // closed in DefaultDBWriter
    public DMLResult execute(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusSender dmlStatusSender)
        throws SQLException, CanceledExecutionException, ExecutionException {
        final Connection connection = executionData.getConnection();

        try (AutoSetAutoCommit autoSetConnection = new AutoSetAutoCommit(connection, false)) {

            final DMLResult dmlResult;
            if (executionData.isBatchMode()) {
                dmlResult = executeInBatchMode(executionData, fillProperties, dmlStatusSender);
            } else {
                dmlResult = executeInSingleMode(executionData, fillProperties, dmlStatusSender);
            }

            connection.commit();

            return dmlResult;
        } catch (SQLException e) {
            return processErrorWhilePreparation(executionData, e);
        }
    }

    private static DMLResult processErrorWhilePreparation(final ExecutionData executionData, final SQLException e)
        throws SQLException {
        if (executionData.isFailOnError()) {
            throw e;
        } else {
            final DefaultDMLResult dmlResult = new DefaultDMLResult();
            showAndStoreWarning("Error while preparation", dmlResult);
            return dmlResult;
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
        try (PreparedStatement ps = executionData.createPreparedStatementFromStatement();
                PreparedStatement psMergeInsert = executionData.isMultiStepMerge()
                    ? executionData.createInsertPreparedStatementFromInsertForMergeStatement() : null) {

            while ((row = rowInput.poll()) != null) {
                try {

                    setProgress(rowCount, exec, count);

                    exec.checkCanceled();
                    fillValuesToPreparedStatementWithMapping(ps, row, fillProperties);
                    int result = ps.executeUpdate();

                    count++;

                    if (executionData.isMultiStepMerge() && result == 0 && psMergeInsert != null) {
                        fillValuesToPreparedStatementWithMapping(psMergeInsert, row, fillProperties);
                        result = psMergeInsert.executeUpdate();
                    }

                    dmlStatusSender.sendStatusToListeners(row, result);
                    if (executionData.getAttributeValues()
                        .get(DefaultDBWriter.ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR)) {
                        commitIfNotFailOnError(executionData);
                    }
                } catch (CanceledExecutionException e) {
                    rollBackOrCommitBasedOnFailOnError(executionData);
                    throw e;
                } catch (SQLException e) {
                    dmlStatusSender.sendStatusToListeners(row, 0, e);
                    final String errorMsg = "Error while adding row #(" + row.getKey() + "), reason: " + e.getMessage();
                    handleErrors(executionData, e, errorMsg, dmlResult);
                }
            }
        } catch (InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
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

        DataRow row;
        final List<DataRow> cachedDataRows = new ArrayList<>();
        int count = 0;
        try (PreparedStatement ps = executionData.createPreparedStatementFromStatement();
                PreparedStatement psMergeInsert = executionData.isMultiStepMerge()
                    ? executionData.createInsertPreparedStatementFromInsertForMergeStatement() : null) {

            final BatchStatements batchStatements = new BatchStatements(ps, psMergeInsert);

            while ((row = rowInput.poll()) != null) {
                try {
                    exec.checkCanceled();
                    fillValuesToPreparedStatementWithMapping(ps, row, fillProperties);
                    cachedDataRows.add(row);
                    ps.addBatch();
                    count++;

                    if (batchSize == count) {
                        try {

                            setBatchProgress(exec, rowCount, batchCount, currentBatch);
                            executeBatchAndSendStatuses(batchStatements, fillProperties, cachedDataRows,
                                dmlStatusSender);
                            currentBatch++;

                            if (executionData.getAttributeValues()
                                .get(DefaultDBWriter.ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR)) {
                                commitIfNotFailOnError(executionData);
                            }
                        } finally {
                            ps.clearBatch();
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

        } catch (InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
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
            executionData.getConnection().commit();
        }
    }

    /**
     * Executes database data manipulation statement in batch mode and send statuses.
     *
     * @param batchStatements the properties of execution
     * @param fillProperties the properties of prepared statement filling
     * @param cachedDataRows the rows to execute in batch mode
     * @param dmlStatusSender the status and warning sender
     * @throws SQLException if a database throws an exception
     */
    protected void executeBatchAndSendStatuses(final BatchStatements batchStatements,
        final FillProperties fillProperties, final List<DataRow> cachedDataRows,
        final DefaultDMLStatusSender dmlStatusSender) throws SQLException {

        int[] results = null;
        final PreparedStatement ps = batchStatements.getPreparedStatement();
        try {
            results = ps.executeBatch();

            if (batchStatements.isMultiStepMerge()) {
                final PreparedStatement psInsert = batchStatements.getInsertForMergePreparedStatement();
                results = executeInsertForNonUpdatedRows(psInsert, fillProperties, cachedDataRows, results);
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
     * @param psInsert the {@link PreparedStatement} for merge insert
     * @param fillProperties the properties of prepared statement filling
     * @param cachedDataRows the rows that was executed in batch mode
     * @param results the result array before database execution
     * @return the result array after database execution
     * @throws SQLException if a database throws an exception
     */
    protected int[] executeInsertForNonUpdatedRows(final PreparedStatement psInsert,
        final FillProperties fillProperties, final List<DataRow> cachedDataRows, final int[] results)
        throws SQLException {

        final Set<DataCellGroup> alreadyInsertedRowsInThisBatch = new HashSet<>();
        for (int i = 0; i < results.length; i++) {
            if (results[i] == 0) {
                final DataCellGroup currentRowDataCellGroup =
                    getDataCellGroupFromWhereAndSetColumns(fillProperties, cachedDataRows, i);
                if (alreadyInsertedRowsInThisBatch.add(currentRowDataCellGroup)) {
                    fillValuesToPreparedStatementWithMapping(psInsert, cachedDataRows.get(i), fillProperties);
                    results[i] = psInsert.executeUpdate();
                }
            }
        }
        return results;
    }

    private static DataCellGroup getDataCellGroupFromWhereAndSetColumns(final FillProperties fillProperties,
        final List<DataRow> cachedDataRows, final int currentRowIdx) {

        final int dataLenght = fillProperties.getColumnMapping().length;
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
                executeBatchAndSendStatuses(batchStatements, fillProperties, cachedDataRows, dmlStatusSender);
            }
        } catch (SQLException sqlException) {
            final String errorMsg = "Error while adding rows #" + (count - executionData.getBatchSize()) + " - #"
                + count + ", reason: " + sqlException.getMessage();
            handleErrors(executionData, sqlException, errorMsg, dmlResult);
        }
    }

    /**
     * Fills {@link PreparedStatement} based on fillProperties from row.
     *
     * @param ps the preparedStatement to fill
     * @param row the {@link DataRow} that contains the data
     * @param fillProperties the fillProperties with converters
     * @throws SQLException if a database throws an exception
     */
    protected void fillValuesToPreparedStatementWithMapping(final PreparedStatement ps, final DataRow row,
        final FillProperties fillProperties) throws SQLException {

        final int[] columnMaping = fillProperties.getColumnMapping();
        final KNIME2DBTypeConverter[] knime2DBTypeConverters = fillProperties.getKnime2DBConverters();

        for (int i = 0; i < columnMaping.length; i++) {
            final DataCell cell = row.getCell(columnMaping[i]);
            knime2DBTypeConverters[i].writeValue(ps, i + 1, cell);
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
            executionData.getConnection().commit();
        }
    }

    /**
     * Rollbacks with error handling and logging.
     *
     * @param executionData the properties of execution
     * @throws SQLException if a database throws an exception
     */
    protected void rollBack(final ExecutionData executionData) throws SQLException {
        final boolean autoCommit = executionData.getAutoCommit();
        try {
            executionData.getConnection().rollback();
            LOGGER.debug("Rollback complete transaction with auto commit=" + autoCommit);
        } catch (Throwable ex) {
            LOGGER.info("Failed rollback after db exception with auto commit=" + autoCommit + ". Rollback error: "
                + ex.getMessage(), ex);
        }
    }

    /**
     * Handles errors based on FailOnError state.
     *
     * @param executionData the properties of execution
     * @param exception the SQLException that threw
     * @param errorMsg the error message to log and add to result
     * @param dmlResult the result of execution, add the warnings to it
     * @throws SQLException if a database throws an exception
     */
    protected void handleErrors(final ExecutionData executionData, final SQLException exception, final String errorMsg,
        final DefaultDMLResult dmlResult) throws SQLException {

        showAndStoreWarning(errorMsg, dmlResult);

        if (executionData.isFailOnError()) {
            rollBack(executionData);
            throw new SQLException(errorMsg, exception);
        } else {
            executionData.getConnection().commit();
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

        private final PreparedStatement m_preparedStatement;

        private final PreparedStatement m_insertMergeStatement;

        /**
         * Constructor for class BatchStatements.
         *
         * @param preparedStatement
         * @param insertMergeStatement
         */
        BatchStatements(final PreparedStatement preparedStatement, final PreparedStatement insertMergeStatement) {
            m_preparedStatement = preparedStatement;
            m_insertMergeStatement = insertMergeStatement;
        }

        /**
         * Gets the prepared statement.
         *
         * @return the {@link PreparedStatement} object
         */
        public PreparedStatement getPreparedStatement() {
            return m_preparedStatement;
        }

        /**
         * Gets the insert prepared statement for merge statement.
         *
         * @return the {@link PreparedStatement} object
         */
        public PreparedStatement getInsertForMergePreparedStatement() {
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
