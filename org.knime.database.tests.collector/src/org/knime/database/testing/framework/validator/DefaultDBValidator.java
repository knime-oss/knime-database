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

package org.knime.database.testing.framework.validator;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.extension.h2.H2AbstractDriverLocator;
import org.knime.database.model.DBColumn;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.Database;

/**
 * Default validator for the {@link Database} under test.
 *
 * @author Viktor Buria
 */
public class DefaultDBValidator implements DBValidator {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBValidator.class);

    private static final Calendar CALENDAR = Calendar.getInstance(TimeZone.getDefault());

    private final Connection m_connection;

    private final DatabaseMetaData m_metaData;

    /**
     * Constructs a {@link DefaultDBValidator} object.
     *
     * @param connection the {@link Connection} object
     * @throws SQLException if database is not available
     */
    public DefaultDBValidator(final Connection connection) throws SQLException {
        m_connection = connection;
        m_metaData = m_connection.getMetaData();
    }

    /**
     * Gets the validator's database connection.
     *
     * @return the validator's database connection.
     */
    protected Connection getConnection() {
        return m_connection;
    }

    @Override
    public void verifyMetadata(final MetadataConsumer consumer) throws SQLException {
        consumer.accept(m_metaData);
    }

    @Override
    public String getValidationQuery() {
        return H2AbstractDriverLocator.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();
    }

    @Override
    public Boolean hasTable(final String tableName) throws SQLException {
        final String sql = forMetadataOnly("SELECT 1 as tmpcol FROM " + delimit(tableName));
        try (Statement statement = m_connection.createStatement(); ResultSet rs = statement.executeQuery(sql)) {
            return TRUE;
        } catch (final Exception e) {
            return FALSE;
        }

    }

    private static String forMetadataOnly(final String sql) {
        final String tempTable = "tempTable_" + ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);
        return "SELECT * FROM (" + sql + ") " + tempTable + " WHERE (1 = 0)";
    }

    /**
     * Delimit table names and columns.
     *
     * @param identifier the table name or column to delimit
     * @return the delimited table name or column
     */
    protected String delimit(final String identifier) {
        return "\"" + identifier + "\"";
    }

    @Override
    public int queryRowNumbers(final String query) throws SQLException {
        try (Statement stmt = m_connection.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT count(1) FROM (" + query + ") a")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        }
    }

    @Override
    public int queryRowNumbers(final String tableName, final String whereClause) throws SQLException {
        return queryRowNumbers(String.format("SELECT * FROM %s %s", delimit(tableName), whereClause));
    }

    @Override
    public String getDatabaseProductName() throws SQLException {
        return m_metaData.getDatabaseProductName();
    }

    @Deprecated
    @Override
    public Object[][] executeQuery(final String query, final Comparator<Object[]> rowSorter,
        final String... returnColumns) throws SQLException {
        final List<Object[]> result = executeQuery(query, rs -> {

            final List<String> dbColumns = getResultSetColumns(rs);
            final String[] columns = returnColumns.length == 0 ? dbColumns.toArray(new String[0]) : returnColumns;

            final List<Object[]> rows = new ArrayList<>();
            while (rs.next()) {
                final Object[] row = new Object[columns.length];
                for (int i = 0; i < columns.length; i++) {
                    final String columnName = findColumn(dbColumns, columns[i]);
                    row[i] = convertToProperType(rs.getObject(columnName));
                }
                rows.add(row);
            }
            return rows;
        });

        if (rowSorter != null) {
            result.sort(rowSorter);
        }
        return result.toArray(new Object[result.size()][]);
    }

    @Override
    public Object[][] executeQuery(final String query, final Comparator<Object[]> rowSorter,
        final Column... columns) throws SQLException {

        if (columns.length == 0) {
            return executeQuery(query, rowSorter, new String[0]);
        }

        final List<Object[]> result = executeQuery(query, rs -> {

            final List<String> dbColumns = getResultSetColumns(rs);

            final List<Object[]> rows = new ArrayList<>();
            while (rs.next()) {
                final Object[] row = new Object[columns.length];
                for (int i = 0; i < columns.length; i++) {

                    final String columnName = findColumn(dbColumns, columns[i].getName());
                    final Class<?> type = columns[i].getJavaType();
                    row[i] = getValue(rs, columnName, type);
                }
                rows.add(row);
            }
            return rows;
        });

        if (rowSorter != null) {
            result.sort(rowSorter);
        }
        return result.toArray(new Object[result.size()][]);
    }

    /**
     * Returns the value for the given column.
     *
     * @param rs {@link ResultSet} to read the value from
     * @param columnName the database column name to read from
     * @param type Java class of the column to read from
     * @return the value or <code>null</code>
     * @throws SQLException if an exception occurs
     */
    protected Object getValue(final ResultSet rs, final String columnName, final Class<?> type) throws SQLException {
        final Object val;
        if (type == String.class) {
            val = rs.getString(columnName);

        } else if (type == Long.class || type == long.class) {
            val = rs.getLong(columnName);

        } else if (type == Integer.class || type == int.class) {
            val = rs.getInt(columnName);

        } else if (type == Short.class || type == short.class) {
            val = rs.getShort(columnName);

        } else if (type == Byte.class || type == byte.class) {
            val = rs.getByte(columnName);

        } else if (type == Double.class || type == double.class) {
            val = rs.getDouble(columnName);

        } else if (type == Float.class || type == float.class) {
            val = rs.getFloat(columnName);

        } else if (type == Date.class) {
            val = rs.getDate(columnName, CALENDAR);

        } else if (type == Timestamp.class) {
            val = rs.getTimestamp(columnName, CALENDAR);

        } else if (type == Time.class) {
            val = rs.getTime(columnName, CALENDAR);

        } else {
            val = rs.getObject(columnName);
        }
        return val;
    }

    @Override
    public boolean hasOnlyGivenColumns(final String query, final String... columns) throws SQLException {
        return executeQuery(query, (ResultSetFunction<Boolean>)rs -> {

            final ResultSetMetaData metadata = rs.getMetaData();
            final int columnCount = metadata.getColumnCount();
            if (columnCount != columns.length) {
                return false;
            }

            final List<String> allColumns = Arrays.stream(columns).collect(Collectors.toList());
            for (int i = 1; i <= columnCount; i++) {
                if (!allColumns.contains(metadata.getColumnLabel(i))) {
                    return false;
                }
            }

            return true;
        });
    }

    /**
     * Returns the name of all result columns.
     *
     * @param rs {@link ResultSet}
     * @return the list of column names in this {@link ResultSet}
     * @throws SQLException if an exception occurs
     */
    protected static List<String> getResultSetColumns(final ResultSet rs) throws SQLException {
        final ResultSetMetaData metaData = rs.getMetaData();
        final List<String> dbColumns = new ArrayList<>();
        for (int i = 1; i <= metaData.getColumnCount(); i++) {
            dbColumns.add(metaData.getColumnLabel(i));
        }
        return dbColumns;
    }

    private static Object convertToProperType(final Object value) {
        Object result = value;
        if (value instanceof Number) {
            final Number number = (Number)value;
            if (Double.compare(number.doubleValue(), number.intValue()) == 0) {
                result = number.intValue();
            } else if (Double.compare(number.doubleValue(), number.longValue()) == 0) {
                result = number.longValue();
            }
        }
        return result;
    }

    /**
     * Searches for the given name or throws an exception.
     *
     * @param dbColumns db column names
     * @param column name to find
     * @return the searched name or {@link IllegalArgumentException}
     * @throws IllegalArgumentException if the name is not found
     */
    protected static String findColumn(final List<String> dbColumns, final String column) {
        return dbColumns.stream().filter(dbColumn -> dbColumn.equalsIgnoreCase(column)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(column));
    }

    @Override
    public <R> R executeQuery(final String query, final ResultSetFunction<R> function) throws SQLException {
        requireNonNull(query, "query");
        LOGGER.info("Validation query: " + query);
        try (Statement statement = getConnection().createStatement(); ResultSet rs = statement.executeQuery(query)) {
            return function.apply(rs);
        }
    }

    @Override
    public Map<String, SQLType> getColumnTypeMappingFor(final DBSession session, final String query)
        throws SQLException {
        requireNonNull(session, "session");
        requireNonNull(query, "query");
        final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
        return executeQuery(forMetadataOnly(query), rs -> {
            final DBColumn[] columns;
            try {
                columns = metadataReader.getDBTableSpec(new ExecutionMonitor(), rs.getMetaData()).getColumns();
            } catch (final CanceledExecutionException exception) {
                throw new SQLException(exception);
            }
            return Stream.of(columns)
                .collect(Collectors.toMap(column -> column.getName().toLowerCase(), DBColumn::getColumnType));
        });
    }

}
