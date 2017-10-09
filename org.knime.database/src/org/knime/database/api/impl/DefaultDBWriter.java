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
package org.knime.database.api.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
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
import org.knime.database.connection.DBConnectionManager;
import org.knime.database.core.AutoSetAutoCommit;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.types.KNIME2DBTypeConverter;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;


/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBWriter implements DBWriter {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBWriter.class);

    private DBConnectionManager m_dbConnectionManager;
    private DBTypeConverterRegistry m_dbTypeConverterRegistry;
    private KNIMEDBProperties m_knimeDbProps;
    private DMLMethodCreator m_dmlMethodCreator;

    final List<DMLStatusListener> m_dmlStatusListenerList = new ArrayList<>();
    final List<DMLWarningListener> m_dmlWarningListenerList = new ArrayList<>();

    /**
     * @param dbConnectionManager
     * @param knimeDbProps
     * @param dbTypeConverterRegistry
     * @param dmlMethodCreator
     */
    public DefaultDBWriter(final DBConnectionManager dbConnectionManager, final KNIMEDBProperties knimeDbProps, final DBTypeConverterRegistry dbTypeConverterRegistry, final DMLMethodCreator dmlMethodCreator ) {
        super();
        m_dbConnectionManager = dbConnectionManager;
        m_knimeDbProps = knimeDbProps;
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
     * @throws Exception
     */
    @Override
    public DMLResult insert(final ExecutionMonitor exec, final DBSchemaObject table, final InsertParameters params) throws Exception {
        Connection connection = m_dbConnectionManager.getConnection();

        exec.checkCanceled();
        exec.setMessage("Start writing rows in database...");
        final RowInput rowInput = params.getRowInput();
        final DataTableSpec dataTableSpec = rowInput.getDataTableSpec();
        final boolean failOnError = params.failOnError();
        final int batchSize = params.batchSize();

        FillProperties fillProperties = new DefaultDBWriter.FillProperties(m_dbTypeConverterRegistry, m_knimeDbProps, rowInput);

        String insertStmt = m_dmlMethodCreator.createInsertStatement(table.getName(), dataTableSpec.getColumnNames());
        ExecutionData executionData = new DefaultDBWriter.ExecutionData(connection, batchSize, failOnError, insertStmt);

        DefaultDMLResult dmlResult = new DefaultDMLResult();

        executeToDatabaseWithBatchSupport(executionData, fillProperties,dmlResult);

        return dmlResult;
    }

    /**
     * {@inheritDoc}
     * @throws Exception
     */
    @Override
    public DMLResult update(final ExecutionMonitor exec, final DBSchemaObject table, final UpdateParameters params)throws Exception {
        Connection connection = m_dbConnectionManager.getConnection();

        exec.checkCanceled();
        exec.setMessage("Start updating rows in database...");
        final RowInput rowInput = params.getRowInput();
        final boolean failOnError = params.failOnError();
        final int batchSize = params.batchSize();

        final String[] setColumns = params.setColumns();
        final String[] whereColumns = params.whereColumns();
        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        FillProperties fillProperties = new DefaultDBWriter.FillProperties(m_dbTypeConverterRegistry, m_knimeDbProps, rowInput, columns);

        final String stmtUpdate = m_dmlMethodCreator.createUpdateStatement(table.getName(), setColumns, whereColumns);
        ExecutionData executionData = new DefaultDBWriter.ExecutionData(connection, batchSize, failOnError, stmtUpdate);

        DefaultDMLResult dmlResult = new DefaultDMLResult();

        executeToDatabaseWithBatchSupport(executionData, fillProperties,dmlResult);

        return dmlResult;
    }

    /**
     * {@inheritDoc}
     * @throws Exception
     */
    @Override
    public DMLResult merge(final ExecutionMonitor exec, final DBSchemaObject table, final MergeParameters params) throws Exception {
        Connection connection = m_dbConnectionManager.getConnection();

        exec.checkCanceled();
        exec.setMessage("Start merging rows in database...");
        final RowInput rowInput = params.getRowInput();
        final boolean failOnError = params.failOnError();
        final int batchSize = params.batchSize();

        final String[] setColumns = params.setColumns();
        final String[] whereColumns = params.whereColumns();
        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        FillProperties fillProperties = new DefaultDBWriter.FillProperties(m_dbTypeConverterRegistry, m_knimeDbProps, rowInput, columns);

        final String stmtUpdate = m_dmlMethodCreator.createUpdateStatement(table.getName(), setColumns, whereColumns);
        final String stmtInsert = m_dmlMethodCreator.createInsertStatement(table.getName(), columns);
        ExecutionData executionData = new DefaultDBWriter.ExecutionData(connection, batchSize, failOnError, stmtUpdate, stmtInsert);

        DefaultDMLResult dmlResult = new DefaultDMLResult();

        executeToDatabaseWithBatchSupport(executionData, fillProperties,dmlResult);

        return dmlResult;
    }

    /**
     * {@inheritDoc}
     * @throws Exception
     */
    @Override
    public DMLResult delete(final ExecutionMonitor exec, final DBSchemaObject table, final DeleteParameters params) throws Exception {
        Connection connection = m_dbConnectionManager.getConnection();

        exec.checkCanceled();
        exec.setMessage("Start deleting rows in database...");
        final RowInput rowInput = params.getRowInput();
        final boolean failOnError = params.failOnError();
        final int batchSize = params.batchSize();

        final String[] whereColumns = params.whereColumns();
        FillProperties fillProperties = new DefaultDBWriter.FillProperties(m_dbTypeConverterRegistry, m_knimeDbProps, rowInput, whereColumns );

        final String deleteStmt = m_dmlMethodCreator.createDeleteStatement(table, whereColumns);
        ExecutionData executionData = new DefaultDBWriter.ExecutionData(connection, batchSize, failOnError, deleteStmt);

        DefaultDMLResult dmlResult = new DefaultDMLResult();

        executeToDatabaseWithBatchSupport(executionData, fillProperties,dmlResult);

        return dmlResult;
    }

    private void executeToDatabaseWithBatchSupport(final ExecutionData executionData, final FillProperties fillProperties, final DefaultDMLResult dmlResult) throws Exception {
        Connection connection = executionData.getConnection();
        try(AutoSetAutoCommit autoSetConnection = new AutoSetAutoCommit(connection, false)){

            LOGGER.debug("Create SQL statement as prepareStatement: " + executionData.getStatement());
            PreparedStatement ps = connection.prepareStatement(executionData.getStatement());
            executionData.setPreparedStatement(ps);

            if (executionData.isMerge()) {
                LOGGER.debug("Create SQL statement as prepareStatement: " + executionData.getInsertForMergeStatement());
                PreparedStatement psInsert = connection.prepareStatement(executionData.getInsertForMergeStatement());
                executionData.setInsertForMergePreparedStatement(psInsert);
            }
            AtomicInteger count = new AtomicInteger();
            AtomicInteger batchAdded = new AtomicInteger();

            DataRow[] cachedDataRows = iterateAndExecuteRowsWithBatchAndMergeSupport(executionData, fillProperties, batchAdded, count, dmlResult);

            if (executionData.isBatchMode()) {
                executeLeftOverRows(executionData, fillProperties, batchAdded, cachedDataRows, count, dmlResult);
            }

            connection.commit();

        }

    }

    private DataRow[] iterateAndExecuteRowsWithBatchAndMergeSupport(final ExecutionData executionData, final FillProperties fillProperties, final AtomicInteger batchAdded,
                                                                    final AtomicInteger count, final DefaultDMLResult dmlResult) throws Exception {

        PreparedStatement ps = executionData.getPreparedStatement();
        int batchSize = executionData.getBatchSize();
        RowInput rowInput = fillProperties.getRowInput();

        DataRow[] cachedDataRows = new DataRow[batchSize];
        DataRow row;
        while ((row = rowInput.poll()) != null) {
            try {
                count.incrementAndGet();
                fillValuesToPreparedStatementWithMapping(ps, row, fillProperties);

                if (executionData.isBatchMode()) {
                    ps.addBatch();
                    cachedDataRows[batchAdded.intValue()] = row;
                    if (canExecuteBatchWithIncrease(batchSize, batchAdded)) {
                        executeBatchAndSendStatusesWithMergeSupport(executionData, fillProperties, cachedDataRows);
                        cachedDataRows = new DataRow[batchSize];
                    }
                } else {
                    int result = ps.executeUpdate();
                    if (executionData.isMerge() && result == 0) {
                        PreparedStatement psInsertForMerge = executionData.getInsertForMergePreparedStatement();
                        result = insertExecuteAndReturnOne(psInsertForMerge,fillProperties, row);
                    }
                    sendSingleStatusToStatusListeners(row,result);
                }
            }catch(Throwable t) {
                String errorMsg = "";
                errorMsg = addErrorMessage(executionData, count.intValue(), row, t);

                dmlResult.addWarning(errorMsg);

                if (executionData.isFailOnError()) {
                    rollBack(executionData);
                    throw new Exception(errorMsg, t);
                }
            }
        }
        if (!executionData.getAutoCommit()) {
            executionData.getConnection().commit();
        }
        return cachedDataRows;
    }

    private void executeLeftOverRows(final ExecutionData executionData, final FillProperties fillProperties,
        final AtomicInteger batchAdded, final DataRow[] cachedDataRows, final AtomicInteger count, final DefaultDMLResult dmlResult) throws SQLException, Exception {
        try {
            if (isAnythingLeftInBatch(batchAdded)) {
                executeBatchAndSendStatusesWithMergeSupport(executionData, fillProperties, cachedDataRows);
                batchAdded.set(0);
            }
        }catch(Throwable t) {
            String errorMsg = "Error while adding rows #" + (count.intValue() - executionData.getBatchSize()) + " - #" + count.intValue()
            + ", reason: " + t.getMessage();

            LOGGER.warn(errorMsg);

            dmlResult.addWarning(errorMsg);

            if (executionData.isFailOnError()) {
                rollBack(executionData);
                throw new Exception(errorMsg, t);
            }
        }
    }

    private boolean isAnythingLeftInBatch(final AtomicInteger batchAdded) {
        return batchAdded.intValue() != 0;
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


    private int insertExecuteAndReturnOne(final PreparedStatement psInsertForMerge, final FillProperties fillProperties, final DataRow row) throws SQLException {
        fillValuesToPreparedStatementWithMapping(psInsertForMerge, row, fillProperties);
        psInsertForMerge.executeUpdate();
        return 1;
    }


    private void executeBatchAndSendStatusesWithMergeSupport(final ExecutionData executionData, final FillProperties fillProperties, final DataRow[] cachedDataRows) throws SQLException {
        PreparedStatement ps = executionData.getPreparedStatement();
        int[] results = ps.executeBatch();

        if (executionData.isMerge()) {
            PreparedStatement psInsert = executionData.getInsertForMergePreparedStatement();
            executeInsertForNonUpdatesRowsAndUpdateResults(psInsert, fillProperties, cachedDataRows, results);
        }

        sendToDMLStatusListeners(results, cachedDataRows);
    }

    private void executeInsertForNonUpdatesRowsAndUpdateResults(final PreparedStatement psInsert, final FillProperties fillProperties, final DataRow[] cachedDataRows,
                                                                final int[] results) throws SQLException {

        for (int i = 0; i < results.length; i++) {
            if (results[i] == 0) {
                fillValuesToPreparedStatementWithMapping(psInsert, cachedDataRows[i], fillProperties);
                psInsert.execute();
                results[i] = 1;
            }
        }
    }

    private boolean canExecuteBatchWithIncrease(final Integer batchSize, final AtomicInteger batchAdded) {
        batchAdded.incrementAndGet();
        if (batchSize == batchAdded.intValue()) {
            batchAdded.set(0);
            return true;
        }
        return false;
    }

    private void sendToDMLStatusListeners(final int[] results, final DataRow[] cachedDataRows) throws SQLException {
          DMLStatus[] dmlStatusArray = new DMLStatus[results.length];
          for (int i=0;i<results.length;i++) {
              dmlStatusArray[i] = new DefaultDMLStatus(cachedDataRows[i], results[i]);
              sendToDMLStatusListeners(dmlStatusArray);
          }
    }

    private void fillValuesToPreparedStatementWithMapping(final PreparedStatement ps, final DataRow row, final FillProperties fillProperties) throws SQLException {
        int[] columnMaping = fillProperties.getColumnMapping();
        KNIME2DBTypeConverter[] knime2DBTypeConverters = fillProperties.getKnime2DBConverterArray();

        for (int i = 0; i < columnMaping.length; i++) {
            final DataCell cell = row.getCell(columnMaping[i]);
            knime2DBTypeConverters[i].writeValue(ps, i + 1, cell);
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


    private static class FillProperties{

        private DBTypeConverterRegistry m_dbTypeConverterRegistry;
        private KNIMEDBProperties m_knimeDbProps;
        private int[] m_columnMapping;
        private KNIME2DBTypeConverter[] m_knime2DBConverterArray;
        private RowInput m_rowInput;

        /**Constructor for class ConverterProperties.
         * @param dbTypeConverterRegistry
         * @param knimeDbProps
         * @param rowInput
         * @param columns
         */
        public FillProperties(final DBTypeConverterRegistry dbTypeConverterRegistry, final KNIMEDBProperties knimeDbProps,
                              final RowInput rowInput, final String[] columns) {
            super();
            initCommonVariables(dbTypeConverterRegistry, knimeDbProps, rowInput);
            DataTableSpec dataTableSpec = m_rowInput.getDataTableSpec();
            m_columnMapping = getColumnsDataSpecMapping(columns,dataTableSpec);
            m_knime2DBConverterArray = getKnime2DBConverterArray(dataTableSpec, m_columnMapping);
        }

        /**Constructor for class ConverterProperties.
         * @param dbTypeConverterRegistry
         * @param knimeDbProps
         * @param rowInput
         */
        public FillProperties(final DBTypeConverterRegistry dbTypeConverterRegistry, final KNIMEDBProperties knimeDbProps, final RowInput rowInput) {
            super();
            initCommonVariables(dbTypeConverterRegistry, knimeDbProps, rowInput);
            DataTableSpec dataTableSpec = m_rowInput.getDataTableSpec();
            m_columnMapping = IntStream.range(1, dataTableSpec.getNumColumns()).toArray();
            m_knime2DBConverterArray = getKnime2DBConverterArray(dataTableSpec, m_columnMapping);
        }

        private void initCommonVariables(final DBTypeConverterRegistry dbTypeConverterRegistry, final KNIMEDBProperties knimeDbProps, final RowInput rowInput) {
            m_dbTypeConverterRegistry = dbTypeConverterRegistry;
            m_knimeDbProps = knimeDbProps;
            m_rowInput = rowInput;

        }

        /**
         * @return the columnMapping
         */
        public int[] getColumnMapping() {
            return m_columnMapping;
        }

        /**
         * @return the knime2DBConverterArray
         */
        public KNIME2DBTypeConverter[] getKnime2DBConverterArray() {
            return m_knime2DBConverterArray;
        }

        /**
         * @return the rowInput
         */
        public RowInput getRowInput() {
            return m_rowInput;
        }

        private int[] getColumnsDataSpecMapping(final String[] columns, final DataTableSpec dataTableSpec) {
            int columnsLength = columns.length;
            int[] columnsDataSpecMapping = new int[columnsLength];
            String[] columnNamesInDataSpec = dataTableSpec.getColumnNames();

            for (int i=0; i < columnsLength; i++) {
                String columnName = columns[i];
                if (!dataTableSpec.containsName(columnName)) {
                    throw new RuntimeException("column not find");
                }

                for (int j=0;j<columnNamesInDataSpec.length;j++) {
                    if (columnNamesInDataSpec[j].equals(columnName)) {
                        columnsDataSpecMapping[i] = j;
                        break;
                    }
                }
            }
            return columnsDataSpecMapping;
        }

        private KNIME2DBTypeConverterFactory[] getConverterFactoriesFromColumnMapping(final DataTableSpec dataTableSpec, final int[] columnMapping) {
            int columnMappingLength = columnMapping.length;
            KNIME2DBTypeConverterFactory[] knime2DBTypeConverterFactories = new KNIME2DBTypeConverterFactory[columnMappingLength];
            for(int i=0; i < columnMappingLength; i++) {
                DataColumnSpec cspec = dataTableSpec.getColumnSpec(columnMapping[i]);
                knime2DBTypeConverterFactories[i] = m_dbTypeConverterRegistry.getConverter(m_knimeDbProps, cspec.getType());
            }
            return knime2DBTypeConverterFactories;
        }

        private KNIME2DBTypeConverter[] getKnime2DBConverterArray(final DataTableSpec dataTableSpec, final int[] columnMapping) {
            KNIME2DBTypeConverterFactory[] knime2DBTypeConverterFactories = getConverterFactoriesFromColumnMapping(dataTableSpec, columnMapping);

            int columnLength = columnMapping.length;
            KNIME2DBTypeConverter[] knime2DBTypeConverters = new KNIME2DBTypeConverter[columnLength];
            for (int i=0; i < columnLength; i++) {
                final DataColumnSpec cspec = dataTableSpec.getColumnSpec(columnMapping[i]);
                knime2DBTypeConverters[i] = knime2DBTypeConverterFactories[i].getConverter(m_knimeDbProps, cspec.getType());
            }
            return knime2DBTypeConverters;
        }

    }


    private static class ExecutionData {

        private Connection m_connection;
        private String m_statement;
        private String m_insertForMergeStatement;
        private PreparedStatement m_preparedStatement;
        private PreparedStatement m_insertForMergePreparedStatement;
        private int m_batchSize;
        private boolean m_failOnError;

        public ExecutionData(final Connection connection, final int batchSize, final boolean failOnError, final String statement) {
            m_connection = connection;
            m_batchSize = batchSize;
            m_failOnError = failOnError;
            m_statement = statement;
        }

        public ExecutionData(final Connection connection, final int batchSize, final boolean failOnError, final String statement, final String mergeInsertStatement) {
            m_connection = connection;
            m_batchSize = batchSize;
            m_failOnError = failOnError;
            m_statement = statement;
            m_insertForMergeStatement = mergeInsertStatement;
        }

        /**
         * @return the statement
         */
        public String getStatement() {
            return m_statement;
        }

        /**
         * @return the insertForMergeStatement
         */
        public String getInsertForMergeStatement() {
            return m_insertForMergeStatement;
        }

        /**
         * @return the preparedStatement
         */
        public PreparedStatement getPreparedStatement() {
            return m_preparedStatement;
        }

        /**
         * @param preparedStatement the preparedStatement to set
         */
        public void setPreparedStatement(final PreparedStatement preparedStatement) {
            m_preparedStatement = preparedStatement;
        }

        /**
         * @return the insertForMergePreparedStatement
         */
        public PreparedStatement getInsertForMergePreparedStatement() {
            return m_insertForMergePreparedStatement;
        }

        /**
         * @param insertForMergePreparedStatement the insertForMergePreparedStatement to set
         */
        public void setInsertForMergePreparedStatement(final PreparedStatement insertForMergePreparedStatement) {
            m_insertForMergePreparedStatement = insertForMergePreparedStatement;
        }

        /**
         * @return the connection
         */
        public Connection getConnection() {
            return m_connection;
        }

        /**
         * @return the batchSize
         */
        public int getBatchSize() {
            return m_batchSize;
        }

        /**
         * @return the failOnError
         */
        public boolean isFailOnError() {
            return m_failOnError;
        }

        public boolean isMerge() {
            return m_insertForMergeStatement != null;
        }

        public boolean isBatchMode() {
            return m_batchSize > 1;
        }

        public boolean getAutoCommit() throws SQLException {
            return m_connection.getAutoCommit();
        }

    }


    /**
     *
     * @author Mor_Kalla
     */
    public interface DMLMethodCreator{

        /**
         * @param table
         * @param columnNames
         * @return the insert statement
         */
        public String createInsertStatement(final String table, final String[] columnNames);

        /**
         * @param whereColumns
         * @param setColumns
         * @param table
         * @return update statement
         */
        public String createUpdateStatement(final String table, final String[] setColumns, final String[] whereColumns);

        /**
         * @param table
         * @param whereColumns
         * @return the delete statement
         */
        public String createDeleteStatement(final DBSchemaObject table, final String[] whereColumns);
    }

}
