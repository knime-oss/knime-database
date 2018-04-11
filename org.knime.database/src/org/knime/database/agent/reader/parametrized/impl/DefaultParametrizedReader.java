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
 *
 * History
 *   Mar 22, 2018 (Viktor_Buria): created
 */
package org.knime.database.agent.reader.parametrized.impl;

import java.io.IOException;
import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.RowKey;
import org.knime.core.data.append.AppendedColumnRow;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.JoinedRow;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.util.UniqueNameGenerator;
import org.knime.database.DBRowOutput;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.agent.reader.impl.DefaultDBRowOutput;
import org.knime.database.agent.reader.parametrized.InputConfig;
import org.knime.database.agent.reader.parametrized.OutputConfig;
import org.knime.database.agent.reader.parametrized.ParametrizedReader;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.KNIME2DBTypeConverter;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.model.DBColumn;
import org.knime.database.session.DBSession;

/**
 * Default implementation for the {@code ParametrizedReader} interface.
 *
 * @author Viktor Buria
 */
public class DefaultParametrizedReader implements ParametrizedReader {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultParametrizedReader.class);

    // TODO: AP-9135: should be provided by Attributes
    private static final int DEFAULT_FETCH_SIZE = 10_000;

    private final AttributeValueRepository m_attributeValues;

    private final ConnectionProvider m_connectionProvider;

    private final DBSQLDialect m_dialect;

    private final DBSQLDialectParameters m_dialectParameters;

    /**
     * Constructs the default implementation of {@code ParametrizedReader}.
     *
     * @param session the database session object
     */
    public DefaultParametrizedReader(final DBSession session) {
        m_connectionProvider = session;
        m_attributeValues = session.getAgent().getAttributeValues();
        m_dialect = session.getAgent().getDialect();
        m_dialectParameters = session.getAgent().getDialectParameters();
    }

    @Override
    public OutputConfig createDataOutputConfig(final InputConfig inputConfig, final SQLQuery query)
        throws SQLException {
        final SQLQuery metadataQuery = m_dialect.dataManipulation().forMetadataOnly(query, m_dialectParameters);

        try (Connection connection = m_connectionProvider.getConnection();
                PreparedStatement stmt = connection.prepareStatement(metadataQuery.getQuery())) {

            final Map<Integer, KNIME2DBTypeConverter> columnIndexToConverterMap =
                createColumnIndexToConverterMap(inputConfig);

            // fulfill the "?" parameters by NULL values
            int index = 1;
            for (Map.Entry<Integer, KNIME2DBTypeConverter> entry : columnIndexToConverterMap.entrySet()) {
                final KNIME2DBTypeConverter converter = entry.getValue();
                stmt.setNull(index++, converter.getSQLType().getVendorTypeNumber());
            }

            try (ResultSet rs = stmt.executeQuery()) {
                final ResultSetMetaData metaData = rs.getMetaData();

                int columnCount = metaData.getColumnCount();
                final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[columnCount];
                for (int i = 0; i < columnCount; i++) {
                    final SQLType sqlType = JDBCType.valueOf(metaData.getColumnType(i + 1));
                    converterFactories[i] =
                        DefaultDBTypeConverterRegistry.getInstance().getDB2KnimeDefaultConverter(sqlType);
                }

                DataTableSpec outputDataSpec = DBMetaDataHelper.createKNIMETableSpec(metaData, converterFactories);

                outputDataSpec = appendInputColumns(inputConfig, outputDataSpec);

                final DBColumn[] dbColumns = DBMetaDataHelper.createDBTableSpec(metaData);

                return new OutputConfig(query, outputDataSpec, dbColumns, converterFactories);
            }
        }
    }

    private DataTableSpec appendInputColumns(final InputConfig inputConfig, final DataTableSpec outputDataSpec) {

        DataTableSpec result = outputDataSpec;

        if (inputConfig.isAppendInputColumns()) {

            // Create out DataTableSpec for input table
            final DataTableSpec newInSpec;
            if (inputConfig.isRetainAllColumns()) {
                newInSpec = inputConfig.getInputDataSpec();
            } else {
                final DataColumnSpec[] inColSpecs = new DataColumnSpec[inputConfig.getDataColumns().size()];
                for (int i = 0; i < inColSpecs.length; i++) {
                    inColSpecs[i] = inputConfig.getInputDataSpec().getColumnSpec(inputConfig.getDataColumns().get(i));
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

    @Override
    public void readData(final ExecutionMonitor exec, final InputConfig inputConfig, final RowInput dataInput,
        final OutputConfig outputConfig, final RowOutput dataOutput, final RowOutput errorOutput)
        throws CanceledExecutionException, SQLException, InterruptedException {

        final Map<Integer, KNIME2DBTypeConverter> columnIndexToConverterMap =
            createColumnIndexToConverterMap(inputConfig);
        final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();
        try (Connection connection = m_connectionProvider.getConnection();
                PreparedStatement stmt = connection.prepareStatement(outputConfig.getQuery().getQuery())) {

            long startRowIndex = 0;
            long dataCounter = 1;
            DataRow inputRow;
            while ((inputRow = dataInput.poll()) != null) {

                showProgress(exec, dataCounter, startRowIndex);

                exec.checkCanceled();

                try {
                    // Prepare statement for execution by fulfilling parameters
                    int index = 1;
                    for (Map.Entry<Integer, KNIME2DBTypeConverter> entry : columnIndexToConverterMap.entrySet()) {
                        final KNIME2DBTypeConverter converter = entry.getValue();
                        converter.writeValue(stmt, index++, inputRow.getCell(entry.getKey()));
                    }

                    try (ResultSet rs = stmt.executeQuery()) {

                        exec.checkCanceled();

                        rs.setFetchSize(DEFAULT_FETCH_SIZE);

                        final DB2KNIMETypeConverter[] converters = getConvertersFromConverterFactories(
                            outputConfig.getConverterFactories(), blobFactory, rs.getMetaData());

                        try (DBRowOutput inputRowResult = new DefaultDBRowOutput(outputConfig.getOutputDataSpec(),
                            outputConfig.getDBColumns(), rs, converters, startRowIndex)) {

                            final DataCell[] inputCells = columnIndexToConverterMap.keySet().stream()
                                .map(inputRow::getCell).toArray(DataCell[]::new);

                            startRowIndex =
                                readInputRowResult(exec, inputConfig, inputRow, inputRowResult, inputCells, dataOutput);
                        } catch (IOException e) {
                            LOGGER.warn("A DBRowOutput object cannot be closed.", e);
                        }
                    }

                    dataCounter++;
                } catch (SQLException ex) {
                    LOGGER.debug("SQLException: " + ex.getMessage());

                    if (!inputConfig.isFailIfException()) {
                        final AppendedColumnRow appendedRow =
                            new AppendedColumnRow(inputRow, new StringCell(ex.getMessage()));
                        errorOutput.push(appendedRow);
                    } else {
                        throw new SQLException(ex);
                    }
                }
            }
        }
    }

    private void showProgress(final ExecutionMonitor exec, final long dataCounter, final long startRowId) {
        if (startRowId > 0) {
            exec.setProgress(1.0 * dataCounter / startRowId, "Row #" + dataCounter + " of " + startRowId);
        } else {
            exec.setProgress("Writing Row #" + dataCounter);
        }
    }

    private Map<Integer, KNIME2DBTypeConverter> createColumnIndexToConverterMap(final InputConfig inputConfig) {
        final Map<Integer, KNIME2DBTypeConverter> result = new LinkedHashMap<>();

        final DataTableSpec paramsSpec = inputConfig.getInputDataSpec();
        final DBTypeConverterRegistry typeRegistry = DefaultDBTypeConverterRegistry.getInstance();
        for (String dataColumn : inputConfig.getDataColumns()) {

            final int columnIndex = paramsSpec.findColumnIndex(dataColumn);

            final DataType colDataType = paramsSpec.getColumnSpec(columnIndex).getType();

            final KNIME2DBTypeConverterFactory converterFactory = typeRegistry.getKnime2DBDefaultConverter(colDataType);
            final KNIME2DBTypeConverter converter = converterFactory.getConverter(m_attributeValues, colDataType);

            result.put(columnIndex, converter);
        }

        return result;
    }

    private DB2KNIMETypeConverter[] getConvertersFromConverterFactories(
        final DB2KNIMETypeConverterFactory[] converterFactories, final BinaryObjectCellFactory blobFactory,
        final ResultSetMetaData resultSetMetaData) throws SQLException {

        final DB2KNIMETypeConverter[] converterArray = new DB2KNIMETypeConverter[converterFactories.length];

        for (int i = 0; i < converterFactories.length; i++) {
            converterArray[i] =
                converterFactories[i].getConverter(m_attributeValues, blobFactory, resultSetMetaData, i + 1);
        }

        return converterArray;
    }

    private long readInputRowResult(final ExecutionMonitor exec, final InputConfig inputConfig, final DataRow inputRow,
        final DBRowOutput inputRowResult, final DataCell[] inputCells, final RowOutput dataOutput)
        throws CanceledExecutionException {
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
                        inRow = new DefaultRow(dataRow.getKey(), inputCells);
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
                final DataCell[] cells = new DataCell[inputRowResult.getDBTableSpec().length];
                Arrays.fill(cells, DataType.getMissingCell());
                final RowKey rowKey = RowKey.createRowKey(inputRowResult.getRowIndex());

                final DataRow inRow;
                if (inputConfig.isRetainAllColumns()) {
                    inRow = new DefaultRow(rowKey, inputRow);
                } else {
                    inRow = new DefaultRow(rowKey, inputCells);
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
