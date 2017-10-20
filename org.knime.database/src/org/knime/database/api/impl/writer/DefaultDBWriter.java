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
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBWriter;
import org.knime.database.api.DMLResult;
import org.knime.database.api.DMLStatusListener;
import org.knime.database.api.DMLWarningListener;
import org.knime.database.api.DeleteParameters;
import org.knime.database.api.InsertParameters;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.MergeParameters;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.UpdateParameters;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.types.registry.DBTypeConverterRegistry;


/**
 * This is the default implementation of the {@link DBWriter} interface.
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBWriter implements DBWriter {

    private final ConnectionProvider m_connectionProvider;
    private final DBTypeConverterRegistry m_typeConverterRegistry;
    private final KNIMEDBProperties m_knimedbProps;
    private final DBStatementGenerator m_statementGenerator;
    private final DefaultDatabaseWriterExecutor m_writerExecutor;

    final DefaultDMLStatusAndWarningSender m_dmlStatusAndWarningSender;


    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param dbTypeConverterRegistry
     * @param statementGenerator
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry dbTypeConverterRegistry, final DBStatementGenerator statementGenerator) {

        m_connectionProvider = connectionProvider;
        m_knimedbProps = knimedbProperties;
        m_typeConverterRegistry = dbTypeConverterRegistry;
        m_statementGenerator = statementGenerator;
        m_writerExecutor = new DefaultDatabaseWriterExecutor();
        m_dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
    }

    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param dbTypeConverterRegistry
     * @param statementGenerator
     * @param writerExecutor
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry dbTypeConverterRegistry, final DBStatementGenerator statementGenerator,
        final DefaultDatabaseWriterExecutor writerExecutor ) {

        m_connectionProvider = connectionProvider;
        m_knimedbProps = knimedbProperties;
        m_typeConverterRegistry = dbTypeConverterRegistry;
        m_statementGenerator = statementGenerator;
        m_writerExecutor = writerExecutor;
        m_dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();
    }

    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param dbTypeConverterRegistry
     * @param statementGenerator
     * @param writerExecutor
     * @param dmlStatusAndWarningSender
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry dbTypeConverterRegistry, final DBStatementGenerator statementGenerator,
        final DefaultDatabaseWriterExecutor writerExecutor,
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender ) {

        m_connectionProvider = connectionProvider;
        m_knimedbProps = knimedbProperties;
        m_typeConverterRegistry = dbTypeConverterRegistry;
        m_statementGenerator = statementGenerator;
        m_writerExecutor = writerExecutor;
        m_dmlStatusAndWarningSender = dmlStatusAndWarningSender;
    }

    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param dbTypeConverterRegistry
     * @param statementGenerator
     * @param dmlStatusAndWarningSender
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry dbTypeConverterRegistry, final DBStatementGenerator statementGenerator,
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender ) {

        m_connectionProvider = connectionProvider;
        m_knimedbProps = knimedbProperties;
        m_typeConverterRegistry = dbTypeConverterRegistry;
        m_statementGenerator = statementGenerator;
        m_writerExecutor = new DefaultDatabaseWriterExecutor();
        m_dmlStatusAndWarningSender = dmlStatusAndWarningSender;
    }


    /**
     * @param rowInput
     * @return a new FillProperties
     */
    protected FillProperties getFillProperties(final RowInput rowInput) {
        return new FillProperties(m_typeConverterRegistry, m_knimedbProps, rowInput);
    }

    /**
     * @param rowInput
     * @param columns only where columns, or set and where columns combined
     * @return a new FillProperties
     */
    protected FillProperties getFillProperties(final RowInput rowInput, final String[] columns) {
        return new FillProperties(m_typeConverterRegistry, m_knimedbProps, rowInput, columns);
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
    public DMLResult insert(final ExecutionMonitor exec, final DBSchemaObject table, final InsertParameters params)
            throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection()){

            exec.setMessage("Start writing rows in database...");
            final RowInput rowInput = params.getRowInput();
            final DataTableSpec dataTableSpec = rowInput.getDataTableSpec();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            FillProperties fillProperties = getFillProperties(rowInput);

            final SQLQuery insertStmt =
                    m_statementGenerator.createInsertStatement(table, dataTableSpec.getColumnNames());
            ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, insertStmt);

            DMLResult dmlResult = m_writerExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);

            return dmlResult;

        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult update(final ExecutionMonitor exec, final DBSchemaObject table, final UpdateParameters params)
            throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection()){

            exec.setMessage("Start updating rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
            FillProperties fillProperties = getFillProperties(rowInput, columns);

            final SQLQuery stmtUpdate = m_statementGenerator.createUpdateStatement(table, setColumns, whereColumns);
            ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, stmtUpdate);

            DMLResult dmlResult = m_writerExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);
            return dmlResult;

        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult merge(final ExecutionMonitor exec, final DBSchemaObject table, final MergeParameters params)
            throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection()){

            exec.setMessage("Start merging rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
            FillProperties fillProperties = getFillProperties(rowInput, columns);

            final SQLQuery stmtUpdate =
                    m_statementGenerator.createUpdateStatement(table, setColumns, whereColumns);
            final SQLQuery stmtInsert = m_statementGenerator.createInsertStatement(table, columns);
            ExecutionData executionData =
                    new ExecutionData(connection, exec, batchSize, failOnError, stmtUpdate, stmtInsert);

            DMLResult dmlResult = m_writerExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);
            return dmlResult;

        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult delete(final ExecutionMonitor exec, final DBSchemaObject table, final DeleteParameters params)
            throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection()){

            exec.setMessage("Start deleting rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] whereColumns = params.whereColumns();
            FillProperties fillProperties = getFillProperties(rowInput, whereColumns);

            final SQLQuery deleteStmt = m_statementGenerator.createDeleteStatement(table, whereColumns);
            ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, deleteStmt);

            DMLResult dmlResult = m_writerExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);
            return dmlResult;

        }
    }

}
