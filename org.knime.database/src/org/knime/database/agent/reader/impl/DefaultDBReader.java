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

package org.knime.database.agent.reader.impl;

import static java.util.Objects.requireNonNull;
import static org.knime.database.connection.transaction.LocalTransaction.CompletionAction.ROLLBACK;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.RowKey;
import org.knime.core.data.append.AppendedColumnRow;
import org.knime.core.data.container.CellFactory;
import org.knime.core.data.convert.java.DataCellToJavaConverter;
import org.knime.core.data.convert.map.CellValueConsumer;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.MappingException;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.JoinedRow;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.filestore.FileStoreFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.util.UniqueNameGenerator;
import org.knime.database.DBRowOutput;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.impl.DataRowMappingConfiguration;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.InputConfig;
import org.knime.database.agent.reader.OutputConfig;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.connection.transaction.LocalTransaction;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBParameters;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.database.util.DataRows;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.ExternalDataTableSpec;

/**
 * This is the default implementation of the {@link DBReader} interface.
 *
 * @author Mor Kalla
 */
public class DefaultDBReader implements DBReader {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBReader.class);

    private final DBSessionReference m_sessionReference;

    /**
     * Constructs default implementation of {@code DBReader} interface.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBReader(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
    }

    /**
     * {@inheritDoc}
     *
     * NOTE: the row index will always start with '0' even if the passed query has an offset (e.g. created with
     * {@link org.knime.database.dialect.DBSQLDialect.DataManipulationLanguage#createLimitQueryWithOffset(SQLQuery,
     * long, long)}).
     */
    @Override
    public <R> R read(final ExecutionMonitor exec, final FileStoreFactory fileStoreFactory,
        final ReaderFunction<R> function, final SQLQuery query,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {
        exec.checkCanceled();
        // The Connection must not be in autocommit mode.
        // https://jdbc.postgresql.org/documentation/head/query.html#query-with-cursor
        try (TransactionManagingConnection connection =
            m_sessionReference.get().getConnectionProvider().getConnection(exec);
                LocalTransaction localTransaction = connection.beginLocalTransaction(ROLLBACK);
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(query.getQuery());
                DBRowOutput result = readResult(exec, fileStoreFactory, rs, externalToKnime, 0)) {
            return function.apply(result);
        }
    }

    @Override
    public <R> R read(final ExecutionMonitor exec, final FileStoreFactory fileStoreFactory,
        final ReaderFunction<R> function, final SQLQuery query, final DBTableSpec dbTableSpec,
        final ProductionPath[] productionPaths)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {
        exec.checkCanceled();
        // The Connection must not be in autocommit mode.
        // https://jdbc.postgresql.org/documentation/head/query.html#query-with-cursor
        try (TransactionManagingConnection connection =
            m_sessionReference.get().getConnectionProvider().getConnection(exec);
                LocalTransaction localTransaction = connection.beginLocalTransaction(ROLLBACK);
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(query.getQuery());
                DBRowOutput result = readResult(exec, fileStoreFactory, rs, dbTableSpec, productionPaths, 0)) {
            return function.apply(result);
        }
    }

    /**
     * Reads the result from the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param fileStoreFactory {@link FileStoreFactory} which may be used for creating {@link CellFactory}s.
     * @param rs {@link ResultSet} to loop over
     * @param dbTableSpec {@link DBTableSpec}
     * @param productionPaths {@link ProductionPath}s
     * @param startRowIndex the initial row index
     * @return {@link DBRowOutput} the result of the {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if something happens while reading from the database
     */
    protected DBRowOutput readResult(final ExecutionMonitor exec, final FileStoreFactory fileStoreFactory,
        final ResultSet rs, final DBTableSpec dbTableSpec, final ProductionPath[] productionPaths,
        final long startRowIndex) throws CanceledExecutionException, InvalidSettingsException, SQLException {
        exec.checkCanceled();

        final DBParameters<DBDestination, DBSource>[] dataTypeMappingParameters =
            DBParameters.createDefault(productionPaths.length, m_sessionReference.get());
        final DataTableSpec knimeTableSpec = DBMetaDataHelper.createKNIMETableSpec(dbTableSpec, productionPaths);

        return new DefaultDBRowOutput(fileStoreFactory, knimeTableSpec, dbTableSpec, rs, productionPaths,
            dataTypeMappingParameters, startRowIndex);
    }

    /**
     * Reads the result from the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param fileStoreFactory {@link FileStoreFactory} which may be used for creating {@link CellFactory}s.
     * @param rs {@link ResultSet} to loop over
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @param startRowIndex the initial row index
     * @return {@link DBRowOutput} the result of the {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if something happens while reading from the database
     */
    protected DBRowOutput readResult(final ExecutionMonitor exec, final FileStoreFactory fileStoreFactory,
        final ResultSet rs, final DataTypeMappingConfiguration<SQLType> externalToKnime, final long startRowIndex)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        exec.checkCanceled();

        final ResultSetMetaData resultSetMetaData = rs.getMetaData();
        final DBSession session = m_sessionReference.get();
        final DBTableSpec dbTableSpec =
            session.getAgent(DBMetadataReader.class).getDBTableSpec(exec, resultSetMetaData);
        final ExternalDataTableSpec<SQLType> externalDataTableSpec = dbTableSpec.toExternalDataTableSpec();
        final ProductionPath[] productionPaths = externalToKnime.getProductionPathsFor(externalDataTableSpec);
        final DBParameters<DBDestination, DBSource>[] dataTypeMappingParameters =
            DBParameters.createDefault(productionPaths.length, session);
        final DataTableSpec knimeTableSpec = DBMetaDataHelper.createKNIMETableSpec(dbTableSpec, productionPaths);

        return new DefaultDBRowOutput(fileStoreFactory, knimeTableSpec, dbTableSpec, rs, productionPaths,
            dataTypeMappingParameters, startRowIndex);
    }

    @Override
    public OutputConfig createOutputConfig(final ExecutionMonitor exec, final FileStoreFactory fileStoreFactory,
        final InputConfig inputConfig, final DataTypeMappingConfiguration<SQLType> knimeToExternal,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final SQLQuery query)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final DBSession session = m_sessionReference.get();
        final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
        final SQLQuery metadataQuery = session.getDialect().dataManipulation().forMetadataOnly(query);
        try (Connection connection = session.getConnectionProvider().getConnection(exec);
                PreparedStatement statement = connection.prepareStatement(metadataQuery.getQuery())) {
            final DataRowMappingConfiguration inputDataRowMappingConfiguration =
                createDataRowMappingConfiguration(inputConfig, knimeToExternal);
            // Fill the "?" parameters with NULL values
            int index = 1;
            for (final ConsumptionPath consumptionPath : inputDataRowMappingConfiguration.getConsumptionPaths()) {
                statement.setNull(index++,
                    ((SQLType)consumptionPath.m_consumerFactory.getDestinationType()).getVendorTypeNumber());
            }
            try (ResultSet rs = statement.executeQuery()) {
                final ResultSetMetaData metaData = rs.getMetaData();
                final DBTableSpec dbTableSpec = metadataReader.getDBTableSpec(exec, metaData);
                final ExternalDataTableSpec<SQLType> externalDataTableSpec = dbTableSpec.toExternalDataTableSpec();
                final ProductionPath[] productionPaths = externalToKnime.getProductionPathsFor(externalDataTableSpec);
                DataTableSpec outputDataSpec = DBMetaDataHelper.createKNIMETableSpec(dbTableSpec, productionPaths);
                outputDataSpec = appendInputColumns(inputConfig, outputDataSpec);
                return new OutputConfig(fileStoreFactory, query, outputDataSpec, dbTableSpec, productionPaths);
            }
        }
    }

    private static DataTableSpec appendInputColumns(final InputConfig inputConfig, final DataTableSpec outputDataSpec) {
        DataTableSpec result = outputDataSpec;
        if (inputConfig.isAppendInputColumns()) {
            // Create out DataTableSpec for input table
            final DataTableSpec newInSpec;
            if (inputConfig.isRetainAllColumns()) {
                newInSpec = inputConfig.getInputDataSpec();
            } else {
                // Every input column is added only once, even if they will be used multiple times as parameters.
                // The input columns are listed in the order they are first encountered in the mapping.
                final Set<String> uniqueColumnNames = new LinkedHashSet<>(inputConfig.getDataColumns());
                final DataColumnSpec[] inColSpecs = new DataColumnSpec[uniqueColumnNames.size()];
                int i = 0;
                final DataTableSpec dataTableSpec = inputConfig.getInputDataSpec();
                for (final String columnName : uniqueColumnNames) {
                    inColSpecs[i++] = dataTableSpec.getColumnSpec(columnName);
                }
                newInSpec = new DataTableSpec(inColSpecs);
            }

            // Create DataTableSpec for database columns, rename if necessary
            final UniqueNameGenerator generator = new UniqueNameGenerator(newInSpec);
            final DataColumnSpec[] dbColSpecs = new DataColumnSpec[outputDataSpec.getNumColumns()];
            for (int i = 0; i < dbColSpecs.length; i++) {
                final DataColumnSpec colSpec = outputDataSpec.getColumnSpec(i);
                dbColSpecs[i] = generator.newColumn(colSpec.getName(), colSpec.getType());
            }

            final DataTableSpec dbColumnSpec = new DataTableSpec(dbColSpecs);

            result = new DataTableSpec(newInSpec, dbColumnSpec);
        }

        return result;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void read(final ExecutionMonitor exec, final InputConfig inputConfig,
        final DataTypeMappingConfiguration<SQLType> inputDataTypeMappingConfiguration, final RowInput dataInput,
        final OutputConfig outputConfig, final RowOutput dataOutput, final RowOutput errorOutput) throws Exception {
        final DataRowMappingConfiguration inputDataRowMappingConfiguration =
            createDataRowMappingConfiguration(inputConfig, inputDataTypeMappingConfiguration);
        // Consumption (input) paths and cell mapping
        final int[] inputCellIndices = inputDataRowMappingConfiguration.getCellIndices();
        final int[] uniqueInputCellIndices = inputDataRowMappingConfiguration.getUniqueCellIndices();
        final ConsumptionPath[] consumptionPaths = inputDataRowMappingConfiguration.getConsumptionPaths();
        final DBSession session = m_sessionReference.get();
        final int mappingLength = consumptionPaths.length;
        final DBParameters<DBDestination, DBSource>[] inputDataTypeMappingParameters =
            DBParameters.createDefault(mappingLength, session);
        // Production (output) paths
        final ProductionPath[] productionPaths = outputConfig.getProductionPaths();
        final DBParameters<DBDestination, DBSource>[] outputDataTypeMappingParameters =
            DBParameters.createDefault(productionPaths.length, session);
        // The Connection must not be in autocommit mode.
        // https://jdbc.postgresql.org/documentation/head/query.html#query-with-cursor
        try (TransactionManagingConnection connection = session.getConnectionProvider().getConnection(exec);
                LocalTransaction localTransaction = connection.beginLocalTransaction(ROLLBACK);
                DBDestination destination =
                    new DBDestination(connection.prepareStatement(outputConfig.getQuery().getQuery()))) {
            final DataCellToJavaConverter<?, ?>[] converters = new DataCellToJavaConverter[mappingLength];
            final CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>[] consumers =
                    new CellValueConsumer[mappingLength];
            for (int i = 0; i < mappingLength; i++) {
                converters[i] = consumptionPaths[i].m_converterFactory.create();
                consumers[i] = (CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>)
                        consumptionPaths[i].m_consumerFactory.create();
            }
            long startRowIndex = 0;
            long dataCounter = 1;
            DataRow inputRow;
            while ((inputRow = dataInput.poll()) != null) {
                showProgress(exec, dataCounter, startRowIndex);
                exec.checkCanceled();
                try {
                    final DataRow transformedRow = DataRows.transform(inputRow, inputCellIndices);
                    for (int i = 0; i < mappingLength; i++) {
                        try {
                            final DataCell cell = transformedRow.getCell(i);
                            final Object cellValue = cell.isMissing() ? null : converters[i].convertUnsafe(cell);
                            consumers[i].consumeCellValue(destination, cellValue, inputDataTypeMappingParameters[i]);
                        } catch (final Exception e) {
                            final Throwable cause = e.getCause();
                            final String message = cause != null ? cause.getMessage() : "Data type mapping exception";
                            throw new MappingException(message, cause);
                        }
                    }
                    try (ResultSet rs = destination.getPreparedStatment().executeQuery()) {
                        exec.checkCanceled();

                        try (DBRowOutput inputRowResult = new DefaultDBRowOutput(outputConfig.getFileStoreFactory(),
                            outputConfig.getOutputDataSpec(), outputConfig.getDBTableSpec(), rs, productionPaths,
                            outputDataTypeMappingParameters, startRowIndex)) {
                            startRowIndex = readInputRowResult(exec, inputConfig, inputRow, inputRowResult,
                                DataRows.transform(inputRow, uniqueInputCellIndices), dataOutput);
                        } catch (IOException e) {
                            LOGGER.warn("A DBRowOutput object cannot be closed.", e);
                        }
                    }
                    dataCounter++;
                } catch (final SQLException | MappingException exception) {
                    LOGGER.debug("Exception: " + exception.getMessage());
                    if (!inputConfig.isFailIfException()) {
                        final AppendedColumnRow appendedRow =
                            new AppendedColumnRow(inputRow, new StringCell(exception.getMessage()));
                        errorOutput.push(appendedRow);
                    } else {
                        throw exception;
                    }
                }
            }
        }
    }

    private static void showProgress(final ExecutionMonitor exec, final long dataCounter, final long startRowId) {
        if (startRowId > 0) {
            exec.setProgress(1.0 * dataCounter / startRowId, "Row #" + dataCounter + " of " + startRowId);
        } else {
            exec.setProgress("Writing Row #" + dataCounter);
        }
    }

    private static DataRowMappingConfiguration createDataRowMappingConfiguration(final InputConfig inputConfig,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal) throws InvalidSettingsException {
        final List<String> columnNames = inputConfig.getDataColumns();
        return new DataRowMappingConfiguration(inputConfig.getInputDataSpec(), columnNames.toArray(new String[0]),
            knimeToExternal);
    }

    private static long readInputRowResult(final ExecutionMonitor exec, final InputConfig inputConfig,
        final DataRow inputRow, final DBRowOutput inputRowResult, final DataRow destinationInputRow,
        final RowOutput dataOutput) throws CanceledExecutionException {
        exec.setMessage("Reading rows from database...");
        try {
            /* Iterate over the result of the database query and put it into the output table*/
            boolean hasDataRow = false;
            while (inputRowResult.hasNext()) {
                hasDataRow = true;
                final DataRow dataRow = inputRowResult.next();

                if (inputConfig.isAppendInputColumns()) {
                    final DataRow inRow;
                    if (inputConfig.isRetainAllColumns()) {
                        inRow = new DefaultRow(dataRow.getKey(), inputRow);
                    } else {
                        inRow = new DefaultRow(dataRow.getKey(), destinationInputRow);
                    }

                    final JoinedRow joinedRow = new JoinedRow(inRow, dataRow);

                    dataOutput.push(joinedRow);
                } else {
                    dataOutput.push(dataRow);
                }

                exec.setMessage(inputRowResult.getRowIndex() + " row(s) have been read from the database.");
            }

            long rowIndex = inputRowResult.getRowIndex();

            /* Append columns using MissingCell if no result is returned */
            if (!hasDataRow && inputConfig.isAppendInputColumns() && inputConfig.isIncludeEmptyResults()) {
                final DataCell[] cells = new DataCell[inputRowResult.getDBTableSpec().getColumnCount()];
                Arrays.fill(cells, DataType.getMissingCell());
                final RowKey rowKey = RowKey.createRowKey(inputRowResult.getRowIndex());

                final DataRow inRow;
                if (inputConfig.isRetainAllColumns()) {
                    inRow = new DefaultRow(rowKey, inputRow);
                } else {
                    inRow = new DefaultRow(rowKey, destinationInputRow);
                }

                final DataRow emptyDbRows = new DefaultRow(rowKey, cells);
                final JoinedRow joinedRow = new JoinedRow(inRow, emptyDbRows);

                dataOutput.push(joinedRow);
                rowIndex = rowIndex + 1;
            }

            return rowIndex;

        } catch (InterruptedException e) {
            throw new CanceledExecutionException();
        }
    }

}
