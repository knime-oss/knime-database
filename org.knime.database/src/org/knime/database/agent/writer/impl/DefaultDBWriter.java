/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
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
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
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
 */

package org.knime.database.agent.writer.impl;

import static java.util.Objects.requireNonNull;
import static org.knime.database.connection.transaction.LocalTransaction.CompletionAction.COMMIT;
import static org.knime.database.connection.transaction.LocalTransaction.CompletionAction.ROLLBACK;

import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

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
import org.knime.database.agent.writer.ParameterizedWriteParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.transaction.LocalTransaction;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBTable;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * This is the default implementation of the {@link DBWriter} interface.
 *
 * @author Mor Kalla
 */
public class DefaultDBWriter implements DBWriter {

    /**
     * Attribute that enables or disables the batch processing of DML statements.
     */
    public static final Attribute<Boolean> ATTRIBUTE_BATCH_PROCESSING_ENABLED;

    /**
     * Attribute that indicates whether to commit after each execution if the requested behavior is not to fail on
     * errors.
     */
    public static final Attribute<Boolean> ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR;

    /**
     * Attribute that indicates whether to check for null values in the where clause of a statement.
     * @since 4.5
     */
    public static final Attribute<Boolean> ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE;

    /**
     * The {@link AttributeCollection} of this {@link DBWriter}.
     *
     * @see DBAgentFactory#getAttributes(Class)
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder();
        ATTRIBUTE_BATCH_PROCESSING_ENABLED = builder.add(Accessibility.HIDDEN, "knime.db.agent.writer.batch.enabled",
            true, "Batch processing enabled", "Enables or disables the batch processing of DML statements.");
        ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR = builder.add(Accessibility.HIDDEN,
            "knime.db.agent.writer.autocommit_if_failing_on_error", false, "Emulate autocommit if not to fail on error",
            "Commit after each statement if failing on error behavior is disabled, to avoid full rollback.");
        ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE =
            builder.add(Accessibility.EDITABLE, "knime.db.agent.writer.fail_on_missing_in_where_clause", true,
                "Fail if WHERE clause contains any missing value",
                "Check every value of a WHERE clause (e.g., update, delete or merge) and fail if one is missing.");
        ATTRIBUTES = builder.build();
    }

    private final DBSessionReference m_sessionReference;

    private final DefaultDatabaseWriterExecutor m_writerExecutor;

    /**
     * Constructs a {@link DefaultDBWriter} object with the default database writer executor.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBWriter(final DBSessionReference sessionReference) {

        this(sessionReference, new DefaultDatabaseWriterExecutor());
    }

    /**
     * Constructs a {@link DefaultDBWriter} object.
     *
     * @param sessionReference the reference to the agent's session.
     * @param writerExecutor the {@link DefaultDatabaseWriterExecutor} object
     */
    public DefaultDBWriter(final DBSessionReference sessionReference,
        final DefaultDatabaseWriterExecutor writerExecutor) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
        m_writerExecutor = writerExecutor;
    }

    /**
     * Gets the fill properties.
     *
     * @param rowInput the {@link RowInput} object
     * @param rowCount the row count
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @return a new {@link FillProperties} object
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     */
    protected FillProperties getFillProperties(final RowInput rowInput, final long rowCount,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal) throws InvalidSettingsException {
        return new FillProperties(rowInput, rowCount, null, knimeToExternal);
    }

    /**
     * Gets the fill properties.
     *
     * @param rowInput the {@link RowInput} object
     * @param rowCount the row count
     * @param columns only where columns, or set and where columns combined
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @return a new {@link FillProperties} object
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     */
    protected FillProperties getFillProperties(final RowInput rowInput, final long rowCount, final String[] columns,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal) throws InvalidSettingsException {
        return new FillProperties(rowInput, rowCount, columns, knimeToExternal);
    }

    /**
     * Gets the fill properties.
     *
     * @param rowInput the {@link RowInput} object
     * @param rowCount the row count
     * @param setCols the set columns
     * @param whereCols the where columns
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @return a new {@link FillProperties} object
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @since 4.5
     */
    protected FillProperties getFillProperties(final RowInput rowInput, final long rowCount, final String[] setCols,
        final String[] whereCols, final DataTypeMappingConfiguration<SQLType> knimeToExternal)
        throws InvalidSettingsException {
        final DBSession session = m_sessionReference.get();
        final boolean checkMissing = session.getAttributeValues().get(ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE);
        return new FillProperties(rowInput, rowCount, setCols, whereCols, checkMissing, knimeToExternal);
    }

    @Override
    public DMLResult insert(final ExecutionMonitor exec, final DBTable table, final InsertParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {
        final DBSession session = m_sessionReference.get();
        try (TransactionManagingConnection connection = session.getConnectionProvider().getConnection(exec)) {
            exec.setMessage("Start writing rows to database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();
            final String[] columns = params.setColumns();

            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                columns, params.getDataTypeMappingConfiguration());

            final SQLCommand insertStmt = session.getDialect().dataManipulation().createInsertStatement(table, columns);
            try (LocalTransaction localTransaction = connection.beginLocalTransaction(COMMIT)) {
                final DMLResult dmlResult = m_writerExecutor.execute(
                    new ExecutionData(connection, localTransaction, exec, batchSize, failOnError, insertStmt, session),
                    fillProperties, getStatusSender(params.getListeners()));
                return dmlResult;
            }
        }
    }

    @Override
    public DMLResult update(final ExecutionMonitor exec, final DBTable table, final UpdateParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {
        final DBSession session = m_sessionReference.get();
        try (TransactionManagingConnection connection = session.getConnectionProvider().getConnection(exec)) {
            exec.setMessage("Start updating rows in database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                setColumns, whereColumns, params.getDataTypeMappingConfiguration());

            final SQLCommand stmtUpdate =
                session.getDialect().dataManipulation().createUpdateStatement(table, setColumns, whereColumns);
            try (LocalTransaction localTransaction = connection.beginLocalTransaction(COMMIT)) {
                final DMLResult dmlResult = m_writerExecutor.execute(
                    new ExecutionData(connection, localTransaction, exec, batchSize, failOnError, stmtUpdate, session),
                    fillProperties, getStatusSender(params.getListeners()));
                return dmlResult;
            }
        }
    }

    @Override
    public DMLResult merge(final ExecutionMonitor exec, final DBTable table, final MergeParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {
        final DBSession session = m_sessionReference.get();
        try (TransactionManagingConnection connection = session.getConnectionProvider().getConnection(exec)) {
            exec.setMessage("Start merging rows in database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();

            final String[] setColumns = params.setColumns();
            final String[] whereColumns = params.whereColumns();
            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                setColumns, whereColumns, params.getDataTypeMappingConfiguration());

            final DBSQLDialect.DataManipulationLanguage dmlDialect = session.getDialect().dataManipulation();

            final SQLCommand[] mergeQueries = dmlDialect.createMergeStatement(table, setColumns, whereColumns);

            final boolean multiStepMerge = mergeQueries.length > 1;

            try (LocalTransaction localTransaction = connection.beginLocalTransaction(COMMIT)) {
                final DMLResult dmlResult = m_writerExecutor.execute(
                    new ExecutionData(connection, localTransaction, exec, batchSize, failOnError, mergeQueries[0],
                        multiStepMerge ? mergeQueries[1] : null, session),
                    fillProperties, getStatusSender(params.getListeners()));
                return dmlResult;
            }
        }
    }

    @Override
    public DMLResult delete(final ExecutionMonitor exec, final DBTable table, final DeleteParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {
        final DBSession session = m_sessionReference.get();
        try (TransactionManagingConnection connection = session.getConnectionProvider().getConnection(exec)) {
            exec.setMessage("Start deleting rows in database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();

            final String[] whereColumns = params.whereColumns();
            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                null, whereColumns, params.getDataTypeMappingConfiguration());

            final SQLCommand deleteStmt =
                session.getDialect().dataManipulation().createDeleteStatement(table, whereColumns);
            try (LocalTransaction localTransaction = connection.beginLocalTransaction(COMMIT)) {
                final DMLResult dmlResult = m_writerExecutor.execute(
                    new ExecutionData(connection, localTransaction, exec, batchSize, failOnError, deleteStmt, session),
                    fillProperties, getStatusSender(params.getListeners()));
                return dmlResult;
            }
        }
    }

    /**
     * Gets the status sender object.
     *
     * @param statusListeners the status listeners to add
     * @return the {@link DefaultDMLStatusSender} object
     */
    public DefaultDMLStatusSender getStatusSender(final List<DMLStatusListener> statusListeners) {
        if (statusListeners.isEmpty()) {
            return DefaultDMLStatusSender.getNoopStatusSender();
        }
        final DefaultDMLStatusSender sender = new DefaultDMLStatusSender();
        statusListeners.forEach(sender::addStatusListener);
        return sender;
    }

    @Override
    public void insertAsSelect(final ExecutionMonitor executionMonitor, final DBTable table, final DBDataObject source)
        throws CanceledExecutionException, SQLException {
        final String[] columnNames =
            Arrays.stream(source.getDBTableSpec().getColumns()).map(c -> c.getName()).toArray(String[]::new);
        final DBSession session = m_sessionReference.get();
        final SQLCommand insert = session.getDialect().dataManipulation().createInsertAsSelectStatement(table,
            source.getQuery(), columnNames);
        try (TransactionManagingConnection connection = session.getConnectionProvider().getConnection(executionMonitor);
                Statement statement = connection.createStatement();
                LocalTransaction localTransaction = connection.beginLocalTransaction(ROLLBACK)) {
            executionMonitor.checkCanceled();
            statement.execute(insert.getSQL());
            localTransaction.commit();
        }
    }

    @Override
    public DMLResult manipulate(final ExecutionMonitor exec, final ParameterizedWriteParameters params)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {
        final DBSession session = m_sessionReference.get();
        try (TransactionManagingConnection connection = session.getConnectionProvider().getConnection(exec)) {
            exec.setMessage("Start deleting rows in database...");
            final InputData inputData = params.getInputData();
            final UIParameters uiParameters = params.getUIParameters();
            final boolean failOnError = uiParameters.isFailOnError();
            final int batchSize = uiParameters.getBatchSize();

            final String[] columns = params.getColumns();
            final FillProperties fillProperties = getFillProperties(inputData.getRowInput(), inputData.getRowCount(),
                columns, null, params.getDataTypeMappingConfiguration());

            try (LocalTransaction localTransaction = connection.beginLocalTransaction(COMMIT)) {
                final DMLResult dmlResult = m_writerExecutor.execute(new ExecutionData(connection, localTransaction,
                    exec, batchSize, failOnError, params.getSQLCommand(), session), fillProperties,
                    getStatusSender(params.getListeners()));
                return dmlResult;
            }
        }
    }
}
