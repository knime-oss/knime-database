package org.knime.database.testing.framework.validator;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;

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
import java.util.Objects;
import java.util.TimeZone;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.core.node.NodeLogger;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.extension.h2.H2DriverLocator;
import org.knime.database.model.DBColumn;
import org.knime.database.testing.framework.DBValidator;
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
        return H2DriverLocator.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();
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
    public final Object[][] executeQuery(final String query, final Comparator<Object[]> rowSorter,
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

                    if (type == String.class) {
                        row[i] = rs.getString(columnName);

                    } else if (type == Long.class) {
                        row[i] = rs.getLong(columnName);

                    } else if (type == Integer.class) {
                        row[i] = rs.getInt(columnName);

                    } else if (type == Short.class) {
                        row[i] = rs.getShort(columnName);

                    } else if (type == Byte.class) {
                        row[i] = rs.getByte(columnName);

                    } else if (type == Double.class) {
                        row[i] = rs.getDouble(columnName);

                    } else if (type == Float.class) {
                        row[i] = rs.getFloat(columnName);

                    } else if (type == Date.class) {
                        row[i] = rs.getDate(columnName, CALENDAR);

                    } else if (type == Timestamp.class) {
                        row[i] = rs.getTimestamp(columnName, CALENDAR);

                    } else if (type == Time.class) {
                        row[i] = rs.getTime(columnName, CALENDAR);

                    } else {
                        row[i] = rs.getObject(columnName);
                    }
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

    private static List<String> getResultSetColumns(final ResultSet rs) throws SQLException {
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

    private static String findColumn(final List<String> dbColumns, final String column) {
        return dbColumns.stream().filter(dbColumn -> dbColumn.equalsIgnoreCase(column)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(column));
    }

    @Override
    public <R> R executeQuery(final String query, final ResultSetFunction<R> function) throws SQLException {
        Objects.requireNonNull(query, "query");
        LOGGER.info("Validation query: " + query);
        try (Statement statement = getConnection().createStatement(); ResultSet rs = statement.executeQuery(query)) {
            return function.apply(rs);
        }
    }

    @Override
    public Map<String, SQLType> getColumnTypeMappingFor(final String query) throws SQLException {
        Objects.requireNonNull(query, "query");

        return executeQuery(forMetadataOnly(query), rs -> {
            final DBColumn[] columns = DBMetaDataHelper.createDBTableSpec(rs.getMetaData());

            return Stream.of(columns)
                .collect(Collectors.toMap(column -> column.getName().toLowerCase(), DBColumn::getColumnType));
        });
    }

}
