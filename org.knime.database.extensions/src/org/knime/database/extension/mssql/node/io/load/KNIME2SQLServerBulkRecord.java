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
package org.knime.database.extension.mssql.node.io.load;

import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.convert.java.DataCellToJavaConverter;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.model.DBColumn;

/**
 * Implements all the required methods from the {@code com.microsoft.sqlserver.jdbc.ISQLServerBulkData}
 * (SQL Server driver 8.x) and {@code com.microsoft.sqlserver.jdbc.ISQLServerBulkRecord} (SQL Server driver 7.x)
 * interfaces to be used in the {@code com.microsoft.sqlserver.jdbc.SQLServerBulkCopy} class.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class KNIME2SQLServerBulkRecord implements java.lang.reflect.InvocationHandler, AutoCloseable {

    private static final int PROGRESS_STEP = 1000;

    private RowInput m_input;

    private DBColumn[] m_columns;

    private DataRow m_nextRow = null;

    @SuppressWarnings("rawtypes")
    private DataCellToJavaConverter[] m_consumer;

    private ExecutionMonitor m_exec;

    private long m_rowCounter;

    private final long m_rowCount;

    private final Set<Integer> m_columnOrdinals = new LinkedHashSet<>();

    private SettingsModelMSSQLLoader m_settings;

    /**
     * Constructor.
     *
     * @param exec {@link ExecutionMonitor} to provide progress
     * @param columns the {@link DBColumn}s of the destination table
     * @param consumptionPaths the {@link ConsumptionPath}s to use when creating the Java objects
     * @param settings the {@link SettingsModelMSSQLLoader} that provides the
     *            {@code com.microsoft.sqlserver.jdbc.SQLServerBulkCopyOptions}
     * @param rowInput the {@link RowInput} that contains the rows to write to the database
     */
    public KNIME2SQLServerBulkRecord(final ExecutionMonitor exec, final DBColumn[] columns,
        final ConsumptionPath[] consumptionPaths, final SettingsModelMSSQLLoader settings, final RowInput rowInput) {
        m_exec = Objects.requireNonNull(exec, "exec");
        m_columns = Objects.requireNonNull(columns, "columns");
        m_settings = Objects.requireNonNull(settings, "settings");
        m_consumer = new DataCellToJavaConverter[consumptionPaths.length];
        for (int i = 0, length = consumptionPaths.length; i < length; i++) {
            m_consumer[i] = consumptionPaths[i].getConverterFactory().create();
        }
        IntStream.range(1, m_columns.length + 1).forEach(i -> m_columnOrdinals.add(i));
        m_rowCounter = 0;
        if (rowInput instanceof DataTableRowInput) {
            m_rowCount = ((DataTableRowInput)rowInput).getRowCount();
        } else {
            m_rowCount = -1;
        }
        m_input = Objects.requireNonNull(rowInput, "rowInput");
    }

    /**
     * Returns the settings mode with the SQLServerBulkCopyOptions.
     *
     * @return the {@link SettingsModelMSSQLLoader}
     */
    public SettingsModelMSSQLLoader getSettings() {
        return m_settings;
    }

    @Override
    public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
        //we only implement the methods of the ISQLServerBulkRecord interface that are needed for the data upload
        //e.g. the one from the ISQLServerBulkData interface
        switch (method.getName()) {
            case "next":
                return next();
            case "getRowData":
                return getRowData();
            case "getColumnName":
                return getColumnName((Integer)args[0]);
            case "getPrecision":
                //we always return 0
                return 0;
            case "getScale":
                //we always return 0
                return 0;
            case "getColumnType":
                return getColumnType((Integer)args[0]);
            case "getColumnOrdinals":
                return getColumnOrdinals();
        }
        throw new UnsupportedOperationException();
    }

    @Override
    public void close() throws Exception {
        m_nextRow = null;
        m_input.close();
    }

    private String getColumnName(final int idx) {
        return m_columns[getIdx(idx)].getName();
    }

    private Set<Integer> getColumnOrdinals() {
        return m_columnOrdinals;
    }

    private int getColumnType(final int idx) {
        final Integer sqlType = m_columns[getIdx(idx)].getColumnType().getVendorTypeNumber();
        return sqlType;
    }

    private boolean next() throws SQLException {
        try {
            m_nextRow = m_input.poll();
        } catch (InterruptedException ex) {
            throw new SQLException("Could not fetch next row from RowInput", ex);
        }
        return m_nextRow != null;
    }

    @SuppressWarnings("unchecked")
    private Object[] getRowData() throws SQLException {
        if (m_nextRow == null) {
            return null;
        }
        try {
            if (++m_rowCounter % PROGRESS_STEP == 0) {
                if (m_rowCount > 0) {
                    m_exec.setProgress(m_rowCounter / (double)m_rowCount,
                        "Writing row " + m_rowCounter + " of " + m_rowCount);
                } else {
                    m_exec.setProgress("Writing row " + m_rowCounter);
                }
                m_exec.checkCanceled();
            }
            final int numCells = m_nextRow.getNumCells();
            final Object[] result = new Object[numCells];
            int i = 0;
            for (DataCell cell : m_nextRow) {
                result[i] = cell.isMissing() ? null : m_consumer[i].convertUnsafe(cell);
                i++;
            }
            return result;
        } catch (Exception ex) {
            throw new SQLException(ex);
        }
    }

    private static int getIdx(final int idx) {
        return idx - 1;
    }
}
