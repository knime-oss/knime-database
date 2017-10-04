/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   2017. okt. 3. (Mor_Kalla): created
 */
package org.knime.database.api.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.database.StatementManipulator;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.DBMetaDataReader;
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
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.types.KNIME2DBTypeConverter;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor_Kalla
 */
public class DefaultDBWriter implements DBWriter {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBWriter.class);

    private Connection m_connection;
    private DBMetaDataReader m_dbMetaDataReader;
    private DBTypeConverterRegistry m_dbTypeConverterRegistry;
    private KNIMEDBProperties m_knimeDbProps;

    private boolean m_allowSpacesInColumnNames = true;
    private StatementManipulator m_statementManipulator;

    /**
     * @param connection
     * @param knimeDbProps
     * @param dbMetaDataReader
     * @param dbTypeConverterRegistry
     */
    public DefaultDBWriter(final Connection connection, final KNIMEDBProperties knimeDbProps,  final DBMetaDataReader dbMetaDataReader, final DBTypeConverterRegistry dbTypeConverterRegistry ) {
        super();
        m_connection = connection;
        m_knimeDbProps = knimeDbProps;
        m_dbMetaDataReader = dbMetaDataReader;
        m_dbTypeConverterRegistry = dbTypeConverterRegistry;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addStatusListener(final DMLStatusListener listener) {
        // TODO Auto-generated method stub

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addWarningListener(final DMLWarningListener listener) {
        // TODO Auto-generated method stub

    }

    /**
     * {@inheritDoc}
     * @throws InterruptedException
     * @throws SQLException
     */
    @Override
    public DMLResult insert(final ExecutionMonitor exec, final DBSchemaObject table, final InsertParameters params)
        throws CanceledExecutionException, InterruptedException, SQLException {
        exec.checkCanceled();

        RowInput rowInput = params.getRowInput();
        DataTableSpec dataTableSpec = rowInput.getDataTableSpec();

        SQLQuery query = new SQLQuery("SELECT * FROM " + table.getName());
        ResultSetMetaData resultSetMetaData = m_dbMetaDataReader.readQueryMetaData(exec, query);

        final Map<String, Integer> columnNames = getColumnNames(dataTableSpec);
        //TODO false- insertnull
        boolean insertNullForMissingCols = false;
        final String columnNamesForInsertStatement = getColumnNamesForInsertStatement(dataTableSpec, resultSetMetaData, insertNullForMissingCols, columnNames);

        final int[] metaDataMapToDataTAbleSpec = mapMetaDataWithDataTableSpec(resultSetMetaData, columnNames);

        KNIME2DBTypeConverterFactory[] knime2DBTypeConverterFactories =  m_dbTypeConverterRegistry.getConverter(m_knimeDbProps, dataTableSpec, table.getSchemaName(), table.getName());

        final String insertStamtement =
                createInsertStatment(table.getName(), columnNamesForInsertStatement.toString(), metaDataMapToDataTAbleSpec, insertNullForMissingCols);

        KNIME2DBTypeConverter[] knime2DBTypeConverters = getKnime2DBConverterArray(dataTableSpec, knime2DBTypeConverterFactories);


        LOGGER.debug("Executing SQL statement as prepareStatement: " + insertStamtement);
        final PreparedStatement ps = m_connection.prepareStatement(insertStamtement);

        DataRow row;
        while( (row = rowInput.poll()) != null) {
            for (int i = 0; i < metaDataMapToDataTAbleSpec.length; i++) {
                if (metaDataMapToDataTAbleSpec[i] != -1 ) {
                    final DataCell cell = row.getCell(metaDataMapToDataTAbleSpec[i]);
                    knime2DBTypeConverters[metaDataMapToDataTAbleSpec[i]].writeValue(ps, i+1, cell);
                }
            }
            ps.execute();
        }

        return null;
    }

    private KNIME2DBTypeConverter[] getKnime2DBConverterArray(final DataTableSpec dataTableSpec, final KNIME2DBTypeConverterFactory[] knime2DBTypeConverterFactories) {
        int columnLenght = dataTableSpec.getNumColumns();
        KNIME2DBTypeConverter[] knime2DBTypeConverters = new KNIME2DBTypeConverter[columnLenght];
        for (int i=0; i < columnLenght; i++) {
            final DataColumnSpec cspec = dataTableSpec.getColumnSpec(i);
            knime2DBTypeConverters[i] = knime2DBTypeConverterFactories[i].getConverter(m_knimeDbProps, cspec.getType());
        }
        return knime2DBTypeConverters;
    }

    private int[] mapMetaDataWithDataTableSpec(final ResultSetMetaData resultSetMetaData, final Map<String, Integer> columnNames)
        throws SQLException {
        final int[] mapping = new int[resultSetMetaData.getColumnCount()];
        for (int i = 0; i < mapping.length; i++) {
            String name = replaceColumnName(resultSetMetaData.getColumnName(i + 1).toLowerCase());
            if (!columnNames.containsKey(name)) {
                mapping[i] = -1;
            }else {
                mapping[i] = columnNames.get(name);
            }
         }
        return mapping;
    }

    private String getColumnNamesForInsertStatement(final DataTableSpec dataTableSpec, final ResultSetMetaData resultSetMetaData, final boolean insertNullForMissingCols,
                                                    final Map<String, Integer> columnNames) throws SQLException {
        ArrayList<String> columnNotInSpec = new ArrayList<>(columnNames.keySet());

        final String columnNamesForInsertStatement =
            createColumnNamesForInsertStatement(resultSetMetaData, insertNullForMissingCols, columnNames, columnNotInSpec);

        if (hasTableSpecInvalidColumn(columnNotInSpec)) {
            throw new RuntimeException("No. of columns in input"
                    + " table > in database; not existing columns: "
                    + columnNotInSpec.toString());
        }

        return columnNamesForInsertStatement;
    }

    private String createColumnNamesForInsertStatement(final ResultSetMetaData resultSetMetaData, final boolean insertNullForMissingCols,
        final Map<String, Integer> columnNames, final ArrayList<String> columnNotInSpec) throws SQLException {
        final StringBuilder columnNamesForInsertStatement = new StringBuilder("(");
        for (int i = 0; i < resultSetMetaData.getColumnCount(); i++) {
            String dbColName = replaceColumnName(resultSetMetaData.getColumnName(i + 1));
            if (columnNames.containsKey(dbColName.toLowerCase())) {
                columnNotInSpec.remove(dbColName.toLowerCase());
                columnNamesForInsertStatement.append(dbColName).append(',');
            } else if (insertNullForMissingCols) {
                columnNamesForInsertStatement.append(dbColName).append(',');
            }
        }

        if (resultSetMetaData.getColumnCount() > 0) {
            columnNamesForInsertStatement.deleteCharAt(columnNamesForInsertStatement.length() - 1);
        }
        columnNamesForInsertStatement.append(')');

        return columnNamesForInsertStatement.toString();
    }

    /**
     * @param table
     * @param columnNames
     * @param mapping
     * @param insertNullForMissingCols
     * @return the insert statement
     */
    protected String createInsertStatment(final String table, final String columnNames, final int[] mapping, final boolean insertNullForMissingCols) {
        final StringBuilder wildcard = new StringBuilder("(");
        boolean first = true;
        for (int i = 0; i < mapping.length; i++) {
            if (mapping[i] >= 0 || insertNullForMissingCols) {

                if (first) {
                    first = false;
                } else {
                    wildcard.append(", ");
                }
                wildcard.append("?");
            }
        }
        wildcard.append(")");
        final String query = "INSERT INTO " + table + " " + columnNames + " VALUES " + wildcard;
        return query;
    }


    private boolean hasTableSpecInvalidColumn(final ArrayList<String> columnNotInSpec) {
        return columnNotInSpec.size() > 0;
    }

    private Map<String, Integer> getColumnNames(final DataTableSpec dataTableSpec) {
        final Map<String, Integer> columnNames = new LinkedHashMap<>();
        for (int i = 0; i < dataTableSpec.getNumColumns(); i++) {
            String colName = replaceColumnName(dataTableSpec.getColumnSpec(i).getName());
            columnNames.put(colName.toLowerCase(), i);
        }
        return columnNames;
    }

    /**
     * @param oldName old column name
     * @return new column name
     */
    protected String replaceColumnName(final String oldName) {
        final String colName;
        if (!m_allowSpacesInColumnNames) {
            //TK_TODO: this might replace not only spaces!!!
            colName = oldName.replaceAll("[^a-zA-Z0-9]", "_");
        } else {
            colName = oldName;
        }
        return colName;
        //return m_statementManipulator.quoteIdentifier(colName);
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult update(final ExecutionMonitor exec, final DBSchemaObject table, final UpdateParameters params)
        throws CanceledExecutionException {
        // TODO Auto-generated method stub
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult merge(final ExecutionMonitor exec, final DBSchemaObject table, final MergeParameters params)
        throws CanceledExecutionException {
        // TODO Auto-generated method stub
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DMLResult delete(final ExecutionMonitor exec, final DBSchemaObject table, final DeleteParameters params)
        throws CanceledExecutionException {
        // TODO Auto-generated method stub
        return null;
    }

}
