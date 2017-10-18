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
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Stack;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.DBWriter;
import org.knime.database.api.DMLResult;
import org.knime.database.api.DMLStatus;
import org.knime.database.api.DMLStatusListener;
import org.knime.database.api.DMLWarningListener;
import org.knime.database.api.DeleteParameters;
import org.knime.database.api.InsertParameters;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.MergeParameters;
import org.knime.database.api.UpdateParameters;
import org.knime.database.api.impl.DefaultDMLResult;
import org.knime.database.api.impl.DefaultDMLStatus;
import org.knime.database.api.impl.DefaultDMLWarning;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.core.AutoSetAutoCommit;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.types.KNIME2DBTypeConverter;
import org.knime.database.types.registry.DBTypeConverterRegistry;


/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBWriter implements DBWriter {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBWriter.class);

    private ConnectionProvider m_connectionProvider;
    private DBTypeConverterRegistry m_dbTypeConverterRegistry;
    private KNIMEDBProperties m_knimedbProperties;
    private DMLMethodCreator m_dmlMethodCreator;

    final List<DMLStatusListener> m_dmlStatusListenerList = new ArrayList<>();
    final List<DMLWarningListener> m_dmlWarningListenerList = new ArrayList<>();

    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param dbTypeConverterRegistry
     * @param dmlMethodCreator
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties, final DBTypeConverterRegistry dbTypeConverterRegistry, final DMLMethodCreator dmlMethodCreator ) {
        super();
        m_connectionProvider = connectionProvider;
        m_knimedbProperties = knimedbProperties;
        m_dbTypeConverterRegistry = dbTypeConverterRegistry;
        m_dmlMethodCreator = dmlMethodCreator;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addStatusListener(final DMLStatusListener listener) {
        m_dmlStatusListenerList.add(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addWarningListener(final DMLWarningListener listener) {
        m_dmlWarningListenerList.add(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult insert(final ExecutionMonitor exec, final DBSchemaObject table, final InsertParameters params) throws SQLException, CanceledExecutionException, ExecutionException {
        Connection connection = m_connectionProvider.getConnection();

        exec.setMessage("Start writing rows in database...");
        final RowInput rowInput = params.getRowInput();
        final DataTableSpec dataTableSpec = rowInput.getDataTableSpec();
        final boolean failOnError = params.failOnError();
        final int batchSize = params.batchSize();

        FillProperties fillProperties = new FillProperties(m_dbTypeConverterRegistry, m_knimedbProperties, rowInput);

        String insertStmt = m_dmlMethodCreator.createInsertStatement(table, dataTableSpec.getColumnNames());
        ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, insertStmt);

        DMLResult dmlResult = executeToDatabaseWithBatchSupport(executionData, fillProperties);

        return dmlResult;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult update(final ExecutionMonitor exec, final DBSchemaObject table, final UpdateParameters params)throws SQLException, CanceledExecutionException, ExecutionException {
        Connection connection = m_connectionProvider.getConnection();

        exec.setMessage("Start updating rows in database...");
        final RowInput rowInput = params.getRowInput();
        final boolean failOnError = params.failOnError();
        final int batchSize = params.batchSize();

        final String[] setColumns = params.setColumns();
        final String[] whereColumns = params.whereColumns();
        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        FillProperties fillProperties = new FillProperties(m_dbTypeConverterRegistry, m_knimedbProperties, rowInput, columns);

        final String stmtUpdate = m_dmlMethodCreator.createUpdateStatement(table, setColumns, whereColumns);
        ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, stmtUpdate);

        DMLResult dmlResult = executeToDatabaseWithBatchSupport(executionData, fillProperties);
        return dmlResult;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult merge(final ExecutionMonitor exec, final DBSchemaObject table, final MergeParameters params) throws SQLException, CanceledExecutionException, ExecutionException {
        Connection connection = m_connectionProvider.getConnection();

        exec.setMessage("Start merging rows in database...");
        final RowInput rowInput = params.getRowInput();
        final boolean failOnError = params.failOnError();
        final int batchSize = params.batchSize();

        final String[] setColumns = params.setColumns();
        final String[] whereColumns = params.whereColumns();
        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        FillProperties fillProperties = new FillProperties(m_dbTypeConverterRegistry, m_knimedbProperties, rowInput, columns);

        final String stmtUpdate = m_dmlMethodCreator.createUpdateStatement(table, setColumns, whereColumns);
        final String stmtInsert = m_dmlMethodCreator.createInsertStatement(table, columns);
        ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, stmtUpdate, stmtInsert);

        DMLResult dmlResult = executeToDatabaseWithBatchSupport(executionData, fillProperties);
        return dmlResult;
    }

    /**
     * {@inheritDoc}
     * @throws Exception
     */
    @Override
    public DMLResult delete(final ExecutionMonitor exec, final DBSchemaObject table, final DeleteParameters params)  throws SQLException, CanceledExecutionException, ExecutionException {
        Connection connection = m_connectionProvider.getConnection();

        exec.setMessage("Start deleting rows in database...");
        final RowInput rowInput = params.getRowInput();
        final boolean failOnError = params.failOnError();
        final int batchSize = params.batchSize();

        final String[] whereColumns = params.whereColumns();
        FillProperties fillProperties = new FillProperties(m_dbTypeConverterRegistry, m_knimedbProperties, rowInput, whereColumns );

        final String deleteStmt = m_dmlMethodCreator.createDeleteStatement(table, whereColumns);
        ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, deleteStmt);

        DMLResult dmlResult = executeToDatabaseWithBatchSupport(executionData, fillProperties);
        return dmlResult;
    }

    private DMLResult executeToDatabaseWithBatchSupport(final ExecutionData executionData, final FillProperties fillProperties) throws SQLException, CanceledExecutionException, ExecutionException {
        DMLResult dmlResult;
        Connection connection = executionData.getConnection();
        try(AutoSetAutoCommit autoSetConnection = new AutoSetAutoCommit(connection, false);
            PreparedStatement ps = executionData.createPreparedStatementFromStatement();
            PreparedStatement psMergeInsert = executionData.isMerge() ? executionData.createInsertPreparedStatementFromInsertForMergeStatement() : null;   ){

            dmlResult = executeAllRowsWithBatchAndMergeSupport(executionData, fillProperties);
            connection.commit();

        }

        return dmlResult;
    }

    private DMLResult executeAllRowsWithBatchAndMergeSupport(final ExecutionData executionData, final FillProperties fillProperties) throws SQLException, CanceledExecutionException, ExecutionException {

        PreparedStatement ps = executionData.getPreparedStatement();
        RowInput rowInput = fillProperties.getRowInput();
        AtomicInteger count = new AtomicInteger();
        AtomicInteger batchAdded = new AtomicInteger();
        DefaultDMLResult dmlResult = new DefaultDMLResult();

        List<DataRow> cachedDataRows = new ArrayList<>();
        DataRow row;
        try {
            while ((row = rowInput.poll()) != null) {
                try {
                    cachedDataRows = processARowWithBatchAndMergeSupport(executionData, fillProperties, count, batchAdded, cachedDataRows, row);
                }catch (CanceledExecutionException e) {
                    rollBackOrCommitBasedOnFailOnError(executionData);
                    throw e;
                }catch(SQLException sqlException) {
                    String errorMsg = addErrorMessage(executionData, count.intValue(), row, sqlException);
                    errorHandlingWithDMLWarningSend(executionData, dmlResult, sqlException, errorMsg);
                }
            }

            if (executionData.isBatchMode()) {
                executeLeftOverRows(executionData, fillProperties, batchAdded, cachedDataRows, count, dmlResult);
            }
        }catch(InterruptedException e) {
            rollBackOrCommitBasedOnFailOnError(executionData);
            throw new ExecutionException(e);
        }

        return dmlResult;
    }


    private List<DataRow> processARowWithBatchAndMergeSupport(final ExecutionData executionData, final FillProperties fillProperties, final AtomicInteger count,
                                                 final AtomicInteger batchAdded, final List<DataRow> cachedDataRows, final DataRow row) throws CanceledExecutionException, SQLException {

        PreparedStatement ps = executionData.getPreparedStatement();
        executionData.getExecutionMonitor().checkCanceled();
        int batchSize = executionData.getBatchSize();

        count.incrementAndGet();
        fillValuesToPreparedStatementWithMapping(ps, row, fillProperties);

        if (executionData.isBatchMode()) {
            ps.addBatch();
            cachedDataRows.add(batchAdded.intValue(), row);
            if (canExecuteBatchWithIncrease(batchSize, batchAdded)) {
                executeBatchAndSendStatusesWithMergeSupportAndTruncateCacheDataRows(executionData, fillProperties, cachedDataRows);
            }
        } else {
            executeSingleRowAndSendStatusWithMergeSupport(ps, executionData, fillProperties, row);
        }
        return cachedDataRows;
    }

    private boolean canExecuteBatchWithIncrease(final Integer batchSize, final AtomicInteger batchAdded) {
        batchAdded.incrementAndGet();
        if (batchSize == batchAdded.intValue()) {
            batchAdded.set(0);
            return true;
        }
        return false;
    }

    private void fillValuesToPreparedStatementWithMapping(final PreparedStatement ps, final DataRow row, final FillProperties fillProperties) throws SQLException {
        int[] columnMaping = fillProperties.getColumnMapping();
        KNIME2DBTypeConverter[] knime2DBTypeConverters = fillProperties.getKnime2DBConverterArray();

        for (int i = 0; i < columnMaping.length; i++) {
            final DataCell cell = row.getCell(columnMaping[i]);
            knime2DBTypeConverters[i].writeValue(ps, i + 1, cell);
        }
    }

    private void executeBatchAndSendStatusesWithMergeSupportAndTruncateCacheDataRows(final ExecutionData executionData, final FillProperties fillProperties, final List<DataRow> cachedDataRows) throws SQLException {
        PreparedStatement ps = executionData.getPreparedStatement();
        int[] results = null;
        try {
            results = ps.executeBatch();

            if (executionData.isMerge()) {
                PreparedStatement psInsert = executionData.getInsertForMergePreparedStatement();
                executeInsertForNonUpdatedRowsAndUpdateResults(psInsert, fillProperties, cachedDataRows, results);
            }

            sendToDMLStatusListeners(results, cachedDataRows, null);
        }catch(SQLException e) {
            final Stack<SQLException> exceptions = new Stack<>();
            if (e instanceof BatchUpdateException) {
                results = ((BatchUpdateException) e).getUpdateCounts();
                e = e.getNextException();
                e.forEach( ex -> { exceptions.add((SQLException)ex); } );

                if (exceptions.size() != getFailedRowNumber(results)) {
                    exceptions.clear();
                }

            }
            sendToDMLStatusListeners(results, cachedDataRows, exceptions);
            throw e;
        }finally {
            cachedDataRows.clear();
        }
    }

    private Integer getFailedRowNumber(final int[] results) {
        int count = 0;
        for (int i=0;i<results.length;i++) {
            if (results[i] == Statement.EXECUTE_FAILED) {
                count++;
            }
        }
        return count;

    }

    private void executeInsertForNonUpdatedRowsAndUpdateResults(final PreparedStatement psInsert, final FillProperties fillProperties, final List<DataRow> cachedDataRows,
                                                                final int[] results) throws SQLException {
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
    }

    private DataCellGroup getDataCellGroupFromWhereAndSetColumns(final FillProperties fillProperties, final List<DataRow>  cachedDataRows, final int currentRowIdx) {
        int dataLenght = fillProperties.getColumnMapping().length;
        DataCell[] dataCells = new DataCell[dataLenght];
        for (int j = 0; j < dataLenght; j++) {
            dataCells[j] = cachedDataRows.get(currentRowIdx).getCell(j);
        }
        DataCellGroup dataCellGroup = new DataCellGroup(dataCells);
        return dataCellGroup;
    }

    private void executeSingleRowAndSendStatusWithMergeSupport(final PreparedStatement ps, final ExecutionData executionData, final FillProperties fillProperties,
                                                               final DataRow row) throws SQLException {
        int result = ps.executeUpdate();
        if (executionData.isMerge() && result == 0) {
            PreparedStatement psInsertForMerge = executionData.getInsertForMergePreparedStatement();
            result = insertExecuteAndReturnOne(psInsertForMerge,fillProperties, row);
        }
        sendSingleStatusToStatusListeners(row,result);
    }

    private int insertExecuteAndReturnOne(final PreparedStatement psInsertForMerge, final FillProperties fillProperties, final DataRow row) throws SQLException {
        fillValuesToPreparedStatementWithMapping(psInsertForMerge, row, fillProperties);
        psInsertForMerge.executeUpdate();
        return 1;
    }

    private void executeLeftOverRows(final ExecutionData executionData, final FillProperties fillProperties,
        final AtomicInteger batchAdded, final List<DataRow> cachedDataRows, final AtomicInteger count, final DefaultDMLResult dmlResult) throws SQLException, CanceledExecutionException {
        try {
            executionData.getExecutionMonitor().checkCanceled();
            if (isAnythingLeftInBatch(batchAdded)) {
                executeBatchAndSendStatusesWithMergeSupportAndTruncateCacheDataRows(executionData, fillProperties, cachedDataRows);
                batchAdded.set(0);
            }
        }catch (CanceledExecutionException e) {
            throw e;
        }catch(SQLException sqlException) {
            String errorMsg = "Error while adding rows #" + (count.intValue() - executionData.getBatchSize()) + " - #" + count.intValue()
            + ", reason: " + sqlException.getMessage();
            errorHandlingWithDMLWarningSend(executionData, dmlResult, sqlException , errorMsg);
        }
    }

    private boolean isAnythingLeftInBatch(final AtomicInteger batchAdded) {
        return batchAdded.intValue() != 0;
    }

    private void errorHandlingWithDMLWarningSend(final ExecutionData executionData, final DefaultDMLResult dmlResult, final SQLException exception,
                               final String errorMsg) throws SQLException {

        LOGGER.info(errorMsg);
        sendDMLWarningListener(errorMsg, exception);
        dmlResult.addWarning(errorMsg);

        if (executionData.isFailOnError()) {
            rollBack(executionData);
            throw new SQLException(errorMsg, exception);
        }
    }

    private String addErrorMessage(final ExecutionData executionData, final int count, final DataRow row, final Throwable t) {
        String errorMsg;
        if (executionData.isBatchMode()) {
            errorMsg = "Error while adding rows #" + (count - executionData.getBatchSize()) + " - #" + count
                + ", reason: " + t.getMessage();
        } else {
            errorMsg = "Error while adding row #" + count + " (" + row.getKey() + "), reason: "
                + t.getMessage();
        }
        return errorMsg;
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

    private void rollBackOrCommitBasedOnFailOnError(final ExecutionData executionData) throws SQLException {
        if(executionData.isFailOnError()) {
            rollBack(executionData);
        }else{
            executionData.getConnection().commit();
        }
    }

    private void sendToDMLStatusListeners(final int[] results, final List<DataRow> cachedDataRows, final Stack<SQLException> sqlExceptions) throws SQLException {
          int dataSize = cachedDataRows.size();
          DMLStatus[] dmlStatusArray = new DMLStatus[dataSize];
          for (int i=0; i<dataSize; i++) {
              if (results!=null && results.length == dataSize) {
                  dmlStatusArray[i] = getDMLStatusFromResult(results[i], cachedDataRows.get(i), sqlExceptions);
              }else {
                  //TODO check message
                  dmlStatusArray[i] = new DefaultDMLStatus(cachedDataRows.get(i), new SQLException("Something happened while batch insert, some rows could be executed."));
              }
          }
          sendToDMLStatusListeners(dmlStatusArray);
    }

    private DefaultDMLStatus getDMLStatusFromResult(final int result, final DataRow cachedDataRow, final Stack<SQLException> sqlExceptions ) {
        if (result == java.sql.Statement.EXECUTE_FAILED) {
            if (sqlExceptions.empty()) {
                //TODO check message
                return new DefaultDMLStatus(cachedDataRow, result, new SQLException("Batch execution failed on this row.") );
            }else {
                return new DefaultDMLStatus(cachedDataRow, result, sqlExceptions.pop());

            }
        } else {
            return new DefaultDMLStatus(cachedDataRow, result);
        }
    }

    private void sendSingleStatusToStatusListeners(final DataRow row, final int result) {
        DMLStatus[] dmlStatus = {new DefaultDMLStatus(row, result)};
        sendToDMLStatusListeners(dmlStatus);
    }

    private void sendToDMLStatusListeners(final DMLStatus[] dmlStatusArray) {
          for (DMLStatusListener dmlStatusListener : m_dmlStatusListenerList) {
              dmlStatusListener.accept(dmlStatusArray);
          }
    }

    private void sendDMLWarningListener(final String warning, final SQLException sqlException) {
        for (DMLWarningListener dmlWarningListener : m_dmlWarningListenerList) {
            dmlWarningListener.accept(new DefaultDMLWarning(warning, sqlException));
        }
    }

}
