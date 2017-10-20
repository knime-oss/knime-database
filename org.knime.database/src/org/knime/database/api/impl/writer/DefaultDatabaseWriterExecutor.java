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

package org.knime.database.api.impl.writer;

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
import org.knime.database.api.DMLResult;
import org.knime.database.api.impl.DefaultDMLResult;
import org.knime.database.core.AutoSetAutoCommit;
import org.knime.database.types.KNIME2DBTypeConverter;

/**
 * This is the default executor implementation for DBwriter.
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDatabaseWriterExecutor {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDatabaseWriterExecutor.class);

    /**
     * @param executionData
     * @param fillProperties
     * @param dmlStatusAndWarningSender
     * @return DMLResult
     * @throws SQLException
     * @throws CanceledExecutionException
     * @throws ExecutionException
     */
    public DMLResult execute(final ExecutionData executionData, final FillProperties fillProperties,
                final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender)
                throws SQLException, CanceledExecutionException, ExecutionException  {
        Connection connection = executionData.getConnection();

        try(AutoSetAutoCommit autoSetConnection = new AutoSetAutoCommit(connection, false);
            PreparedStatement ps = executionData.createPreparedStatementFromStatement();
            PreparedStatement psMergeInsert = executionData.isMerge() ?
                            executionData.createInsertPreparedStatementFromInsertForMergeStatement() : null) {

            DMLResult dmlResult;

            if (executionData.isBatchMode()) {
                dmlResult = executeBatch(executionData, fillProperties, dmlStatusAndWarningSender);
            }else {
                dmlResult = executeSingle(executionData, fillProperties, dmlStatusAndWarningSender);
            }
            return dmlResult;
        }
    }

    @SuppressWarnings("resource") // resources are in ExecutionData and closed in the execute method
    private DMLResult executeSingle(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender)
                throws SQLException, CanceledExecutionException, ExecutionException {

        DefaultDMLResult dmlResult = new DefaultDMLResult();
        PreparedStatement ps = executionData.getPreparedStatement();
        RowInput rowInput = fillProperties.getRowInput();
        ExecutionMonitor exec = executionData.getExecutionMonitor();

        DataRow row;
        try {
            while ((row = rowInput.poll()) != null) {
                try {
                    exec.checkCanceled();
                    fillValuesToPreparedStatementWithMapping(ps, row, fillProperties);
                    int result = ps.executeUpdate();

                    if (executionData.isMerge() && result == 0) {
                        PreparedStatement psInsertForMerge = executionData.getInsertForMergePreparedStatement();
                        fillValuesToPreparedStatementWithMapping(psInsertForMerge, row, fillProperties);
                        result = psInsertForMerge.executeUpdate();
                    }

                    dmlStatusAndWarningSender.sendStatusToListeners(row, result);
                }catch(CanceledExecutionException e) {
                    rollBackOrCommitBasedOnFailOnError(executionData);
                    throw e;
                }catch(SQLException e) {
                    String errorMsg = "Error while adding row #(" + row.getKey() + "), reason: " + e.getMessage();
                    errorHandlingWithDMLWarningSend(executionData,e,errorMsg, dmlStatusAndWarningSender,dmlResult);
                }
            }
        }catch (InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
        }
        return dmlResult;
    }

    @SuppressWarnings("resource") // resources are in ExecutionData and closed in the execute method
    private DMLResult executeBatch(final ExecutionData executionData, final FillProperties fillProperties,
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender)
                throws SQLException, CanceledExecutionException, ExecutionException {

        DefaultDMLResult dmlResult = new DefaultDMLResult();

        PreparedStatement ps = executionData.getPreparedStatement();
        RowInput rowInput = fillProperties.getRowInput();
        ExecutionMonitor exec = executionData.getExecutionMonitor();

        int batchSize = executionData.getBatchSize();

        DataRow row;
        List<DataRow> cachedDataRows = new ArrayList<>();
        int count = 0;
        try {
            while ((row = rowInput.poll()) != null) {
                try {
                    exec.checkCanceled();
                    fillValuesToPreparedStatementWithMapping(ps, row, fillProperties);
                    cachedDataRows.add(row);
                    ps.addBatch();
                    count++;

                    if (batchSize == count) {
                        try {
                            executeBatchAndSendStatuses(executionData, fillProperties, cachedDataRows,
                                dmlStatusAndWarningSender);
                        }finally {
                            cachedDataRows.clear();
                            count = 0;
                        }
                    }
                }catch(CanceledExecutionException e) {
                    rollBackOrCommitBasedOnFailOnError(executionData);
                    throw e;
                }catch(SQLException e) {
                    String errorMsg = "Error while adding rows #" + (count - executionData.getBatchSize()) +
                                      " - #" + count+ ", reason: " + e.getMessage();
                    errorHandlingWithDMLWarningSend(executionData,e,errorMsg, dmlStatusAndWarningSender, dmlResult);
                }
            }

            executeLeftOverRows(executionData,fillProperties,cachedDataRows,count,dmlStatusAndWarningSender,dmlResult);

        }catch (InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
        }
        return dmlResult;
    }

    @SuppressWarnings("resource") // resources are in ExecutionData and closed in the execute method
    private void executeBatchAndSendStatuses(final ExecutionData executionData,final FillProperties fillProperties,
        final List<DataRow> cachedDataRows, final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender)
                throws SQLException {

        int[] results = null;
        PreparedStatement ps = executionData.getPreparedStatement();
        try {
            results = ps.executeBatch();

            if (executionData.isMerge()) {
                PreparedStatement psInsert = executionData.getInsertForMergePreparedStatement();
                results = executeInsertForNonUpdatedRows(psInsert, fillProperties, cachedDataRows, results);
            }

            dmlStatusAndWarningSender.sendStatusesToListeners(cachedDataRows, results, null);
        } catch (SQLException e) {
            if (e instanceof BatchUpdateException) {
                results = ((BatchUpdateException)e).getUpdateCounts();
            }
            dmlStatusAndWarningSender.sendStatusesToListeners(cachedDataRows, results, e);
            throw e;
        }

    }

    private int[] executeInsertForNonUpdatedRows(final PreparedStatement psInsert, final FillProperties fillProperties,
        final List<DataRow> cachedDataRows, final int[] results) throws SQLException {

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

    private void executeLeftOverRows(final ExecutionData executionData, final FillProperties fillProperties,
        final List<DataRow> cachedDataRows, final Integer count,
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender, final DefaultDMLResult dmlResult)
                throws SQLException, CanceledExecutionException {

        try {
            executionData.getExecutionMonitor().checkCanceled();
            if (count != 0) {
                executeBatchAndSendStatuses(executionData, fillProperties, cachedDataRows, dmlStatusAndWarningSender);
            }
        }catch (CanceledExecutionException e) {
            throw e;
        }catch(SQLException sqlException) {
            String errorMsg = "Error while adding rows #" + (count - executionData.getBatchSize()) +
                              " - #" + count+ ", reason: " + sqlException.getMessage();
            errorHandlingWithDMLWarningSend(executionData,sqlException,errorMsg, dmlStatusAndWarningSender,dmlResult);
        }
    }


    private void fillValuesToPreparedStatementWithMapping(final PreparedStatement ps, final DataRow row,
        final FillProperties fillProperties) throws SQLException {

        int[] columnMaping = fillProperties.getColumnMapping();
        KNIME2DBTypeConverter[] knime2DBTypeConverters = fillProperties.getKnime2DBConverterArray();

        for (int i = 0; i < columnMaping.length; i++) {
            final DataCell cell = row.getCell(columnMaping[i]);
            knime2DBTypeConverters[i].writeValue(ps, i + 1, cell);
        }
    }

    private void rollBackOrCommitBasedOnFailOnError(final ExecutionData executionData) throws SQLException {
        if(executionData.isFailOnError()) {
            rollBack(executionData);
        }else{
            executionData.getConnection().commit();
        }
    }

    private void rollBack(final ExecutionData executionData) throws SQLException {
        final boolean autoCommit = executionData.getAutoCommit();
        try {
            executionData.getConnection().rollback();
            LOGGER.debug("Rollback complete transaction with auto commit=" + autoCommit);
        } catch (Throwable ex) {
            LOGGER.info("Failed rollback after db exception with auto commit=" + autoCommit
                + ". Rollback error: " + ex.getMessage(), ex);
        }
    }

    private void errorHandlingWithDMLWarningSend(final ExecutionData executionData, final SQLException exception,
        final String errorMsg, final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender,
        final DefaultDMLResult dmlResult) throws SQLException {

        LOGGER.info(errorMsg);
        dmlStatusAndWarningSender.sendWarningToListeners(errorMsg, exception);
        dmlResult.addWarning(errorMsg);

        if (executionData.isFailOnError()) {
            rollBack(executionData);
            throw new SQLException(errorMsg, exception);
        }
    }

}
