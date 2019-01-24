/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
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
