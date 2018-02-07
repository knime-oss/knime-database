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

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.SQLQuery;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DeleteParameters;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.MergeParameters;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.agent.writer.dml.DMLWarningListener;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.model.impl.DefaultDBTable;

/**
 * This is the default implementation of the {@link DBWriter} interface.
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBWriter implements DBWriter {

    private final ConnectionProvider m_connectionProvider;

    private final DBSQLDialect m_dialect;

    private final DBSQLDialectParameters m_dialectParameters;

    private final DBTypeConverterRegistry m_typeConverterRegistry;

    private final KNIMEDBProperties m_knimedbProps;

    private final DefaultDatabaseWriterExecutor m_writerExecutor;

    private final DefaultDMLStatusAndWarningSender m_dmlStatusAndWarningSender;

    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param typeConverterRegistry
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry typeConverterRegistry, final DBSQLDialect dialect,
        final DBSQLDialectParameters dialectParameters) {

        this(connectionProvider, knimedbProperties, typeConverterRegistry, dialect, dialectParameters,
            new DefaultDatabaseWriterExecutor(), new DefaultDMLStatusAndWarningSender());
    }

    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param typeConverterRegistry
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @param writerExecutor
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry typeConverterRegistry, final DBSQLDialect dialect,
        final DBSQLDialectParameters dialectParameters, final DefaultDatabaseWriterExecutor writerExecutor) {

        this(connectionProvider, knimedbProperties, typeConverterRegistry, dialect, dialectParameters, writerExecutor,
            new DefaultDMLStatusAndWarningSender());
    }

    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param typeConverterRegistry
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @param dmlStatusAndWarningSender
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry typeConverterRegistry, final DBSQLDialect dialect,
        final DBSQLDialectParameters dialectParameters,
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender) {

        this(connectionProvider, knimedbProperties, typeConverterRegistry, dialect, dialectParameters,
            new DefaultDatabaseWriterExecutor(), dmlStatusAndWarningSender);
    }

    /**
     * @param connectionProvider
     * @param knimedbProperties
     * @param typeConverterRegistry
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @param writerExecutor
     * @param dmlStatusAndWarningSender
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry typeConverterRegistry, final DBSQLDialect dialect,
        final DBSQLDialectParameters dialectParameters, final DefaultDatabaseWriterExecutor writerExecutor,
        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender) {
        m_connectionProvider = connectionProvider;
        m_knimedbProps = knimedbProperties;
        m_typeConverterRegistry = typeConverterRegistry;
        m_dialect = Objects.requireNonNull(dialect, "dialect");
        m_dialectParameters = Objects.requireNonNull(dialectParameters, "dialectParameters");
        m_writerExecutor = writerExecutor;
        m_dmlStatusAndWarningSender = dmlStatusAndWarningSender;
    }

    /**
     * @param rowInput
     * @param converterFactories
     * @return a new FillProperties
     */
    protected FillProperties getFillProperties(final RowInput rowInput,
        final KNIME2DBTypeConverterFactory[] converterFactories) {
        return new FillProperties(m_typeConverterRegistry, m_knimedbProps, rowInput, Optional.empty(),
            Optional.ofNullable(converterFactories));
    }

    /**
     * @param rowInput
     * @param columns only where columns, or set and where columns combined
     * @return a new FillProperties
     */
    protected FillProperties getFillProperties(final RowInput rowInput, final String[] columns) {
        return new FillProperties(m_typeConverterRegistry, m_knimedbProps, rowInput, Optional.ofNullable(columns),
            Optional.empty());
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
    public DMLResult insert(final ExecutionMonitor exec, final DefaultDBTable table, final InsertParameters params)
        throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection()) {

            exec.setMessage("Start writing rows in database...");
            final RowInput rowInput = params.getRowInput();
            final DataTableSpec dataTableSpec = rowInput.getDataTableSpec();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            FillProperties fillProperties = getFillProperties(rowInput, params.getConverterFactories());

            final SQLQuery insertStmt = m_dialect.dataManipulation().createInsertStatement(table, m_dialectParameters,
                dataTableSpec.getColumnNames());
            ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, insertStmt);

            DMLResult dmlResult = m_writerExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);

            return dmlResult;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult update(final ExecutionMonitor exec, final DefaultDBTable table, final UpdateParameters params)
        throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection()) {

            exec.setMessage("Start updating rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
            FillProperties fillProperties = getFillProperties(rowInput, columns);

            final SQLQuery stmtUpdate = m_dialect.dataManipulation().createUpdateStatement(table, setColumns,
                whereColumns, m_dialectParameters);
            ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, stmtUpdate);

            DMLResult dmlResult = m_writerExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);

            return dmlResult;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult merge(final ExecutionMonitor exec, final DefaultDBTable table, final MergeParameters params)
        throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection()) {

            exec.setMessage("Start merging rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
            FillProperties fillProperties = getFillProperties(rowInput, columns);

            final DBSQLDialect.DataManipulationLanguage dmlDialect = m_dialect.dataManipulation();
            final SQLQuery stmtUpdate =
                dmlDialect.createUpdateStatement(table, setColumns, whereColumns, m_dialectParameters);
            final SQLQuery stmtInsert = dmlDialect.createInsertStatement(table, m_dialectParameters, columns);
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
    public DMLResult delete(final ExecutionMonitor exec, final DefaultDBTable table, final DeleteParameters params)
        throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection()) {

            exec.setMessage("Start deleting rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] whereColumns = params.whereColumns();
            FillProperties fillProperties = getFillProperties(rowInput, whereColumns);

            final SQLQuery deleteStmt =
                m_dialect.dataManipulation().createDeleteStatement(table, m_dialectParameters, whereColumns);
            ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError, deleteStmt);

            DMLResult dmlResult = m_writerExecutor.execute(executionData, fillProperties, m_dmlStatusAndWarningSender);

            return dmlResult;

        }
    }

}
