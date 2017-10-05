/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   2017. okt. 3. (Mor_Kalla): created
 */
package org.knime.database.api.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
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
 * @author Mor_Kalla
 */
public class DefaultDBWriter implements DBWriter {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBWriter.class);

    private Connection m_connection;
    private DBTypeConverterRegistry m_dbTypeConverterRegistry;
    private KNIMEDBProperties m_knimeDbProps;
    private DMLMethodCreator m_dmlMethodCreator;


    /**
     * @param connection
     * @param knimeDbProps
     * @param dbTypeConverterRegistry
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
        // TODO Auto-generated method stub

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addWarningListener(final DMLWarningListener listener) {
        // TODO Auto-generated method stub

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

        return null;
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

        return null;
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

        DataRow row;
        while ((row = rowInput.poll()) != null) {
            writeValuesToPreparedStatementWithMapping(psUpdate, row, columnsDataSpecMapping, knime2DBTypeConverters);
            final int modifiedRows = psUpdate.executeUpdate();

            if (modifiedRows==0) {
                writeValuesToPreparedStatementWithMapping(psInsert, row, columnsDataSpecMapping, knime2DBTypeConverters);
                psInsert.executeUpdate();
            }
        }

        return null;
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

        return null;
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
        DataRow row;
        while ((row = rowInput.poll()) != null) {
            writeValuesToPreparedStatementWithMapping(ps, row, columnsDataSpecMapping, knime2DBTypeConverters);

            if (batchSize > 1) {
                ps.addBatch();
                executeBatchWhenFull(batchSize, ps, batchAdded);
            } else {
                ps.execute();
            }
        }

        executeLeftOverRowsInBatchIfAny(ps,batchSize, batchAdded);

        m_connection.commit();
        m_connection.setAutoCommit(autoCommit);
     }

    private void executeBatchWhenFull(final Integer batchSize, final PreparedStatement ps, final AtomicInteger batchAdded) throws SQLException {
        batchAdded.incrementAndGet();
        if (batchSize == batchAdded.intValue()) {
            ps.executeBatch();
            batchAdded.set(0);
        }
    }

    private void writeValuesToPreparedStatementWithMapping(final PreparedStatement ps, final DataRow row, final int[] columnsDataSpecMapping,
                                                final KNIME2DBTypeConverter[] knime2DBTypeConverters) throws SQLException {
        for (int i = 0; i < columnsDataSpecMapping.length; i++) {
            final DataCell cell = row.getCell(columnsDataSpecMapping[i]);
            knime2DBTypeConverters[i].writeValue(ps, i + 1, cell);
        }
    }


    private void executeLeftOverRowsInBatchIfAny(final PreparedStatement ps, final int batchSize, final AtomicInteger batchAdded) throws SQLException {
        if (batchSize > 1 && batchAdded.intValue() != 0) {
            ps.executeBatch();
            batchAdded.set(0);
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
