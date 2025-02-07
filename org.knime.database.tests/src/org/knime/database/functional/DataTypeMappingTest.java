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

package org.knime.database.functional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.Assume.assumeFalse;
import static org.knime.database.TestResources.DATA_TYPE_MAPPING_CSV_PATH;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.FILE_STORE_FACTORY_CREATOR;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLType;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.function.Function;

import org.hamcrest.Matchers;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.BooleanValue;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataType;
import org.knime.core.data.DoubleValue;
import org.knime.core.data.IntValue;
import org.knime.core.data.LongValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterRegistry;
import org.knime.core.data.convert.java.DataCellToJavaConverterFactory;
import org.knime.core.data.convert.java.DataCellToJavaConverterRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.BooleanCell.BooleanCellFactory;
import org.knime.core.data.def.IntCell.IntCellFactory;
import org.knime.core.data.def.LongCell.LongCellFactory;
import org.knime.core.data.time.duration.DurationCellFactory;
import org.knime.core.data.time.duration.DurationValue;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdate.LocalDateValue;
import org.knime.core.data.time.localdatetime.LocalDateTimeValue;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeValue;
import org.knime.core.data.time.period.PeriodCellFactory;
import org.knime.core.data.time.period.PeriodValue;
import org.knime.core.data.time.zoneddatetime.ZonedDateTimeCellFactory;
import org.knime.core.data.time.zoneddatetime.ZonedDateTimeValue;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.TestResources;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DeleteParameters;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.MergeParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableBuilder;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 *
 * @author Mor Kalla, KNIME.com
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class DataTypeMappingTest extends AbstractParametrizedDBTest {

    private static final int BATCH_SIZE = 1;

    private static final boolean FAIL_ON_ERROR = true;

    private static final UIParameters UI_PARAMETERS = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

    private static final String COL_ID = "id";

    private static final String COL_STRING = "string";

    private static final String COL_INTEGER = "int";

    private static final String COL_LONG = "long";

    private static final String COL_DOUBLE = "double";

    private static final String COL_BOOLEAN = "boolean";

    private static final String COL_DATE = "date";

    private static final String COL_TIME = "time";

    private static final String COL_DATE_TIME = "datetime";

    private static final String COL_ZONED_DATE_TIME = "zoneddatetime";

    private static final String COL_DURATION = "duration";

    private static final String COL_PERIOD = "period";

    private static final String COL_BIT_VECTOR = "bitvector";

    private static final String COL_BYTE_VECTOR = "bytevector";

    private static final String COL_URI = "uri";

    private static final String COL_JSON = "json";

    private static final Map<String, DataTableFromCSV> CSV_DATA_TABLE_CACHE = new HashMap<>();

    private static DataTableFromCSV loadDataTableFromCSV(final String typeUnderTest) throws IOException {

        final String path = DATA_TYPE_MAPPING_CSV_PATH + typeUnderTest + ".csv";
        DataTableFromCSV dataTable = CSV_DATA_TABLE_CACHE.get(path);
        if (dataTable == null) {
            dataTable = createDataTableMockFromCSV(path);
            CSV_DATA_TABLE_CACHE.put(path, dataTable);
        }
        return dataTable;
    }

    public DataTypeMappingTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void stringTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_STRING;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, String> dataConverter = cell -> {
                return cell instanceof StringValue ? ((StringValue)cell).getStringValue() : null;
            };

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // then
            List<String> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder("aaa", "bbb"));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(2, "updated");
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder("aaa", "updated"));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(2, "bbb");
            mergeValueMap.put(20, "ccc");
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder("aaa", "bbb", "ccc"));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList("aaa"));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder("bbb", "ccc"));
        }
    }

    @Test
    public void intTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_INTEGER;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, Integer> dataConverter = cell -> {
                return cell instanceof IntValue ? ((IntValue)cell).getIntValue() : null;
            };

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // then
            List<Integer> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Integer.MIN_VALUE, Integer.MAX_VALUE));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, 100);
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(100, Integer.MAX_VALUE));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, Integer.MIN_VALUE);
            mergeValueMap.put(20, 200);
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Integer.MIN_VALUE, Integer.MAX_VALUE, 200));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(Integer.MIN_VALUE));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Integer.MAX_VALUE, 200));
        }
    }

    @Test
    public void longTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_LONG;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, Long> dataConverter = cell -> {
                return cell instanceof LongValue ? ((LongValue)cell).getLongValue() : null;
            };

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // then
            List<Long> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Long.MIN_VALUE, Long.MAX_VALUE));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, 100L);
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(100L, Long.MAX_VALUE));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, Long.MIN_VALUE);
            mergeValueMap.put(20, 200L);
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Long.MIN_VALUE, Long.MAX_VALUE, 200L));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(Long.MIN_VALUE));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Long.MAX_VALUE, 200L));
        }
    }

    @Test
    public void doubleTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_DOUBLE;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, Double> dataConverter = cell -> {
                return cell instanceof DoubleValue ? ((DoubleValue)cell).getDoubleValue() : null;
            };

            final boolean isH2 = H2.DB_TYPE.equals(getType());
            final boolean isMSAccess = MSAccess.DB_TYPE.equals(getType());
            final boolean isPostgreSQL = Postgres.DB_TYPE.equals(getType());
            final boolean isOracle = Oracle.DB_TYPE.equals(getType());
            final boolean isDb2 = Db2.DB_TYPE.equals(getType());

            // !!! IMPORTANT !!!
            // Oracle's double values are limited by the NUMBER type: [1E-130, 1E+125].
            // IBM DB2's lower bound of Double Precision values is 4.9E-308.
            final Double minDouble;
            final Double maxDouble;
            if (isOracle) {
                minDouble = 1E-130;
                maxDouble = 1E+125;
            } else if (isDb2) {
                minDouble = Double.MIN_VALUE * 1E+16; //4.9E-308
                maxDouble = Double.MAX_VALUE;
            } else {
                minDouble = Double.MIN_VALUE;
                maxDouble = Double.MAX_VALUE;
            }

            // when insert
            insertTestData(session, typeUnderTest, 2);

            // then
            List<Double> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(0.0));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, 100.5);
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(100.5));

            // when update to NaN

            // !!! IMPORTANT !!!
            // The NaN value is supported by the H2, MS Access and PostgreSQL databases only.
            if (isH2 || isMSAccess || isPostgreSQL) {

                final Map<Integer, Object> nanValueMap = new HashMap<>();
                nanValueMap.put(1, Double.NaN);
                updateTestData(session, typeUnderTest, nanValueMap);

                // then
                actualData = readTestData(session, typeUnderTest, dataConverter);
                assertThat(actualData, containsInAnyOrder(Double.NaN));
            }

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, minDouble);
            mergeValueMap.put(20, maxDouble);
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(minDouble, maxDouble));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(minDouble));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(maxDouble));
        }
    }

    @Test
    public void booleanTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_BOOLEAN;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, Boolean> dataConverter = cell -> {
                Boolean result = null;
                if (cell instanceof BooleanValue) {
                    result = ((BooleanValue)cell).getBooleanValue();
                }
                return result;
            };

            // !!! IMPORTANT !!!
            // The MSAccess(UCanAccess) database dosn't support NULL values for the Boolean data type;
            final boolean isMSAccess = MSAccess.DB_TYPE.equals(session.getDBType());

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // then
            List<Boolean> actualData = readTestData(session, typeUnderTest, dataConverter);
            if (isMSAccess) {
                assertThat(actualData.size(), Matchers.is(3));
                assertThat(actualData, containsInAnyOrder(false, false, true));
            } else {
                assertThat(actualData, containsInAnyOrder(false, true));
            }

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, true);
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            if (isMSAccess) {
                assertThat(actualData, containsInAnyOrder(false, true, true));
            } else {
                assertThat(actualData, containsInAnyOrder(true, true));
            }

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, false);
            mergeValueMap.put(20, false);
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            if (isMSAccess) {
                assertThat(actualData, containsInAnyOrder(false, false, true, false));
            } else {
                assertThat(actualData, containsInAnyOrder(false, true, false));
            }

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(false));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(true));
        }
    }

    @Test
    public void localDateTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_DATE;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, LocalDate> dataConverter = cell -> {
                return cell instanceof LocalDateValue ? ((LocalDateValue)cell).getLocalDate() : null;
            };

            final boolean isH2 = H2.DB_TYPE.equals(getType());

            // !!! IMPORTANT !!!
            // For most supported databases a valid DATE range is [0001-01-01 : 9999-12-31].
            // Driver for the H2 database supports a DATE range [1900-01-02 : 9999-12-31].
            // And the MS SQL Server's jTDS driver is limited be the next DATE range: [1753-01-01 : 9999-12-31].

            final LocalDate minDate = isJTDSDriver(session) ? LocalDate.of(1753, 1, 1)
                : isH2 ? LocalDate.of(1900, 1, 2) : LocalDate.of(1, 1, 1);

            final LocalDate maxDate = LocalDate.of(9999, 12, 31);

            // when insert
            insertTestData(session, typeUnderTest, 2);

            // then
            List<LocalDate> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(LocalDate.of(2018, 10, 11)));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, LocalDate.of(2010, 5, 25));
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(LocalDate.of(2010, 5, 25)));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, minDate);
            mergeValueMap.put(20, maxDate);
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(minDate, maxDate));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(minDate));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(maxDate));
        }
    }

    @Test
    public void localTimeTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_TIME;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, LocalTime> dataConverter = cell -> {
                return cell instanceof LocalTimeValue ? ((LocalTimeValue)cell).getLocalTime() : null;
            };

            // !!! IMPORTANT !!!
            // The java.sql.Time JDBC data type doesn't support milliseconds!
            final LocalTime minTime = LocalTime.MIN;
            final LocalTime maxTime = LocalTime.MAX;
            final LocalTime expectedMaxValue = LocalTime.of(23, 59, 59);

            // when insert
            insertTestData(session, typeUnderTest, 2);

            // then
            List<LocalTime> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(LocalTime.of(13, 15, 25)));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, LocalTime.of(05, 17, 35));
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(LocalTime.of(05, 17, 35)));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, minTime);
            mergeValueMap.put(20, maxTime);
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(minTime, expectedMaxValue));

            // when delete

            // !!! IMPORTANT !!!
            // The jTDS driver doesn't support the "sendTimeAsDateTime" connection parameter so we cannot prevent an appearance of the
            //      "The data types time and datetime are incompatible in the equal to operator" SQL error.
            // https://blogs.msdn.microsoft.com/jdbcteam/2010/04/08/using-time-and-date-data-types-part-1-its-about-time/
            if (!isJTDSDriver(session)) {
                deleteTestData(session, typeUnderTest, Arrays.asList(minTime));

                // then
                actualData = readTestData(session, typeUnderTest, dataConverter);
                assertThat(actualData, containsInAnyOrder(expectedMaxValue));
            }
        }
    }

    @Test
    public void localDateTimeTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_DATE_TIME;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, LocalDateTime> dataConverter = cell -> {
                return cell instanceof LocalDateTimeValue ? ((LocalDateTimeValue)cell).getLocalDateTime() : null;
            };

            final boolean isSQLite = SQLite.DB_TYPE.equals(getType());
            final boolean isMSSQLServer = MSSQLServer.DB_TYPE.equals(getType());
            final boolean isSnowflake = TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId());

            // !!! IMPORTANT !!!
            // Most of supported databases can use microseconds for the DATETIME type: [0001-01-01T00:00:00 : 9999-12-31T23:59:59.999999].
            // Driver for the SQLite database does not support microseconds and the DATEIME type range is [0001-01-01T00:00:00 : 9999-12-31T23:59:59.999].
            // Microsoft SQL Server does not support microseconds for the DATETIME type: [1753-01-01T00:00:00 : 9999-12-3T23:59:59.997].
            //      https://docs.microsoft.com/en-us/sql/t-sql/data-types/datetime-transact-sql?view=sql-server-2017
            //      Also, the "datetime2" type is not supported by the JDTS driver and that is why we cannot use the "datetime2"
            //      as a default datetime type for the MS SQL Server database.
            //      http://sourceforge.net/p/jtds/feature-requests/73/

            final LocalDate minDate = isMSSQLServer ? LocalDate.of(1753, 1, 1)
                //couldn't find any docu about the supported min date but smaller numbers resulted in a difference :-(
                : isSnowflake ? LocalDate.of(1900, 1, 1) : LocalDate.of(1, 1, 1);
            final LocalDateTime minDateTime = LocalDateTime.of(minDate, LocalTime.MIN);

            final int maxNanoSeconds = isSQLite ? 999_000_000
                : isMSSQLServer ? 997_000_000 : isSnowflake ? 999_000_000 : 999_999_000;
            //couldn't find any docu about the supported max date but bigger numbers resulted in a one hour offset :-(
            final LocalDate maxDate = isSnowflake ? LocalDate.of(2200, 12, 31) : LocalDate.of(9999, 12, 31);
            final LocalDateTime maxDateTime = LocalDateTime.of(maxDate, LocalTime.of(23, 59, 59, maxNanoSeconds));

            // when insert
            insertTestData(session, typeUnderTest, 2);

            // then
            List<LocalDateTime> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(LocalDateTime.of(2018, 10, 25, 13, 05, 45, 123_000_000)));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, LocalDateTime.of(2010, 5, 25, 07, 15, 30));
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(LocalDateTime.of(2010, 5, 25, 07, 15, 30)));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, minDateTime);
            mergeValueMap.put(20, maxDateTime);
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(minDateTime, maxDateTime));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(minDateTime));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(maxDateTime));
        }

    }

    @Test
    public void zonedDateTimeTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_ZONED_DATE_TIME;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, ZonedDateTime> dataConverter = cell -> {
                return cell instanceof ZonedDateTimeValue ? ((ZonedDateTimeValue)cell).getZonedDateTime() : null;
            };

            final boolean isH2 = H2.DB_TYPE.equals(getType());
            final boolean isSQLite = SQLite.DB_TYPE.equals(getType());
            final boolean isMSSQLServer = MSSQLServer.DB_TYPE.equals(getType());
            final boolean isSnowflake = TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId());

            // !!! IMPORTANT !!!
            final ZoneOffset minZoneOffset;
            if (isMSSQLServer) {
                //https://docs.microsoft.com/en-us/sql/t-sql/data-types/datetimeoffset-transact-sql?view=sql-server-2017
                minZoneOffset = ZoneOffset.ofHoursMinutes(-13, 00); //-14 hours is min
            } else {
                minZoneOffset = ZoneOffset.MIN; // -18 hours offset
            }
            final ZonedDateTime minZonedDateTime = ZonedDateTime.of(
                isMSSQLServer ? LocalDate.of(1753, 1, 1)
                    //Snowflake returns a timestamp for very old times and a strange offset for the SQL Server time
                    //so we test it with a more recent value no idea why it behaves so strange
                    : isSnowflake ? LocalDate.of(1900, 1, 1) : LocalDate.of(1, 1, 1),
                LocalTime.of(23, 59, 59), minZoneOffset);

            final int maxNanoSeconds =
                isSQLite ? 999_000_000 : isH2 ? 999_999_000 : isMSSQLServer ? 999_999_900 : 999_999_999;
            final ZoneOffset maxZoneOffset;
            if (isMSSQLServer) {
                //https://docs.microsoft.com/en-us/sql/t-sql/data-types/datetimeoffset-transact-sql?view=sql-server-2017
                maxZoneOffset = ZoneOffset.ofHoursMinutes(13, 00); //+14 hours is max
            } else {
                maxZoneOffset = ZoneOffset.MAX; // +18 hours offset
            }
            final ZonedDateTime maxZonedDateTime =
                ZonedDateTime.of(LocalDate.of(9999, 12, 31), LocalTime.of(23, 59, 59, maxNanoSeconds), maxZoneOffset);

            // when insert
            insertTestData(session, typeUnderTest, 2);

            // then
            List<ZonedDateTime> actualData = readTestData(session, typeUnderTest, dataConverter);
            final ZonedDateTime inputValue =
                ZonedDateTime.of(2018, 10, 20, 14, 35, 50, 0, ZoneId.ofOffset("", ZoneOffset.ofHours(5)));
            ZonedDateTime expectedValue;
            if (isSnowflake) {
                //Snowflake returns the value with the offset of the session timezone including DST for the actual value
                //We can use the default JVM timezone since we set it explicitly in the
                //org.knime.snowflake.tests.collector.SnowflakeDatabase class.
                final ZoneId snowZone = ZoneId.ofOffset("GMT", ZoneOffset
                    .ofTotalSeconds(TimeZone.getDefault().getOffset(inputValue.toInstant().toEpochMilli()) / 1000));
                expectedValue = inputValue.withZoneSameInstant(snowZone);
            } else {
                expectedValue = inputValue;
            }
            assertThat(actualData, Matchers.contains(expectedValue));

            // when update

            // !!! IMPORTANT !!!
            // The H2, SQLite, and SQL Server databases do not store time zone prefixes.
            // Other databases are using VARCHAR to store ZonedDateTime values instead of native one.
            final String timeZonePrefix = isH2 || isSQLite || isMSSQLServer ? "" : "GMT";
            final ZonedDateTime updatedZonedDateTime =
                ZonedDateTime.of(2015, 02, 15, 06, 35, 25, 0, ZoneId.ofOffset(timeZonePrefix, ZoneOffset.ofHours(1)));

            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, updatedZonedDateTime);
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            if (isSnowflake) {
                //See comment above
                final ZoneId snowZone = ZoneId.ofOffset("GMT", ZoneOffset.ofTotalSeconds(
                    TimeZone.getDefault().getOffset(updatedZonedDateTime.toInstant().toEpochMilli()) / 1000));
                expectedValue = updatedZonedDateTime.withZoneSameInstant(snowZone);
            } else {
                expectedValue = updatedZonedDateTime;
            }
            assertThat(actualData, containsInAnyOrder(expectedValue));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, minZonedDateTime);
            mergeValueMap.put(20, maxZonedDateTime);
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            final ZonedDateTime expectedMin;
            final ZonedDateTime expectedMax;
            if (isSnowflake) {
                //See comment above
                ZoneId snowZone = ZoneId.ofOffset("GMT", ZoneOffset.ofTotalSeconds(
                    TimeZone.getDefault().getOffset(minZonedDateTime.toInstant().toEpochMilli()) / 1000));
                expectedMin = minZonedDateTime.withZoneSameInstant(snowZone);
                snowZone = ZoneId.ofOffset("GMT", ZoneOffset.ofTotalSeconds(
                    TimeZone.getDefault().getOffset(maxZonedDateTime.toInstant().toEpochMilli()) / 1000));
                expectedMax = maxZonedDateTime.withZoneSameInstant(snowZone);
            } else {
                expectedMin = minZonedDateTime;
                expectedMax = maxZonedDateTime;
            }
            assertThat(actualData, containsInAnyOrder(expectedMin, expectedMax));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(minZonedDateTime));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(expectedMax));
        }
    }

    @Test
    public void durationTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_DURATION;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            final Function<DataCell, Duration> dataConverter = cell -> {
                return cell instanceof DurationValue ? ((DurationValue)cell).getDuration() : null;
            };

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // then
            List<Duration> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Duration.ofMinutes(3), Duration.ofSeconds(15)));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, "12h");
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Duration.ofHours(12), Duration.ofSeconds(15)));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, "3m");
            mergeValueMap.put(20, "0.800s");
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData,
                containsInAnyOrder(Duration.ofMinutes(3), Duration.ofSeconds(15), Duration.ofMillis(800)));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(Duration.ofMinutes(3)));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Duration.ofSeconds(15), Duration.ofMillis(800)));
        }
    }

    @Test
    public void periodTypeTest() throws Exception {

        //given
        final String typeUnderTest = COL_PERIOD;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            //period can not be tested with MSAccess due to bug in query parser that has problem with period name.
            //PERIOD was introduced into HSQLDB in version 2.3.4 http://hsqldb.org/doc/2.0/changelist_2_0.txt
            //UcanAccess driver version 5.x now uses 2.5 before it was 2.3.1
            assumeFalse(session.getDBType().equals(MSAccess.DB_TYPE));

            createTable(session, typeUnderTest);

            final Function<DataCell, Period> dataConverter = cell -> {
                return cell instanceof PeriodValue ? ((PeriodValue)cell).getPeriod() : null;
            };

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // then
            List<Period> actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Period.ofMonths(3), Period.of(3, 2, 10)));

            // when update
            final Map<Integer, Object> updateValueMap = new HashMap<>();
            updateValueMap.put(1, "7D");
            updateTestData(session, typeUnderTest, updateValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Period.ofDays(7), Period.of(3, 2, 10)));

            // when merge
            final Map<Integer, Object> mergeValueMap = new HashMap<>();
            mergeValueMap.put(1, "3M");
            mergeValueMap.put(20, "15Y");
            mergeTestData(session, typeUnderTest, mergeValueMap);

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData,
                containsInAnyOrder(Period.ofMonths(3), Period.of(3, 2, 10), Period.ofYears(15)));

            // when delete
            deleteTestData(session, typeUnderTest, Arrays.asList(Period.ofMonths(3)));

            // then
            actualData = readTestData(session, typeUnderTest, dataConverter);
            assertThat(actualData, containsInAnyOrder(Period.of(3, 2, 10), Period.ofYears(15)));
        }
    }

    @Test
    @Ignore("TBD")
    public void bitVectorTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_BIT_VECTOR;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            /*final Function<DataCell, DenseBitVector> dataConverter = cell -> {
                return cell instanceof DenseBitVectorValue ? ((DenseBitVectorValue)cell).getBitVectorCopy() : null;
            };*/

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // TBD
        }
    }

    @Test
    @Ignore("TBD")
    public void byteVectorTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_BYTE_VECTOR;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            /*final Function<DataCell, DenseByteVector> dataConverter = cell -> {
                return cell instanceof DenseByteVectorValue ? ((DenseByteVectorValue)cell).getByteVectorCopy() : null;
            };*/

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // TBD
        }
    }

    @Test
    @Ignore("TBD")
    public void uriTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_URI;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            /*final Function<DataCell, URIContent> dataConverter = cell -> {
                return cell instanceof URIDataValue ? ((URIDataValue)cell).getURIContent() : null;
            };*/

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // TBD
        }
    }

    @Test
    @Ignore("TBD")
    public void jsonTypeTest() throws Exception {
        //given
        final String typeUnderTest = COL_JSON;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            createTable(session, typeUnderTest);

            /*final Function<DataCell, JsonValue> dataConverter = cell -> {
                return cell instanceof JSONValue ? ((JSONValue)cell).getJsonValue() : null;
            };*/

            // when insert
            insertTestData(session, typeUnderTest, 3);

            // TBD
        }
    }

    //----------------------------- Test Data Manipulations -----------------------------//

    private static boolean isJTDSDriver(final DBSession session) {
        return session.getSessionInformation().getDriverDefinition().getDriverClass()
            .startsWith("net.sourceforge.jtds.jdbc.");
    }

    private static DefaultDBTable getDBTableFor(final String typeUnderTest) {
        return new DefaultDBTable(typeUnderTest + "_type_test", "");
    }

    private static void createTable(final DBSession session, final String typeUnderTest) throws Exception {

        final DataTableFromCSV origDataTable = loadDataTableFromCSV(typeUnderTest);

        final DBTypeMappingService<?, ?> mapping =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final String[] columnNames = origDataTable.getColumnNames();
        final DataType[] columnTypes = origDataTable.getColumnTypes();
        final int numColumns = origDataTable.getNumColumns();
        final DBColumn[] dbColumns = new DBColumn[numColumns];
        for (int i = 0; i < numColumns; i++) {
            final String type = mapping.getColumnType(mapping.getDefaultSQLTypeFor(columnTypes[i]));
            dbColumns[i] = new DBColumn(columnNames[i], type, false);
        }

        final CreateTableParameters parameters =
            CreateTableParameters.builder(getDBTableFor(typeUnderTest), dbColumns, new DBUniqueConstraint[0]).build();

        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

        structureManipulator.createTable(EXECUTION_MONITOR, parameters);
    }

    private <T> List<T> readTestData(final DBSession session, final String typeUnderTest,
        final Function<DataCell, T> dataConverter) throws Exception {

        final DefaultDBTable table = getDBTableFor(typeUnderTest);
        final DBSQLDialect dialect = session.getDialect();

        final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.createFullName(table) + " WHERE "
            + dialect.delimit(typeUnderTest) + " IS NOT NULL");

        final ReaderFunction<List<T>> readerFunction = rowOutput -> {
            final Map<Integer, T> values = new TreeMap<>();
            while (rowOutput.hasNext()) {
                final DataRow row = rowOutput.next();
                final Integer id;
                // Oracle database returns DoubleCell for the ID field by some unknown reason.
                final DataCell idCell = row.getCell(0);
                if (idCell instanceof IntValue) {
                    id = ((IntValue)idCell).getIntValue();
                } else if (idCell instanceof LongValue) {
                    id = (int)((LongValue)idCell).getLongValue();
                } else {
                    id = (int)((DoubleValue)idCell).getDoubleValue();
                }
                final T value = dataConverter.apply(row.getCell(1));
                // NULL values should be ignored to simplify unit tests.
                if (value != null) {
                    values.put(id, value);
                }
            }
            return new ArrayList<>(values.values());
        };

        final Map<String, SQLType> columnTypeMap = getValidator().getColumnTypeMappingFor(session, query.toString());

        final DBReader dbReader = session.getAgent(DBReader.class);

        return dbReader.read(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR, readerFunction, query,
            getExternalToKnimeMapping(session, columnTypeMap));
    }

    private void insertTestData(final DBSession session, final String typeUnderTest, final int expectedRowNumbers)
        throws Exception {
        // given
        final DataTableFromCSV origDataTable = loadDataTableFromCSV(typeUnderTest);

        final InputData inputData = origDataTable.getInputDataForWriter();
        final InsertParameters parameters = new InsertParameters(UI_PARAMETERS, inputData,
            origDataTable.getColumnNames(), getKnimeToExternalMapping(session));

        final DefaultDBTable table = getDBTableFor(typeUnderTest);

        final DBWriter dbWriter = session.getAgent(DBWriter.class);

        // when
        dbWriter.insert(EXECUTION_MONITOR, table, parameters);

        // then
        final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
        assertThat(actualRowNumbers, Matchers.is(expectedRowNumbers));
    }

    private void updateTestData(final DBSession session, final String typeUnderTest, final Map<Integer, Object> values)
        throws Exception {

        final DataTableFromCSV origDataTable = loadDataTableFromCSV(typeUnderTest);

        final DataTableBuilder updateBuilder = new DataTableBuilder();
        updateBuilder.withDataTableSpec(origDataTable.getDataTableSpec());
        values.entrySet().forEach(entry -> updateBuilder.addRow(entry.getKey(), entry.getValue()));

        final InputData inputData = new InputData(updateBuilder.getRowInput());

        final String[] columnNames = origDataTable.getColumnNames();

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = getKnimeToExternalMapping(session);

        final UpdateParameters parameters = new UpdateParameters(UI_PARAMETERS, inputData, new String[]{columnNames[1]},
            new String[]{columnNames[0]}, knimeToExternal);

        final DBWriter dbWriter = session.getAgent(DBWriter.class);

        dbWriter.update(EXECUTION_MONITOR, getDBTableFor(typeUnderTest), parameters);
    }

    private void mergeTestData(final DBSession session, final String typeUnderTest, final Map<Integer, Object> values)
        throws Exception {

        final DataTableFromCSV origDataTable = loadDataTableFromCSV(typeUnderTest);

        final DataTableBuilder mergeBuilder = new DataTableBuilder();
        mergeBuilder.withDataTableSpec(origDataTable.getDataTableSpec());
        values.entrySet().forEach(entry -> mergeBuilder.addRow(entry.getKey(), entry.getValue()));

        final InputData inputData = new InputData(mergeBuilder.getRowInput());

        final String[] columnNames = origDataTable.getColumnNames();

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = getKnimeToExternalMapping(session);

        final MergeParameters parameters = new MergeParameters(UI_PARAMETERS, inputData, new String[]{columnNames[1]},
            new String[]{columnNames[0]}, knimeToExternal);

        final DBWriter dbWriter = session.getAgent(DBWriter.class);

        dbWriter.merge(EXECUTION_MONITOR, getDBTableFor(typeUnderTest), parameters);
    }

    private void deleteTestData(final DBSession session, final String typeUnderTest, final List<Object> values)
        throws Exception {

        final DataTableFromCSV origDataTable = loadDataTableFromCSV(typeUnderTest);

        final DataTableBuilder deleteBuilder = new DataTableBuilder();
        deleteBuilder.withDataTableSpec(origDataTable.getDataTableSpec());
        values.forEach(value -> deleteBuilder.addRow(-1, value));

        final InputData inputData = new InputData(deleteBuilder.getRowInput());

        final DeleteParameters parameters = new DeleteParameters(UI_PARAMETERS, inputData,
            new String[]{origDataTable.getColumnNames()[1]}, getKnimeToExternalMapping(session));

        final DBWriter dbWriter = session.getAgent(DBWriter.class);

        dbWriter.delete(EXECUTION_MONITOR, getDBTableFor(typeUnderTest), parameters);
    }

    //----------------------------- Type Mapping -----------------------------//

    private static final JavaToDataCellConverterFactory<Boolean> BOOLEAN_TO_BOOLEAN_CELL =
        findConverter(Boolean.class, BooleanCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<Integer> INTEGER_TO_INT_CELL =
        findConverter(Integer.class, IntCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<Long> LONG_TO_LONG_CELL =
        findConverter(Long.class, LongCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<LocalDate> LOCAL_DATE_TO_DATE_CELL =
        findConverter(LocalDate.class, LocalDateCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<LocalTime> LOCAL_TIME_TO_TIME_CELL =
        findConverter(LocalTime.class, LocalTimeCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<String> STRING_TO_DATE_CELL =
        findConverter(String.class, LocalDateCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<String> STRING_TO_TIME_CELL =
        findConverter(String.class, LocalTimeCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<String> STRING_TO_ZONED_DATE_TIME_CELL =
        findConverter(String.class, ZonedDateTimeCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<String> STRING_TO_DURATION_CELL =
        findConverter(String.class, DurationCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<String> STRING_TO_PERIOD_CELL =
        findConverter(String.class, PeriodCellFactory.TYPE);

    private static final JavaToDataCellConverterFactory<ZonedDateTime> ZONED_DATE_TIME_TO_ZONED_DATE_TIME_CELL =
        findConverter(ZonedDateTime.class, ZonedDateTimeCellFactory.TYPE);

    private static <T> JavaToDataCellConverterFactory<T> findConverter(final Class<T> sourceType,
        final DataType destType) {

        return JavaToDataCellConverterRegistry.getInstance().getConverterFactories(sourceType, destType).iterator()
            .next();
    }

    private DataTypeMappingConfiguration<SQLType> getExternalToKnimeMapping(final DBSession session,
        final Map<String, SQLType> columnTypeMap) {

        final DBType type = session.getDBType();

        final DataTypeMappingConfiguration<SQLType> typeMapping = createExternalToKnimeMapping();

        // Common "Mapping by Name"
        addRule(typeMapping, COL_DURATION, columnTypeMap.get(COL_DURATION), STRING_TO_DURATION_CELL);
        addRule(typeMapping, COL_PERIOD, columnTypeMap.get(COL_PERIOD), STRING_TO_PERIOD_CELL);

        // Database specific "Mapping by Name"
        if (MSAccess.DB_TYPE.equals(type)) {
            addRule(typeMapping, COL_DATE, columnTypeMap.get(COL_DATE), LOCAL_DATE_TO_DATE_CELL);
            addRule(typeMapping, COL_TIME, columnTypeMap.get(COL_TIME), LOCAL_TIME_TO_TIME_CELL);
            addRule(typeMapping, COL_ZONED_DATE_TIME, columnTypeMap.get(COL_ZONED_DATE_TIME),
                STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (MySQL.DB_TYPE.equals(type)) {
            addRule(typeMapping, COL_ZONED_DATE_TIME, columnTypeMap.get(COL_ZONED_DATE_TIME),
                STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (Postgres.DB_TYPE.equals(type)) {
            addRule(typeMapping, COL_ZONED_DATE_TIME, columnTypeMap.get(COL_ZONED_DATE_TIME),
                STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (MSSQLServer.DB_TYPE.equals(type)) {

            if (isJTDSDriver(session)) {
                addRule(typeMapping, COL_DATE, columnTypeMap.get(COL_DATE), STRING_TO_DATE_CELL);
                addRule(typeMapping, COL_TIME, columnTypeMap.get(COL_TIME), STRING_TO_TIME_CELL);
            }
            addRule(typeMapping, COL_ZONED_DATE_TIME, columnTypeMap.get(COL_ZONED_DATE_TIME),
                ZONED_DATE_TIME_TO_ZONED_DATE_TIME_CELL);

        } else if (Oracle.DB_TYPE.equals(type)) {
            addRule(typeMapping, COL_ID, columnTypeMap.get(COL_ID), INTEGER_TO_INT_CELL);
            addRule(typeMapping, COL_BOOLEAN, columnTypeMap.get(COL_BOOLEAN), BOOLEAN_TO_BOOLEAN_CELL);
            addRule(typeMapping, COL_INTEGER, columnTypeMap.get(COL_INTEGER), INTEGER_TO_INT_CELL);
            addRule(typeMapping, COL_LONG, columnTypeMap.get(COL_LONG), LONG_TO_LONG_CELL);
            addRule(typeMapping, COL_DATE, columnTypeMap.get(COL_DATE), LOCAL_DATE_TO_DATE_CELL);
            addRule(typeMapping, COL_TIME, columnTypeMap.get(COL_TIME), LOCAL_TIME_TO_TIME_CELL);
            addRule(typeMapping, COL_ZONED_DATE_TIME, columnTypeMap.get(COL_ZONED_DATE_TIME),
                STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (Db2.DB_TYPE.equals(type)) {
            addRule(typeMapping, COL_ZONED_DATE_TIME, columnTypeMap.get(COL_ZONED_DATE_TIME),
                STRING_TO_ZONED_DATE_TIME_CELL);
        } else if (TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId())) {
            addRule(typeMapping, COL_ID, columnTypeMap.get(COL_ID), INTEGER_TO_INT_CELL);
            addRule(typeMapping, COL_INTEGER, columnTypeMap.get(COL_INTEGER), INTEGER_TO_INT_CELL);
            addRule(typeMapping, COL_ZONED_DATE_TIME, columnTypeMap.get(COL_ZONED_DATE_TIME),
                ZONED_DATE_TIME_TO_ZONED_DATE_TIME_CELL);
        }
        return typeMapping;
    }

    private void addRule(final DataTypeMappingConfiguration<SQLType> typeMapping, final String column,
        final SQLType sqlType, final JavaToDataCellConverterFactory<?> converterFactory) {

        if (sqlType != null) {
            typeMapping.addRule(column, false, findProductionPath(sqlType, converterFactory));
        }
    }

    private ProductionPath findProductionPath(final SQLType sqlType,
        final JavaToDataCellConverterFactory<?> converterFactory) throws IllegalArgumentException {

        final DBTypeMappingService<?, ?> typeMappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(getType());

        final List<ProductionPath> productionPaths =
            typeMappingService.getProducerRegistry().getAvailableProductionPaths(sqlType);

        return productionPaths.stream().filter(path -> path.getConverterFactory().equals(converterFactory)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                "Can't find production path for the " + converterFactory + " converter factory."));
    }

    private static final DataCellToJavaConverterFactory<?, ?> DATE_CELL_TO_VARCHAR =
        findConverter(LocalDateCellFactory.TYPE, String.class);

    private static final DataCellToJavaConverterFactory<?, ?> TIME_CELL_TO_VARCHAR =
        findConverter(LocalTimeCellFactory.TYPE, String.class);

    private static final DataCellToJavaConverterFactory<?, ?> ZONED_DATE_TIME_CELL_TO_VARCHAR =
        findConverter(ZonedDateTimeCellFactory.TYPE, String.class);

    private static <T> DataCellToJavaConverterFactory<?, ?> findConverter(final DataType sourceType,
        final Class<T> destType) {
        return DataCellToJavaConverterRegistry.getInstance().getConverterFactories(sourceType, destType).iterator()
            .next();
    }

    private DataTypeMappingConfiguration<SQLType> getKnimeToExternalMapping(final DBSession session) {

        final DBType type = session.getDBType();

        final DataTypeMappingConfiguration<SQLType> typeMapping = createKnimeToExternalMapping();

        // Database specific "Mapping by Name"
        if (MSSQLServer.DB_TYPE.equals(type)) {
            if (isJTDSDriver(session)) {
                addRule(typeMapping, COL_TIME, LocalDateCellFactory.TYPE, TIME_CELL_TO_VARCHAR);
                addRule(typeMapping, COL_DATE, LocalTimeCellFactory.TYPE, DATE_CELL_TO_VARCHAR);
                addRule(typeMapping, COL_ZONED_DATE_TIME, ZonedDateTimeCellFactory.TYPE, ZONED_DATE_TIME_CELL_TO_VARCHAR);
            }
        }
        return typeMapping;
    }

    private void addRule(final DataTypeMappingConfiguration<SQLType> typeMapping, final String column,
        final DataType dataType, final DataCellToJavaConverterFactory<?, ?> converterFactory) {

        if (dataType != null) {
            typeMapping.addRule(column, false, dataType, findConsumptionPath(dataType, converterFactory));
        }
    }

    private ConsumptionPath findConsumptionPath(final DataType dataType,
        final DataCellToJavaConverterFactory<?, ?> converterFactory) throws IllegalArgumentException {

        final DBTypeMappingService<?, ?> typeMappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(getType());

        final List<ConsumptionPath> consumptionPaths =
            typeMappingService.getConsumerRegistry().getAvailableConsumptionPaths(dataType);

        return consumptionPaths.stream().filter(path -> path.getConverterFactory().equals(converterFactory)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                "Can't find production path for the " + converterFactory + " converter factory."));
    }
}
