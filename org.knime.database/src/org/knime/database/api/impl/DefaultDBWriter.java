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

    private Connection m_connection;
    private DBTypeConverterRegistry m_dbTypeConverterRegistry;
    private KNIMEDBProperties m_knimeDbProps;
    private DMLMethodCreator m_dmlMethodCreator;

    final List<DMLStatusListener> m_dmlStatusListenerList = new ArrayList<>();
    final List<DMLWarningListener> m_dmlWarningListenerList = new ArrayList<>();

    /**
     * @param connection
     * @param knimeDbProps
     * @param dbTypeConverterRegistry
     * @param dmlMethodCreator
     */
    public DefaultDBWriter(final Connection connection, final KNIMEDBProperties knimeDbProps, final DBTypeConverterRegistry dbTypeConverterRegistry, final DMLMethodCreator dmlMethodCreator ) {
        super();
        m_connection = connection;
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
     * @throws InterruptedException
     * @throws SQLException
     */
    @Override
    public DMLResult insert(final ExecutionMonitor exec, final DBSchemaObject table, final InsertParameters params)
        throws CanceledExecutionException, InterruptedException, SQLException {
        exec.checkCanceled();
        exec.setMessage("Start writing rows in database...");
        final RowInput rowInput = params.getRowInput();
        final DataTableSpec dataTableSpec = rowInput.getDataTableSpec();

        final int[] fakeColumnMapping = IntStream.range(1, dataTableSpec.getNumColumns()).toArray();
        final KNIME2DBTypeConverter[] knime2DBTypeConverters = getKnime2DBConverterArray(dataTableSpec, fakeColumnMapping);

        final PreparedStatement ps = getInsertPreparedStatement(table, dataTableSpec.getColumnNames());
        executeToDatabaseWithBatch(ps, params.batchSize(), rowInput, fakeColumnMapping, knime2DBTypeConverters);

        return new DefaultDMLResult();
    }

    /**
     * {@inheritDoc}
     * @throws SQLException
     */
    @Override
    public DMLResult update(final ExecutionMonitor exec, final DBSchemaObject table, final UpdateParameters params)
        throws CanceledExecutionException, SQLException, InterruptedException {

        exec.checkCanceled();
        exec.setMessage("Start updating rows in database...");
        final RowInput rowInput = params.getRowInput();
        final DataTableSpec dataTableSpec = rowInput.getDataTableSpec();

        final String[] setColumns = params.setColumns();
        final String[] whereColumns = params.whereColumns();
        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        final int[] columnsDataSpecMapping = getColumnsDataSpecMapping(columns,dataTableSpec);
        final KNIME2DBTypeConverter[] knime2DBTypeConverters = getKnime2DBConverterArray(dataTableSpec, columnsDataSpecMapping);

        final PreparedStatement ps = getUpdatePreparedStatement(table, setColumns, whereColumns);
        executeToDatabaseWithBatch(ps, params.batchSize(), rowInput, columnsDataSpecMapping, knime2DBTypeConverters);

        return new DefaultDMLResult();
    }

    /**
     * {@inheritDoc}
     * @throws InterruptedException
     * @throws SQLException
     */
    @Override
    public DMLResult merge(final ExecutionMonitor exec, final DBSchemaObject table, final MergeParameters params) throws CanceledExecutionException, InterruptedException, SQLException {
        exec.checkCanceled();
        exec.setMessage("Start merging rows in database...");
        final RowInput rowInput = params.getRowInput();
        final DataTableSpec dataTableSpec = rowInput.getDataTableSpec();

        final String[] setColumns = params.setColumns();
        final String[] whereColumns = params.whereColumns();
        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        final int[] columnsDataSpecMapping = getColumnsDataSpecMapping(columns,dataTableSpec);

        final KNIME2DBTypeConverter[] knime2DBTypeConverters = getKnime2DBConverterArray(dataTableSpec, columnsDataSpecMapping);

        final PreparedStatement psUpdate = getUpdatePreparedStatement(table, setColumns, whereColumns);
        final PreparedStatement psInsert = getInsertPreparedStatement(table, columns);

        executeMergeToDatabaseWithBatch( psUpdate, psInsert, params.batchSize(), rowInput, columnsDataSpecMapping, knime2DBTypeConverters);

        return new DefaultDMLResult();
    }

    private void executeMergeToDatabaseWithBatch(final PreparedStatement psUpdate, final PreparedStatement psInsert, final int batchSize, final RowInput rowInput,
                                                 final int[] columnsDataSpecMapping,final KNIME2DBTypeConverter[] knime2DBTypeConverters) throws InterruptedException, SQLException {

        boolean autoCommit = getCurrentAutoCommitSettingAndSetToFalse();
        AtomicInteger batchAdded = new AtomicInteger();
        DataRow[] cachedDataRows = new DataRow[batchSize];

        DataRow row;
        while ((row = rowInput.poll()) != null) {
            fillValuesToPreparedStatementWithMapping(psUpdate, row, columnsDataSpecMapping, knime2DBTypeConverters);

            if (batchSize > 1) {
                psUpdate.addBatch();
                cachedDataRows[batchAdded.intValue()] = row;
                if (canExecuteBatch(batchSize, batchAdded)) {
                    int[] results = executeBatchAndSendStatuses(psUpdate, cachedDataRows);
                    DataRow[] insertcachedRows = createInsertBatchForNonUpdatedRows(columnsDataSpecMapping, knime2DBTypeConverters, psInsert, cachedDataRows, results);
                    executeBatchAndSendStatuses(psInsert, insertcachedRows);
                    cachedDataRows = new DataRow[batchSize];
                }
            } else {
                int result = psUpdate.executeUpdate();
                if (result==0) {
                    fillValuesToPreparedStatementWithMapping(psInsert, row, columnsDataSpecMapping, knime2DBTypeConverters);
                    psInsert.executeUpdate();
                }
                DMLStatus[] dmlStatus = { new DefaultDMLStatus(row, result) };
                sendToDMLStatusListeners(dmlStatus);
            }
        }

        executeMergeLeftOverBatchRowsAndSendStatus(psUpdate, psInsert, batchSize, batchAdded, cachedDataRows ,columnsDataSpecMapping, knime2DBTypeConverters);

        m_connection.commit();
        m_connection.setAutoCommit(autoCommit);

    }

    private void executeMergeLeftOverBatchRowsAndSendStatus(final PreparedStatement psUpdate, final PreparedStatement psInsert, final int batchSize,
                                                            final AtomicInteger batchAdded, final DataRow[] cachedDataRows,final int[] columnsDataSpecMapping,
                                                            final KNIME2DBTypeConverter[] knime2DBTypeConverters) throws SQLException {
        if (batchSize > 1 && batchAdded.intValue() != 0) {
            int[] results = executeBatchAndSendStatuses(psUpdate, cachedDataRows);
            DataRow[] insertcachedRows = createInsertBatchForNonUpdatedRows(columnsDataSpecMapping, knime2DBTypeConverters, psInsert, cachedDataRows, results);
            executeBatchAndSendStatuses(psInsert, insertcachedRows);
            batchAdded.set(0);
        }
    }

    private int[] executeBatchAndSendStatuses(final PreparedStatement ps, final DataRow[] cachedDataRows) throws SQLException {
        int[] results = ps.executeBatch();
        sendStatusListeners(results, cachedDataRows);
        return results;
    }

    private DataRow[] createInsertBatchForNonUpdatedRows(final int[] columnsDataSpecMapping, final KNIME2DBTypeConverter[] knime2DBTypeConverters, final PreparedStatement psInsert,
                                        final DataRow[] cachedDataRows, final int[] results) throws SQLException {

        DataRow[] insertcachedRows = new DataRow[results.length];
        int j = 0;
        for (int i = 0; i<results.length;i++) {
            if (results[i] == 0) {
                fillValuesToPreparedStatementWithMapping(psInsert, cachedDataRows[i], columnsDataSpecMapping, knime2DBTypeConverters);
                insertcachedRows[j] = cachedDataRows[i];
                j++;
                psInsert.addBatch();
            }
        }
        return insertcachedRows;
    }

    /**
     * {@inheritDoc}
     * @throws InterruptedException
     */
    @Override
    public DMLResult delete(final ExecutionMonitor exec, final DBSchemaObject table, final DeleteParameters params)
        throws CanceledExecutionException, SQLException, InterruptedException {
        exec.checkCanceled();
        exec.setMessage("Start deleting rows in database...");
        final RowInput rowInput = params.getRowInput();
        final DataTableSpec dataTableSpec = rowInput.getDataTableSpec();

        final String[] whereColumns = params.whereColumns();
        int[] whereColumnsDataSpecMapping = getColumnsDataSpecMapping(whereColumns,dataTableSpec);
        final KNIME2DBTypeConverter[] knime2DBTypeConverters = getKnime2DBConverterArray(dataTableSpec, whereColumnsDataSpecMapping);

        final PreparedStatement ps = getDeletePreparedStatement(table, whereColumns);
        executeToDatabaseWithBatch(ps,params.batchSize(),rowInput,whereColumnsDataSpecMapping, knime2DBTypeConverters);

        return new DefaultDMLResult();
    }

    private PreparedStatement getInsertPreparedStatement(final DBSchemaObject table, final String[] columnNames) throws SQLException {
        final String insertStamtement = m_dmlMethodCreator.createInsertStatement(table.getName(), columnNames);
        return getAndLogPreparedStatement(insertStamtement);
    }

    private PreparedStatement getUpdatePreparedStatement(final DBSchemaObject table, final String[] setColumns, final String[] whereColumns) throws SQLException {
        final String updateStmt = m_dmlMethodCreator.createUpdateStatement(table.getName(), setColumns, whereColumns);
        return getAndLogPreparedStatement(updateStmt);
    }

    private PreparedStatement getDeletePreparedStatement(final DBSchemaObject table, final String[] whereColumns) throws SQLException {
        final String deleteStmt = m_dmlMethodCreator.createDeleteStatement(table, whereColumns);
        return getAndLogPreparedStatement(deleteStmt);
    }

    private PreparedStatement getAndLogPreparedStatement(final String stmt) throws SQLException {
        LOGGER.debug("Create SQL statement as prepareStatement: " + stmt);
        final PreparedStatement ps = m_connection.prepareStatement(stmt);
        return ps;
    }

    private void executeToDatabaseWithBatch(final PreparedStatement ps, final int batchSize, final RowInput rowInput, final int[] columnsDataSpecMapping,
                                            final KNIME2DBTypeConverter[] knime2DBTypeConverters) throws SQLException, InterruptedException {
        boolean autoCommit = getCurrentAutoCommitSettingAndSetToFalse();

        AtomicInteger batchAdded = new AtomicInteger();
        DataRow[] cachedDataRows = new DataRow[batchSize];
        DataRow row;
        while ((row = rowInput.poll()) != null) {
            fillValuesToPreparedStatementWithMapping(ps, row, columnsDataSpecMapping, knime2DBTypeConverters);

            if (batchSize > 1) {
                ps.addBatch();
                cachedDataRows[batchAdded.intValue()] = row;
                if (canExecuteBatch(batchSize, batchAdded)) {
                    executeBatchAndSendStatuses(ps, cachedDataRows);
                    cachedDataRows = new DataRow[batchSize];
                }
            } else {
                int result = ps.executeUpdate();
                DMLStatus[] dmlStatus = { new DefaultDMLStatus(row, result) };
                sendToDMLStatusListeners(dmlStatus);
            }
        }


        executeLeftOverBatchRowsAndSendStatus(ps,batchSize, batchAdded,cachedDataRows);

        m_connection.commit();
        m_connection.setAutoCommit(autoCommit);
     }



    private boolean canExecuteBatch(final Integer batchSize, final AtomicInteger batchAdded) {
        batchAdded.incrementAndGet();
        if (batchSize == batchAdded.intValue()) {
            batchAdded.set(0);
            return true;
        }
        return false;
    }

    private void sendStatusListeners(final int[] results, final DataRow[] cachedDataRows) throws SQLException {
          DMLStatus[] dmlStatusArray = new DMLStatus[results.length];
          for (int i=0;i<results.length;i++) {
              dmlStatusArray[i] = new DefaultDMLStatus(cachedDataRows[i], results[i]);
              sendToDMLStatusListeners(dmlStatusArray);
          }
    }



    private void fillValuesToPreparedStatementWithMapping(final PreparedStatement ps, final DataRow row, final int[] columnsDataSpecMapping,
                                                          final KNIME2DBTypeConverter[] knime2DBTypeConverters) throws SQLException {
        for (int i = 0; i < columnsDataSpecMapping.length; i++) {
            final DataCell cell = row.getCell(columnsDataSpecMapping[i]);
            knime2DBTypeConverters[i].writeValue(ps, i + 1, cell);
        }
    }


    private void executeLeftOverBatchRowsAndSendStatus(final PreparedStatement ps, final int batchSize, final AtomicInteger batchAdded, final DataRow[] cachedDataRows) throws SQLException {
        if (batchSize > 1 && batchAdded.intValue() != 0) {
            executeBatchAndSendStatuses(ps, cachedDataRows);
            batchAdded.set(0);
        }
    }

    private void sendToDMLStatusListeners(final DMLStatus[] dmlStatusArray) {
          for (DMLStatusListener dmlStatusListener : m_dmlStatusListenerList) {
              dmlStatusListener.accept(dmlStatusArray);
          }
    }

    private boolean getCurrentAutoCommitSettingAndSetToFalse() throws SQLException {
        boolean autoCommit = m_connection.getAutoCommit();
        m_connection.setAutoCommit(false);
        return autoCommit;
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
