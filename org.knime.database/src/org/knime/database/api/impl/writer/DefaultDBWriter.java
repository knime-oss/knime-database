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

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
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
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.types.registry.DBTypeConverterRegistry;


/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBWriter implements DBWriter {

    private ConnectionProvider m_connectionProvider;
    private DBTypeConverterRegistry m_dbTypeConverterRegistry;
    private KNIMEDBProperties m_knimedbProperties;
    private DMLMethodCreator m_dmlMethodCreator;

    final DefaultDMLStatusAndWarningSender m_dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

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
        m_dmlStatusAndWarningSender.addStatusListener(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addWarningListener(final DMLWarningListener listener) {
        m_dmlStatusAndWarningSender.addWarningListener(listener);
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

        DatabaseWriterExecutor databaseWriterExecutor = new DatabaseWriterExecutor();
        DMLResult dmlResult = databaseWriterExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);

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

        DatabaseWriterExecutor databaseWriterExecutor = new DatabaseWriterExecutor();
        DMLResult dmlResult = databaseWriterExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);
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

        DatabaseWriterExecutor databaseWriterExecutor = new DatabaseWriterExecutor();
        DMLResult dmlResult = databaseWriterExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);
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

        DatabaseWriterExecutor databaseWriterExecutor = new DatabaseWriterExecutor();
        DMLResult dmlResult = databaseWriterExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);
        return dmlResult;
    }

}
