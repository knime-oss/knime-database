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
import static org.knime.database.agent.writer.impl.DefaultDBWriter.ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE;
import static org.knime.database.connection.transaction.LocalTransaction.CompletionAction.ROLLBACK;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.RowKey;
import org.knime.core.data.append.AppendedColumnRow;
import org.knime.core.data.collection.CollectionCellFactory;
import org.knime.core.data.collection.ListCell;
import org.knime.core.data.container.CellFactory;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.KnimeToExternalMapper;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.JoinedRow;
import org.knime.core.data.def.StringCell;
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
import org.knime.database.agent.reader.FileStoreFactoryCreator;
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
    public <R> R read(final ExecutionMonitor exec, final FileStoreFactoryCreator fileStoreFactory,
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
    public <R> R read(final ExecutionMonitor exec, final FileStoreFactoryCreator fileStoreFactory,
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
     * @param fileStoreFactory {@link FileStoreFactoryCreator} which may be used for creating {@link CellFactory}s.
     * @param rs {@link ResultSet} to loop over
     * @param dbTableSpec {@link DBTableSpec}
     * @param productionPaths {@link ProductionPath}s
     * @param startRowIndex the initial row index
     * @return {@link DBRowOutput} the result of the {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if something happens while reading from the database
     */
    protected DBRowOutput readResult(final ExecutionMonitor exec, final FileStoreFactoryCreator fileStoreFactory,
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
     * @param fileStoreFactory {@link FileStoreFactoryCreator} which may be used for creating {@link CellFactory}s.
     * @param rs {@link ResultSet} to loop over
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @param startRowIndex the initial row index
     * @return {@link DBRowOutput} the result of the {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if something happens while reading from the database
     */
    protected DBRowOutput readResult(final ExecutionMonitor exec, final FileStoreFactoryCreator fileStoreFactory,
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
    public OutputConfig createOutputConfig(final ExecutionMonitor exec, final FileStoreFactoryCreator fileStoreFactory,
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
                for (int i = 0; i < inputConfig.getNumberOfValuesPerQuery(); i++) {
                    statement.setNull(index++,
                        ((SQLType)consumptionPath.m_consumerFactory.getDestinationType()).getVendorTypeNumber());
                }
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

        if (inputConfig.isAggregateByRow()) {
            final DataColumnSpec[] dbColSpecs = new DataColumnSpec[result.getNumColumns()];

            for (int i = 0; i < dbColSpecs.length; i++) {
                final DataColumnSpec inputColSpec = result.getColumnSpec(i);
                final DataColumnSpec colSpec = new DataColumnSpecCreator(inputColSpec.getName(),
                    ListCell.getCollectionType(inputColSpec.getType())).createSpec();
                dbColSpecs[i] = colSpec;
            }

            result = new DataTableSpec(dbColSpecs);
        }
        if (inputConfig.isAppendInputColumns()) {
            // Create out DataTableSpec for input table
            final DataTableSpec newInSpec;
            if (inputConfig.isRetainAllColumns()) {
                newInSpec = createTableSpecFromColumns(inputConfig.getInputDataSpec(), inputConfig.isReadByGroup(),
                    inputConfig.getInputDataSpec().getColumnNames());
            } else {
                // Every input column is added only once, even if they will be used multiple times as parameters.
                // The input columns are listed in the order they are first encountered in the mapping.
                final Set<String> uniqueColumnNames = new LinkedHashSet<>(inputConfig.getDataColumns());
                newInSpec = createTableSpecFromColumns(inputConfig.getInputDataSpec(), inputConfig.isReadByGroup(),
                    uniqueColumnNames.toArray(String[]::new));
            }

            // Create DataTableSpec for database columns, rename if necessary
            final UniqueNameGenerator generator = new UniqueNameGenerator(newInSpec);
            final DataColumnSpec[] dbColSpecs = new DataColumnSpec[result.getNumColumns()];
            for (int i = 0; i < dbColSpecs.length; i++) {
                final DataColumnSpec colSpec = result.getColumnSpec(i);
                dbColSpecs[i] = generator.newColumn(colSpec.getName(), colSpec.getType());
            }

            final DataTableSpec dbColumnSpec = new DataTableSpec(dbColSpecs);
            result = new DataTableSpec(newInSpec, dbColumnSpec);
        }
        return result;
    }

    private static DataTableSpec createTableSpecFromColumns(final DataTableSpec dataTableSpec,
        final boolean readByGroup, final String[] columnNames) {
        final DataColumnSpec[] result = new DataColumnSpec[columnNames.length];

        for (int i = 0; i < columnNames.length; i++) {
            final DataColumnSpec dataColumnSpec = dataTableSpec.getColumnSpec(columnNames[i]);

            if (readByGroup) {
                final DataColumnSpecCreator crSpec = new DataColumnSpecCreator(dataColumnSpec);
                crSpec.setType(ListCell.getCollectionType(dataColumnSpec.getType()));
                result[i] = crSpec.createSpec();
            } else {
                result[i] = dataColumnSpec;
            }
        }
        return new DataTableSpec(result);
    }

    @Override
    public void read(final ExecutionMonitor exec, final InputConfig inputConfig,
        final DataTypeMappingConfiguration<SQLType> inputDataTypeMappingConfiguration, final RowInput dataInput,
        final OutputConfig outputConfig, final RowOutput dataOutput, final RowOutput errorOutput) throws Exception {
        final DataRowMappingConfiguration inputDataRowMappingConfiguration =
            createDataRowMappingConfiguration(inputConfig, inputDataTypeMappingConfiguration);
        // Consumption (input) paths and cell mapping
        final ConsumptionPath[] consumptionPaths = inputDataRowMappingConfiguration.getConsumptionPaths();
        final DBSession session = m_sessionReference.get();
        final boolean checkMissing = session.getAttributeValues().get(ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE);
        final ProductionPath[] productionPaths = outputConfig.getProductionPaths();

        DBParameters<DBDestination, DBSource>[] inputDataTypeMappingParameters =
            createDBParameters(inputDataRowMappingConfiguration.getColumns(), inputConfig.getNumberOfValuesPerQuery(),
                session, inputConfig.getNumberOfValuesPerQuery(), checkMissing);
        // Production (output) paths
        final DBParameters<DBDestination, DBSource>[] outputDataTypeMappingParameters =
            DBParameters.createDefault(productionPaths.length, session);
        // The Connection must not be in autocommit mode.
        // https://jdbc.postgresql.org/documentation/head/query.html#query-with-cursor
        try (TransactionManagingConnection connection = session.getConnectionProvider().getConnection(exec);
                LocalTransaction localTransaction = connection.beginLocalTransaction(ROLLBACK);
                DBDestination destination =
                    new DBDestination(connection.prepareStatement(outputConfig.getQuery().getQuery()))) {

            final KnimeToExternalMapper<DBDestination, DBParameters<DBDestination, DBSource>> mapper =
                createMapper(consumptionPaths, inputConfig.getNumberOfValuesPerQuery());

            final List<DataRow> inputRows = new ArrayList<DataRow>();
            long startRowIndex = 0;
            long dataCounter = 1;
            DataRow inputRow;

            while ((inputRow = dataInput.poll()) != null) {
                showProgress(exec, dataCounter, startRowIndex);
                exec.checkCanceled();
                inputRows.add(inputRow);

                if (inputRows.size() == inputConfig.getNumberOfValuesPerQuery()) {

                    startRowIndex = doRead(exec, inputConfig, outputConfig, dataOutput, errorOutput,
                        destination, inputDataRowMappingConfiguration, inputDataTypeMappingParameters,
                        outputDataTypeMappingParameters, mapper, inputRows, startRowIndex);
                    inputRows.clear();
                }
                dataCounter++;
            }

            if (!inputRows.isEmpty()) {
                inputDataTypeMappingParameters = createDBParameters(inputDataRowMappingConfiguration.getColumns(),
                    inputConfig.getNumberOfValuesPerQuery(), session, inputRows.size(), checkMissing);

                doRead(exec, inputConfig, outputConfig, dataOutput,
                    errorOutput, destination, inputDataRowMappingConfiguration, inputDataTypeMappingParameters,
                    outputDataTypeMappingParameters, mapper, inputRows, startRowIndex);
            }
        }
    }

    private static long doRead(final ExecutionMonitor exec, final InputConfig inputConfig,
        final OutputConfig outputConfig, final RowOutput dataOutput, final RowOutput errorOutput,
        final DBDestination destination, final DataRowMappingConfiguration inputDataRowMappingConfiguration,
        final DBParameters<DBDestination, DBSource>[] inputDataTypeMappingParameters,
        final DBParameters<DBDestination, DBSource>[] outputDataTypeMappingParameters,
        final KnimeToExternalMapper<DBDestination, DBParameters<DBDestination, DBSource>> mapper,
        final List<DataRow> inputRows, final long startRowIndex) throws Exception {

        final int[] inputCellIndices = inputDataRowMappingConfiguration.getCellIndices();
        final int[] uniqueInputCellIndices = inputDataRowMappingConfiguration.getUniqueCellIndices();
        final ProductionPath[] productionPaths = outputConfig.getProductionPaths();

        try {
            final DataRow dataRow =
                    transformToSingleRow(inputRows, inputCellIndices, inputConfig.getNumberOfValuesPerQuery());
            mapper.map(dataRow, destination, inputDataTypeMappingParameters);

            try (@SuppressWarnings("resource") //for the prepared statement which we reuse
            ResultSet rs = destination.getPreparedStatment().executeQuery()) {
                exec.checkCanceled();
                try (DBRowOutput inputRowResult = new DefaultDBRowOutput(outputConfig.getFileStoreFactoryCreator(),
                    outputConfig.getOutputDataSpec(), outputConfig.getDBTableSpec(), rs, productionPaths,
                    outputDataTypeMappingParameters, startRowIndex)) {
                    if (inputConfig.isAggregateByRow()) {
                        return readInputRowResultAggregated(exec, inputConfig, inputRows, inputRowResult, dataOutput,
                            uniqueInputCellIndices);
                    }
                    return readInputRowResult(exec, inputConfig, inputRows,
                    inputRowResult, dataOutput, uniqueInputCellIndices);
                } catch (IOException e) {
                    LOGGER.warn("A DBRowOutput object cannot be closed.", e);
                }
            }

        } catch (final Exception exception) {
            LOGGER.debug("Exception: " + exception.getMessage());
            if (!inputConfig.isFailIfException()) {
                final int[] allCellIndices =
                    IntStream.range(0, inputConfig.getInputDataSpec().getNumColumns()).toArray();

                final DataCell[] cells =
                    createDataCellsFromRows(inputRows, allCellIndices, inputConfig.isReadByGroup());
                final DataRow row = new DefaultRow(inputRows.get(0).getKey(), cells);
                final AppendedColumnRow appendedRow =
                    new AppendedColumnRow(row, new StringCell(exception.getMessage()));

                errorOutput.push(appendedRow);
            } else {
                throw exception;
            }
        }
        return startRowIndex;
    }

    @SuppressWarnings("unchecked")
    private static DBParameters<DBDestination, DBSource>[] createDBParameters(final String[] columns,
        final int numberOfValuesPerQuery, final DBSession session, final int checkMissingSize,
        final boolean checkMissingAttrValue) {

        final DBParameters<DBDestination, DBSource>[] result =
            new DBParameters[columns.length * numberOfValuesPerQuery];

        int index = 0;
        for (int colIdx = 0; colIdx < columns.length; colIdx++) {
            for (int j = 0; j < numberOfValuesPerQuery; j++) {

                final boolean checkMissing = j < checkMissingSize ? checkMissingAttrValue : false;

                result[index] = new DBParameters<>(index + 1, columns[colIdx], checkMissing, checkMissing, session);
                index++;
            }
        }
        return result;
    }

    private static KnimeToExternalMapper<DBDestination, DBParameters<DBDestination, DBSource>>
        createMapper(final ConsumptionPath[] currentConsumptionPaths, final int numberOfValuesPerQuery) {

        final ConsumptionPath[] newConsumptionPaths =
                new ConsumptionPath[currentConsumptionPaths.length * numberOfValuesPerQuery];

        int index = 0;
        for (int i = 0; i < currentConsumptionPaths.length; i++) {
            for (int j = 0; j < numberOfValuesPerQuery; j++) {
                newConsumptionPaths[index] = currentConsumptionPaths[i];
                index++;
            }
        }
        return MappingFramework.createMapper(newConsumptionPaths);
    }

    private static DataRow transformToSingleRow(final List<DataRow> inputRows, final int[] inputCellIndices,
        final int numberOfValuesPerQuery) {

        final DataCell[] result = new DataCell[inputCellIndices.length * numberOfValuesPerQuery];

        int index = 0;
        for (int colIdx = 0; colIdx < inputCellIndices.length; colIdx++) {
            int rowIdx = 0;
            while (rowIdx < inputRows.size()) {
                final DataRow row = inputRows.get(rowIdx);
                result[index] = row.getCell(inputCellIndices[colIdx]);
                rowIdx++;
                index++;
            }

            while (rowIdx < numberOfValuesPerQuery) {
                result[index] = DataType.getMissingCell();
                rowIdx++;
                index++;
            }
        }

        return new DefaultRow("Row", result);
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
        final List<DataRow> inputRows, final DBRowOutput inputRowResult, final RowOutput dataOutput,
        final int[] uniqueInputCellIndices) throws CanceledExecutionException {
        exec.setMessage("Reading rows from database...");
        try {
            /* Iterate over the result of the database query and put it into the output table*/
            boolean hasDataRow = false;
            while (inputRowResult.hasNext()) {
                hasDataRow = true;
                final DataRow dbDataRow = inputRowResult.next();
                pushDataRow(inputConfig, inputRows, dataOutput, uniqueInputCellIndices, dbDataRow);
                exec.setMessage(inputRowResult.getRowIndex() + " row(s) have been read from the database.");
            }

            long resultRowIndex = inputRowResult.getRowIndex();
            /* Append columns using MissingCell if no result is returned */
            if (!hasDataRow && inputConfig.isAppendInputColumns() && inputConfig.isIncludeEmptyResults()) {
                final DataRow emptyDBRow = createEmptyDBRow(inputRowResult);
                final DataRow joinedRow = createJoinedRow(inputConfig, inputRows, uniqueInputCellIndices, emptyDBRow);
                dataOutput.push(joinedRow);
                resultRowIndex++;
            }
            return resultRowIndex;

        } catch (InterruptedException e) {
            throw new CanceledExecutionException();
        }
    }

    private static long readInputRowResultAggregated(final ExecutionMonitor exec, final InputConfig inputConfig,
        final List<DataRow> inputRows, final DBRowOutput inputRowResult, final RowOutput dataOutput,
        final int[] uniqueInputCellIndices) throws CanceledExecutionException {
        exec.setMessage("Reading rows from database...");
        try {
            /* Iterate over the result of the database query and put it into the output table*/
            final int columnCount = inputRowResult.getDBTableSpec().getColumnCount();
            @SuppressWarnings("unchecked")
            final List<DataCell>[] values = new LinkedList[columnCount];
            boolean hasDataRow = false;
            while (inputRowResult.hasNext()) {
                hasDataRow = true;
                final DataRow row = inputRowResult.next();
                for (int colIdx = 0; colIdx < columnCount; colIdx++) {
                    if (values[colIdx] == null) {
                        values[colIdx] = new LinkedList<>();
                    }
                    values[colIdx].add(row.getCell(colIdx));
                }
                exec.setMessage(inputRowResult.getRowIndex() + " row(s) have been read from the database.");
            }

            long resultRowIndex = inputRowResult.getRowIndex();
            if (hasDataRow) {
                final DataCell[] result = new DataCell[columnCount];
                for (int colIdx = 0; colIdx < columnCount; colIdx++) {
                    result[colIdx] = CollectionCellFactory.createListCell(values[colIdx]);
                }
                final DataRow dbDataRow = new DefaultRow(RowKey.createRowKey(resultRowIndex), result);
                pushDataRow(inputConfig, inputRows, dataOutput, uniqueInputCellIndices, dbDataRow);
                resultRowIndex++;
            } else if (!hasDataRow && inputConfig.isAppendInputColumns() && inputConfig.isIncludeEmptyResults()) {
                /* Append columns using MissingCell if no result is returned */
                final DataRow emptyDbRow = createEmptyDBRow(inputRowResult);
                final DataRow joinedRow = createJoinedRow(inputConfig, inputRows, uniqueInputCellIndices, emptyDbRow);
                dataOutput.push(joinedRow);
                resultRowIndex++;
            }
            return resultRowIndex;

        } catch (InterruptedException e) {
            throw new CanceledExecutionException();
        }
    }

    private static void pushDataRow(final InputConfig inputConfig, final List<DataRow> inputRows,
        final RowOutput dataOutput, final int[] uniqueInputCellIndices, final DataRow dbDataRow)
        throws InterruptedException {
        if (inputConfig.isAppendInputColumns()) {
            final DataRow joinedRow = createJoinedRow(inputConfig, inputRows, uniqueInputCellIndices, dbDataRow);
            dataOutput.push(joinedRow);
        } else {
            dataOutput.push(dbDataRow);
        }
    }

    private static DataRow createJoinedRow(final InputConfig inputConfig, final List<DataRow> inputRows,
        final int[] uniqueInputCellIndices, final DataRow dbDataRow) {
        final DataRow inRow;
        if (inputConfig.isRetainAllColumns()) {
            final int[] allCellIndices =
                IntStream.range(0, inputConfig.getInputDataSpec().getNumColumns()).toArray();
            inRow = new DefaultRow(dbDataRow.getKey(),
                createDataCellsFromRows(inputRows, allCellIndices, inputConfig.isReadByGroup()));
        } else {
            inRow = new DefaultRow(dbDataRow.getKey(),
                createDataCellsFromRows(inputRows, uniqueInputCellIndices, inputConfig.isReadByGroup()));
        }

        final JoinedRow joinedRow = new JoinedRow(inRow, dbDataRow);
        return joinedRow;
    }

    private static DataRow createEmptyDBRow(final DBRowOutput inputRowResult) {
        final RowKey rowKey = RowKey.createRowKey(inputRowResult.getRowIndex());
        final DataCell[] cells = new DataCell[inputRowResult.getDBTableSpec().getColumnCount()];
        Arrays.fill(cells, DataType.getMissingCell());
        final DataRow emptyDbRows = new DefaultRow(rowKey, cells);
        return emptyDbRows;
    }

    private static DataCell[] createDataCellsFromRows(final List<DataRow> rows, final int[] cellIndices,
        final boolean readByGroup) {
        final DataCell[] result = new DataCell[cellIndices.length];

        for (int i = 0; i < cellIndices.length; i++) {
            final int colIdx = cellIndices[i];

            if (readByGroup) {
                final List<DataCell> cells = new ArrayList<>(rows.size());

                for (int rowIdx = 0; rowIdx < rows.size(); rowIdx++) {
                    cells.add(rows.get(rowIdx).getCell(colIdx));
                }
                result[i] = CollectionCellFactory.createListCell(cells);
            } else {
                result[i] = rows.get(0).getCell(colIdx);
            }
        }

        return result;
    }
}
