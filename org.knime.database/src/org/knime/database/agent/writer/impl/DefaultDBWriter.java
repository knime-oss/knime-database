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
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DeleteParameters;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.MergeParameters;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.impl.DefaultDBTable;

/**
 * This is the default implementation of the {@link DBWriter} interface.
 *
 * @author Mor Kalla
 */
public class DefaultDBWriter implements DBWriter {

    /**
     * Attribute that indicates whether to commit after each execution if the requested behavior is to fail on errors.
     */
    public static final Attribute<Boolean> ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR;

    /**
     * The {@link AttributeCollection} of this {@link DBWriter}.
     *
     * @see DBAgentFactory#getAttributes(Class)
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder();
        ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR = builder.add(Accessibility.HIDDEN,
            "knime.db.agent.writer.autocommit_if_failing_on_error", false, "Emulate autocommit if not to fail on error",
            "Commit after each statement if failing on error behavior is disabled, to avoid full rollback.");
        ATTRIBUTES = builder.build();
    }

    private final ConnectionProvider m_connectionProvider;

    private final DBSQLDialect m_dialect;

    private final AttributeValueRepository m_attributeValues;

    private final DefaultDatabaseWriterExecutor m_writerExecutor;

    /**
     * @param connectionProvider
     * @param attributeValues
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final AttributeValueRepository attributeValues,
        final DBSQLDialect dialect) {

        this(connectionProvider, attributeValues, dialect, new DefaultDatabaseWriterExecutor());
    }

    /**
     * @param connectionProvider
     * @param attributeValues
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     * @param writerExecutor
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final AttributeValueRepository attributeValues,
        final DBSQLDialect dialect, final DefaultDatabaseWriterExecutor writerExecutor) {
        m_connectionProvider = connectionProvider;
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
        m_dialect = Objects.requireNonNull(dialect, "dialect");
        m_writerExecutor = writerExecutor;
    }

    /**
     * @param rowInput
     * @param converterFactories
     * @return a new FillProperties
     */
    protected FillProperties getFillProperties(final RowInput rowInput,
        final KNIME2DBTypeConverterFactory[] converterFactories) {
        return new FillProperties(m_attributeValues, rowInput, Optional.empty(),
            Optional.ofNullable(converterFactories));
    }

    /**
     * @param rowInput
     * @param columns only where columns, or set and where columns combined
     * @param converterFactories
     * @return a new FillProperties
     */
    protected FillProperties getFillProperties(final RowInput rowInput, final String[] columns,
        final KNIME2DBTypeConverterFactory[] converterFactories) {
        return new FillProperties(m_attributeValues, rowInput, Optional.ofNullable(columns),
            Optional.ofNullable(converterFactories));
    }

    @Override
    public DMLResult insert(final ExecutionMonitor exec, final DefaultDBTable table, final InsertParameters params)
        throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {

            exec.setMessage("Start writing rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();
            final String[] columns = params.setColumns();

            final FillProperties fillProperties = getFillProperties(rowInput, columns, params.getConverterFactories());

            final SQLQuery insertStmt = m_dialect.dataManipulation().createInsertStatement(table, columns);
            final ExecutionData executionData =
                new ExecutionData(connection, exec, batchSize, failOnError, insertStmt, m_attributeValues);

            final DMLResult dmlResult =
                m_writerExecutor.execute(executionData, fillProperties, getStatusSender(params.getListeners()));

            return dmlResult;
        }
    }

    @Override
    public DMLResult update(final ExecutionMonitor exec, final DefaultDBTable table, final UpdateParameters params)
        throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {

            exec.setMessage("Start updating rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
            final KNIME2DBTypeConverterFactory[] converters = params.getConverterFactories();
            final FillProperties fillProperties = getFillProperties(rowInput, columns, converters);

            final SQLQuery stmtUpdate =
                m_dialect.dataManipulation().createUpdateStatement(table, setColumns, whereColumns);
            final ExecutionData executionData =
                new ExecutionData(connection, exec, batchSize, failOnError, stmtUpdate, m_attributeValues);

            final DMLResult dmlResult =
                m_writerExecutor.execute(executionData, fillProperties, getStatusSender(params.getListeners()));

            return dmlResult;
        }
    }

    @Override
    public DMLResult merge(final ExecutionMonitor exec, final DefaultDBTable table, final MergeParameters params)
        throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {

            exec.setMessage("Start merging rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
            final KNIME2DBTypeConverterFactory[] converters = params.getConverterFactories();
            final FillProperties fillProperties = getFillProperties(rowInput, columns, converters);

            final DBSQLDialect.DataManipulationLanguage dmlDialect = m_dialect.dataManipulation();

            final SQLQuery[] mergeQueries = dmlDialect.createMergeStatement(table, setColumns, whereColumns);

            final boolean multiStepMerge = mergeQueries.length > 1;

            final ExecutionData executionData = new ExecutionData(connection, exec, batchSize, failOnError,
                mergeQueries[0], multiStepMerge ? mergeQueries[1] : null, m_attributeValues);

            final DMLResult dmlResult =
                m_writerExecutor.execute(executionData, fillProperties, getStatusSender(params.getListeners()));

            return dmlResult;

        }
    }

    @Override
    public DMLResult delete(final ExecutionMonitor exec, final DefaultDBTable table, final DeleteParameters params)
        throws SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {

            exec.setMessage("Start deleting rows in database...");
            final RowInput rowInput = params.getRowInput();
            final boolean failOnError = params.failOnError();
            final int batchSize = params.batchSize();

            final String[] whereColumns = params.whereColumns();
            final KNIME2DBTypeConverterFactory[] converters = params.getConverterFactories();
            final FillProperties fillProperties = getFillProperties(rowInput, whereColumns, converters);

            final SQLQuery deleteStmt = m_dialect.dataManipulation().createDeleteStatement(table, whereColumns);
            final ExecutionData executionData =
                new ExecutionData(connection, exec, batchSize, failOnError, deleteStmt, m_attributeValues);

            final DMLResult dmlResult =
                m_writerExecutor.execute(executionData, fillProperties, getStatusSender(params.getListeners()));

            return dmlResult;

        }
    }

    /**
     * @param statuses status listeners to add
     * @return the status sender
     */
    public DefaultDMLStatusSender getStatusSender(final List<DMLStatusListener> statuses) {
        final DefaultDMLStatusSender sender = new DefaultDMLStatusSender();
        statuses.forEach(sender::addStatusListener);
        return sender;
    }

}
