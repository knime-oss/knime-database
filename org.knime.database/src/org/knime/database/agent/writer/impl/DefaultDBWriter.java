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
import java.sql.SQLType;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.DBDataObject;
import org.knime.database.SQLCommand;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DeleteParameters;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.MergeParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.util.closeable.AutoRollback;
import org.knime.database.util.closeable.AutoSetAutoCommit;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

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
     * Constructs a {@link DefaultDBWriter} object with the default database writer executor.
     *
     * @param connectionProvider the {@link ConnectionProvider} object
     * @param attributeValues the {@link AttributeValueRepository} object
     * @param dialect the {@link DBSQLDialect} to use for statement creation
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final AttributeValueRepository attributeValues,
        final DBSQLDialect dialect) {

        this(connectionProvider, attributeValues, dialect, new DefaultDatabaseWriterExecutor());
    }

    /**
     * Constructs a {@link DefaultDBWriter} object.
     *
     * @param connectionProvider the {@link ConnectionProvider} object
     * @param attributeValues the {@link AttributeValueRepository} object
     * @param dialect the {@link DBSQLDialect} to use for statement creation
     * @param writerExecutor the {@link DefaultDatabaseWriterExecutor} object
     */
    public DefaultDBWriter(final ConnectionProvider connectionProvider, final AttributeValueRepository attributeValues,
        final DBSQLDialect dialect, final DefaultDatabaseWriterExecutor writerExecutor) {
        m_connectionProvider = connectionProvider;
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
        m_dialect = Objects.requireNonNull(dialect, "dialect");
        m_writerExecutor = writerExecutor;
    }

    /**
     * Gets the fill properties.
     *
     * @param rowInput the {@link RowInput} object
     * @param rowCount the row count
     * @param dataTypeMappingConfiguration the configuration that contains the data type mapping rules
     * @return a new {@link FillProperties} object
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     */
    protected FillProperties getFillProperties(final RowInput rowInput, final long rowCount,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration) throws InvalidSettingsException {
        return new FillProperties(m_attributeValues, rowInput, rowCount, null, dataTypeMappingConfiguration);
    }

    /**
     * Gets the fill properties.
     *
     * @param rowInput the {@link RowInput} object
     * @param rowCount the row count
     * @param columns only where columns, or set and where columns combined
     * @param dataTypeMappingConfiguration the configuration that contains the data type mapping rules
     * @return a new {@link FillProperties} object
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     */
    protected FillProperties getFillProperties(final RowInput rowInput, final long rowCount, final String[] columns,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration) throws InvalidSettingsException {
        return new FillProperties(m_attributeValues, rowInput, rowCount, columns, dataTypeMappingConfiguration);
    }

    @Override
    public DMLResult insert(final ExecutionMonitor exec, final DefaultDBTable table, final InsertParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {

            exec.setMessage("Start writing rows in database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();
            final String[] columns = params.setColumns();

            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                columns, params.getDataTypeMappingConfiguration());

            final SQLCommand insertStmt = m_dialect.dataManipulation().createInsertStatement(table, columns);
            final ExecutionData executionData =
                new ExecutionData(connection, exec, batchSize, failOnError, insertStmt, m_attributeValues);

            final DMLResult dmlResult =
                m_writerExecutor.execute(executionData, fillProperties, getStatusSender(params.getListeners()));

            return dmlResult;
        }
    }

    @Override
    public DMLResult update(final ExecutionMonitor exec, final DefaultDBTable table, final UpdateParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {

            exec.setMessage("Start updating rows in database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                columns, params.getDataTypeMappingConfiguration());

            final SQLCommand stmtUpdate =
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
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {

            exec.setMessage("Start merging rows in database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                columns, params.getDataTypeMappingConfiguration());

            final DBSQLDialect.DataManipulationLanguage dmlDialect = m_dialect.dataManipulation();

            final SQLCommand[] mergeQueries = dmlDialect.createMergeStatement(table, setColumns, whereColumns);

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
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {

        try (Connection connection = m_connectionProvider.getConnection(exec)) {

            exec.setMessage("Start deleting rows in database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();

            final String[] whereColumns = params.whereColumns();
            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                whereColumns, params.getDataTypeMappingConfiguration());

            final SQLCommand deleteStmt = m_dialect.dataManipulation().createDeleteStatement(table, whereColumns);
            final ExecutionData executionData =
                new ExecutionData(connection, exec, batchSize, failOnError, deleteStmt, m_attributeValues);

            final DMLResult dmlResult =
                m_writerExecutor.execute(executionData, fillProperties, getStatusSender(params.getListeners()));

            return dmlResult;

        }
    }

    /**
     * Gets the status sender object.
     *
     * @param statuses the status listeners to add
     * @return the {@link DefaultDMLStatusSender} object
     */
    public DefaultDMLStatusSender getStatusSender(final List<DMLStatusListener> statuses) {
        final DefaultDMLStatusSender sender = new DefaultDMLStatusSender();
        statuses.forEach(sender::addStatusListener);
        return sender;
    }

    @Override
    public void insertAsSelect(final ExecutionMonitor executionMonitor, final DefaultDBTable table,
        final DBDataObject source) throws CanceledExecutionException, SQLException {
        final String columnsList = Arrays.stream(source.getDBTableSpec().getColumns())
            .map(c -> m_dialect.delimit(c.getName())).collect(Collectors.joining(", "));
        final String insert = String.format("INSERT INTO %s(%s) (%s)", m_dialect.createFullName(table), columnsList,
            source.getQuery().getQuery());
        try (Connection connection = m_connectionProvider.getConnection(executionMonitor);
                Statement statement = connection.createStatement();
                AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                AutoRollback autoRollback = new AutoRollback(connection)) {
            executionMonitor.checkCanceled();
            statement.execute(insert);
            autoRollback.commit();
        }
    }


}
