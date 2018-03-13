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
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.impl.dml.DefaultDMLResult;
import org.knime.database.datatype.converter.KNIME2DBTypeConverter;
import org.knime.database.util.closeable.AutoSetAutoCommit;

/**
 * This is the default executor implementation for DBwriter.
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDatabaseWriterExecutor {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDatabaseWriterExecutor.class);

    /**
     * Execute database data manipulation statement
     *
     * @param executionData - properties of execution
     * @param fillProperties - properties of prepared statement filling
     * @param dmlStatusSender - status and warning sender
     * @return DMLResult - result of execution
     * @throws SQLException - database error
     * @throws CanceledExecutionException - if the user is cancelled the execution
     * @throws ExecutionException - if something else happen during execution
     */
    @SuppressWarnings("resource") // closed in DefaultDBWriter
    public DMLResult execute(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusSender dmlStatusSender)
        throws SQLException, CanceledExecutionException, ExecutionException {
        Connection connection = executionData.getConnection();

        try (AutoSetAutoCommit autoSetConnection = new AutoSetAutoCommit(connection, false)) {

            DMLResult dmlResult;
            if (executionData.isBatchMode()) {
                dmlResult = executeInBatchMode(executionData, fillProperties, dmlStatusSender);
            } else {
                dmlResult = executeInSingleMode(executionData, fillProperties, dmlStatusSender);
            }

            connection.commit();

            return dmlResult;
        } catch (SQLException e) {
            return processErrorWhilePreparation(executionData, dmlStatusSender, e);
        }
    }

    private DMLResult processErrorWhilePreparation(final ExecutionData executionData,
        final DefaultDMLStatusSender dmlStatusSender, final SQLException e) throws SQLException {
        if (executionData.isFailOnError()) {
            throw e;
        } else {
            DefaultDMLResult dmlResult = new DefaultDMLResult();
            showAndStoreWarning("Error while preparation", dmlResult);
            return dmlResult;
        }
    }

    /**
     * Iterate through rows and execute in single mode
     *
     * @param executionData - properties of execution
     * @param fillProperties - properties of prepared statement filling
     * @param dmlStatusSender - status sender
     * @return result of execution
     * @throws SQLException - database error
     * @throws CanceledExecutionException - if the user is cancelled the execution
     * @throws ExecutionException - if something else happen during execution
     */
    protected DMLResult executeInSingleMode(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusSender dmlStatusSender)
        throws SQLException, CanceledExecutionException, ExecutionException {

        DefaultDMLResult dmlResult = new DefaultDMLResult();
        RowInput rowInput = fillProperties.getRowInput();
        ExecutionMonitor exec = executionData.getExecutionMonitor();

        DataRow row;
        try (PreparedStatement ps = executionData.createPreparedStatementFromStatement();
                PreparedStatement psMergeInsert = executionData.isMultiStepMerge()
                    ? executionData.createInsertPreparedStatementFromInsertForMergeStatement() : null) {

            while ((row = rowInput.poll()) != null) {
                try {
                    exec.checkCanceled();
                    fillValuesToPreparedStatementWithMapping(ps, row, fillProperties);
                    int result = ps.executeUpdate();

                    if (executionData.isMultiStepMerge() && result == 0 && psMergeInsert != null) {
                        fillValuesToPreparedStatementWithMapping(psMergeInsert, row, fillProperties);
                        result = psMergeInsert.executeUpdate();
                    }

                    dmlStatusSender.sendStatusToListeners(row, result);
                    if (isCommitNeededOnFailOnErrorAfterEveryExecution()) {
                        commitIfNotFailOnError(executionData);
                    }
                } catch (CanceledExecutionException e) {
                    rollBackOrCommitBasedOnFailOnError(executionData);
                    throw e;
                } catch (SQLException e) {
                    dmlStatusSender.sendStatusToListeners(row, 0, e);
                    String errorMsg = "Error while adding row #(" + row.getKey() + "), reason: " + e.getMessage();
                    errorHandling(executionData, e, errorMsg, dmlResult);
                }
            }
        } catch (InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
        }
        return dmlResult;
    }

    /**
     * Iterate through rows and execute in batch mode
     *
     * @param executionData - properties of execution
     * @param fillProperties - properties of prepared statement filling
     * @param dmlStatusSender - status sender
     * @return result of execution
     * @throws SQLException - database error
     * @throws CanceledExecutionException - if the user is cancelled the execution
     * @throws ExecutionException - if something else happen during execution
     */
    protected DMLResult executeInBatchMode(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusSender dmlStatusSender)
        throws SQLException, CanceledExecutionException, ExecutionException {

        DefaultDMLResult dmlResult = new DefaultDMLResult();

        RowInput rowInput = fillProperties.getRowInput();
        ExecutionMonitor exec = executionData.getExecutionMonitor();
        int batchSize = executionData.getBatchSize();

        DataRow row;
        List<DataRow> cachedDataRows = new ArrayList<>();
        int count = 0;
        try (PreparedStatement ps = executionData.createPreparedStatementFromStatement();
                PreparedStatement psMergeInsert = executionData.isMultiStepMerge()
                    ? executionData.createInsertPreparedStatementFromInsertForMergeStatement() : null) {

            BatchStatements batchStatements = new BatchStatements(ps, psMergeInsert);

            while ((row = rowInput.poll()) != null) {
                try {
                    exec.checkCanceled();
                    fillValuesToPreparedStatementWithMapping(ps, row, fillProperties);
                    cachedDataRows.add(row);
                    ps.addBatch();
                    count++;

                    if (batchSize == count) {
                        try {
                            executeBatchAndSendStatuses(batchStatements, fillProperties, cachedDataRows,
                                dmlStatusSender);
                            if (isCommitNeededOnFailOnErrorAfterEveryExecution()) {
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
                    String errorMsg = "Error while adding rows #" + (count - executionData.getBatchSize()) + " - #"
                        + count + ", reason: " + e.getMessage();
                    errorHandling(executionData, e, errorMsg, dmlResult);
                }
            }

            executeLeftOverRows(executionData, batchStatements, fillProperties, cachedDataRows, dmlStatusSender,
                dmlResult);

        } catch (InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
        }
        return dmlResult;
    }

    /**
     * @return if commit is needed after every execution to avoid full rollback in case of error
     */
    protected boolean isCommitNeededOnFailOnErrorAfterEveryExecution() {
        return false;
    }

    private void commitIfNotFailOnError(final ExecutionData executionData) throws SQLException {
        if (!executionData.isFailOnError()) {
            executionData.getConnection().commit();
        }
    }

    /**
     * Execute database data manipulation statement in batch mode and send statuses
     *
     * @param batchStatements - properties of execution
     * @param fillProperties - properties of prepared statement filling
     * @param cachedDataRows - rows to execute in batch mode
     * @param dmlStatusSender
     * @throws SQLException - database error
     */
    @SuppressWarnings("resource") // resources are in BatchStatements and closed in the execute method
    protected void executeBatchAndSendStatuses(final BatchStatements batchStatements,
        final FillProperties fillProperties, final List<DataRow> cachedDataRows,
        final DefaultDMLStatusSender dmlStatusSender) throws SQLException {

        int[] results = null;
        PreparedStatement ps = batchStatements.getPreparedStatement();
        try {
            results = ps.executeBatch();

            if (batchStatements.isMultiStepMerge()) {
                PreparedStatement psInsert = batchStatements.getInsertForMergePreparedStatement();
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
     * Inserts rows that hadn't been updated while batch execution in merge mode
     *
     * @param psInsert - {@link PreparedStatement} for merge insert
     * @param fillProperties - properties of prepared statement filling
     * @param cachedDataRows - rows that was executed in batch mode
     * @param results - result array before database execution
     * @return result array after database execution
     * @throws SQLException - database error
     */
    protected int[] executeInsertForNonUpdatedRows(final PreparedStatement psInsert,
        final FillProperties fillProperties, final List<DataRow> cachedDataRows, final int[] results)
        throws SQLException {

        Set<DataCellGroup> alreadyInsertedRowsInThisBatch = new HashSet<>();
        for (int i = 0; i < results.length; i++) {
            if (results[i] == 0) {
                DataCellGroup currentRowDataCellGroup =
                    getDataCellGroupFromWhereAndSetColumns(fillProperties, cachedDataRows, i);
                if (alreadyInsertedRowsInThisBatch.add(currentRowDataCellGroup)) {
                    fillValuesToPreparedStatementWithMapping(psInsert, cachedDataRows.get(i), fillProperties);
                    results[i] = psInsert.executeUpdate();
                }
            }
        }
        return results;
    }

    private DataCellGroup getDataCellGroupFromWhereAndSetColumns(final FillProperties fillProperties,
        final List<DataRow> cachedDataRows, final int currentRowIdx) {

        int dataLenght = fillProperties.getColumnMapping().length;
        DataCell[] dataCells = new DataCell[dataLenght];
        for (int j = 0; j < dataLenght; j++) {
            dataCells[j] = cachedDataRows.get(currentRowIdx).getCell(j);
        }
        DataCellGroup dataCellGroup = new DataCellGroup(dataCells);
        return dataCellGroup;
    }

    /**
     * Execute rows, which were not executed because the count is less than batch size in batch mode
     *
     * @param executionData - properties of execution
     * @param batchStatements
     * @param fillProperties - properties of prepared statement filling
     * @param cachedDataRows - rows that havent's executed yet
     * @param dmlStatusSender
     * @param dmlResult - result of execution
     * @throws SQLException - database error
     * @throws CanceledExecutionException - if the user is cancelled the execution
     */
    protected void executeLeftOverRows(final ExecutionData executionData, final BatchStatements batchStatements,
        final FillProperties fillProperties, final List<DataRow> cachedDataRows,
        final DefaultDMLStatusSender dmlStatusSender, final DefaultDMLResult dmlResult)
        throws SQLException, CanceledExecutionException {

        int count = cachedDataRows.size();
        try {
            executionData.getExecutionMonitor().checkCanceled();
            if (count != 0) {
                executeBatchAndSendStatuses(batchStatements, fillProperties, cachedDataRows, dmlStatusSender);
            }
        } catch (CanceledExecutionException e) {
            throw e;
        } catch (SQLException sqlException) {
            String errorMsg = "Error while adding rows #" + (count - executionData.getBatchSize()) + " - #" + count
                + ", reason: " + sqlException.getMessage();
            errorHandling(executionData, sqlException, errorMsg, dmlResult);
        }
    }

    /**
     * Fill {@link PreparedStatement} based on fillProperties from row
     *
     * @param ps - the preparedStatement to fill
     * @param row - the DataRow that contains the data
     * @param fillProperties - fillProperties with converters
     * @throws SQLException - database error
     */
    protected void fillValuesToPreparedStatementWithMapping(final PreparedStatement ps, final DataRow row,
        final FillProperties fillProperties) throws SQLException {

        int[] columnMaping = fillProperties.getColumnMapping();
        KNIME2DBTypeConverter[] knime2DBTypeConverters = fillProperties.getKnime2DBConverters();

        for (int i = 0; i < columnMaping.length; i++) {
            final DataCell cell = row.getCell(columnMaping[i]);
            knime2DBTypeConverters[i].writeValue(ps, i + 1, cell);
        }
    }

    /**
     * @param executionData - properties of execution
     * @throws SQLException - database error
     */
    protected void rollBackOrCommitBasedOnFailOnError(final ExecutionData executionData) throws SQLException {
        if (executionData.isFailOnError()) {
            rollBack(executionData);
        } else {
            executionData.getConnection().commit();
        }
    }

    /**
     * Rollback with error handling and logging.
     *
     * @param executionData - properties of execution
     * @throws SQLException - database error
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
     * Error handling based on fail on error
     *
     * @param executionData - properties of execution
     * @param exception - the SQLException that threw
     * @param errorMsg - the error message to log and add to result
     * @param dmlResult - the result of execution, add the warnings to it
     * @throws SQLException - database error
     */
    protected void errorHandling(final ExecutionData executionData, final SQLException exception,
        final String errorMsg, final DefaultDMLResult dmlResult) throws SQLException {

        showAndStoreWarning(errorMsg, dmlResult);

        if (executionData.isFailOnError()) {
            rollBack(executionData);
            throw new SQLException(errorMsg, exception);
        } else {
            executionData.getConnection().commit();
        }
    }

    private void showAndStoreWarning(final String errorMsg, final DefaultDMLResult dmlResult) {
        LOGGER.info(errorMsg);
        dmlResult.addWarning(errorMsg);
    }

    private static class BatchStatements {

        private final PreparedStatement m_preparedStatement;

        private final PreparedStatement m_insertMergeStatement;

        /**
         * Constructor for class BatchStatements.
         *
         * @param preparedStatement
         * @param insertMergeStatement
         */
        BatchStatements(final PreparedStatement preparedStatement,
            final PreparedStatement insertMergeStatement) {
            m_preparedStatement = preparedStatement;
            m_insertMergeStatement = insertMergeStatement;
        }

        /**
         * @return the preparedStatement
         */
        public PreparedStatement getPreparedStatement() {
            return m_preparedStatement;
        }

        /**
         * @return the insertMergeStatement
         */
        public PreparedStatement getInsertForMergePreparedStatement() {
            return m_insertMergeStatement;
        }

        /**
         * @return true if manual merge needed
         */
        public boolean isMultiStepMerge() {
            return m_insertMergeStatement != null;
        }

    }

}
