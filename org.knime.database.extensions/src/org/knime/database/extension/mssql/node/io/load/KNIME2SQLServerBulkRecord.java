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

import static java.time.temporal.ChronoField.HOUR_OF_DAY;
import static java.time.temporal.ChronoField.MINUTE_OF_HOUR;
import static java.time.temporal.ChronoField.NANO_OF_SECOND;
import static java.time.temporal.ChronoField.SECOND_OF_MINUTE;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

import org.apache.commons.io.IOUtils;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.convert.java.DataCellToJavaConverter;
import org.knime.core.data.convert.java.DataCellToJavaConverterFactory;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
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

    /** Maximum scale for a date&time data type.*/
    private static final int MAX_DATE_TIME_SCALE = 7;

    private static final DateTimeFormatter TIME_FORMATTER = new DateTimeFormatterBuilder()
            .appendValue(HOUR_OF_DAY, 2)
            .appendLiteral(':')
            .appendValue(MINUTE_OF_HOUR, 2)
            .appendLiteral(':')
            .appendValue(SECOND_OF_MINUTE, 2)
            .optionalStart()
            .appendFraction(NANO_OF_SECOND, 0, MAX_DATE_TIME_SCALE, true).toFormatter();

    private static final int PROGRESS_STEP = 1000;
    /**
     * Interface used to convert {@link DataCell}s to the Objects consumed by the sql bulk loader.
     * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
     */
    public interface SQLServerConverter {
        /**
         * Converts the given {@link DataCell} into an object that is accepted by the MS JDBC driver.
         *
         * @param cell {@link DataCell} that must not be missing!
         * @return the object for the SQL Server bulk loader
         * @throws Exception if the {@link DataCell} can not be converted
         */
        Object convert(DataCell cell) throws Exception;
    }
    private RowInput m_input;

    private DataRow m_nextRow = null;

    private DBColumn[] m_columns;

    private int[] m_precisions;

    private int[] m_scales;

    private SQLServerConverter[] m_converter;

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
     * @throws InvalidSettingsException if one of the column types aren't supported
     */
    public KNIME2SQLServerBulkRecord(final ExecutionMonitor exec, final DBColumn[] columns,
        final ConsumptionPath[] consumptionPaths, final SettingsModelMSSQLLoader settings, final RowInput rowInput)
        throws InvalidSettingsException {
        m_exec = Objects.requireNonNull(exec, "exec");
        m_columns = Objects.requireNonNull(columns, "columns");
        m_settings = Objects.requireNonNull(settings, "settings");
        m_precisions = new int[consumptionPaths.length];
        m_scales = new int[consumptionPaths.length];
        m_converter = new SQLServerConverter[consumptionPaths.length];
        for (int i = 0, length = consumptionPaths.length; i < length; i++) {
            final DataCellToJavaConverterFactory<?, ?> converterFactory = consumptionPaths[i].getConverterFactory();
            final DataCellToJavaConverter<?, ?> converter = converterFactory.create();
            final Class<?> javaType = converterFactory.getDestinationType();
            final CellValueConsumerFactory<?, ?, ?, ?> consumerFactory = consumptionPaths[i].getConsumerFactory();
            final JDBCType jdbcType = (JDBCType)consumerFactory.getDestinationType();
            final SQLServerConverter sqlServerConverter;
            final int scale;
            final int precision;
            if (Double.class.equals(javaType) && (JDBCType.DECIMAL == jdbcType || JDBCType.NUMERIC == jdbcType)) {
                throw new InvalidSettingsException("Decimal and Numeric columns aren't supported in DB Loader");

            } else if (ZonedDateTime.class.equals(javaType)) {
                throw new InvalidSettingsException("Zoned Date Time columns aren't supported in DB Loader");

            } else if (Double.class.equals(javaType) && (JDBCType.FLOAT == jdbcType || JDBCType.REAL == jdbcType)) {
                //default is to use the standard converter
                sqlServerConverter = cell -> {
                    //Convert LocalDateTime to SQL Timestamp which returns the correct string that gets parsed
                    //in the SQLServerBulkCopy.writeColumnToTdsWriter() method
                    final Double v = (Double)converter.convertUnsafe(cell);
                    return v.floatValue();
                };
                precision = 0;
                //use maximum scale even though it is not used in the driver code since  Date, Time, Timestamp
                //and Datetimeoffset columns are always send as varchar e.g. string without scale
                scale = MAX_DATE_TIME_SCALE;

            } else if (LocalTime.class.equals(javaType)) {
                //default is to use the standard converter
                sqlServerConverter = cell -> {
                    //Convert LocalDateTime to SQL Timestamp which returns the correct string that gets parsed
                    //in the SQLServerBulkCopy.writeColumnToTdsWriter() method
                    final LocalTime v = (LocalTime)converter.convertUnsafe(cell);
                    return v.format(TIME_FORMATTER);
                };
                precision = 0;
                //use maximum scale even though it is not used in the driver code since  Date, Time, Timestamp
                //and Datetimeoffset columns are always send as varchar e.g. string without scale
                scale = MAX_DATE_TIME_SCALE;

            } else if (LocalDateTime.class.equals(javaType)) {
                sqlServerConverter = cell -> {
                    //Convert LocalDateTime to SQL Timestamp which returns the correct string that gets parsed
                    //in the SQLServerBulkCopy.writeColumnToTdsWriter() method
                    final LocalDateTime v = (LocalDateTime)converter.convertUnsafe(cell);
                    return Timestamp.valueOf(v);
                };
                precision = 0;
                //use maximum scale even though it is not used in the driver code since  Date, Time, Timestamp
                //and Datetimeoffset columns are always send as varchar e.g. string without scale
                scale = MAX_DATE_TIME_SCALE;

            } else if (InputStream.class.equals(javaType) && (JDBCType.LONGVARBINARY == jdbcType
                || JDBCType.BINARY == jdbcType || JDBCType.VARBINARY == jdbcType)) {
                sqlServerConverter = cell -> {
                    //Convert LocalDateTime to SQL Timestamp which returns the correct string that gets parsed
                    //in the SQLServerBulkCopy.writeColumnToTdsWriter() method
                    try (InputStream v = (InputStream)converter.convertUnsafe(cell)) {
                        return IOUtils.toByteArray(v);
                    }
                };
                //max precision for varbinary is 2^31-1 bytes which is the same as Integer.MAX_VALUE
                //https://docs.microsoft.com/en-us/sql/t-sql/data-types/binary-and-varbinary-transact-sql
                //?view=sql-server-ver15#arguments
                precision = Integer.MAX_VALUE;
                //use maximum scale even though it is not used in the driver code since  Date, Time, Timestamp
                //and Datetimeoffset columns are always send as varchar e.g. string without scale
                scale = 0;

            } else {
                //standard precision and scale
                precision = 0;
                scale = 0;
                //default is to use the standard converter
                sqlServerConverter = converter::convertUnsafe;
            }
            m_precisions[i] = precision;
            m_scales[i] = scale;
            m_converter[i] = sqlServerConverter;
        }
        IntStream.range(1, m_columns.length + 1).forEach(i -> m_columnOrdinals.add(i));
        m_rowCounter = 0;
        m_rowCount = getRowCount(rowInput);
        m_input = Objects.requireNonNull(rowInput, "rowInput");
    }

    private static long getRowCount(final RowInput rowInput) {
        if (rowInput instanceof DataTableRowInput) {
            return ((DataTableRowInput)rowInput).getRowCount();
        }
        return -1;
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
                return getPrecision((Integer)args[0]);
            case "getScale":
                return getScale((Integer)args[0]);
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

    private Object getPrecision(final int idx) {
        return m_precisions[getIdx(idx)];
    }

    private Object getScale(final int idx) {
        return m_scales[getIdx(idx)];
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
                result[i] = cell.isMissing() ? null : m_converter[i].convert(cell);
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
