/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.functional;

import static org.knime.database.TestResources.DATA_TYPE_MAPPING_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.net.URI;
import java.sql.SQLException;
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
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import javax.json.JsonValue;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.BooleanCell.BooleanCellFactory;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.IntCell.IntCellFactory;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.LongCell.LongCellFactory;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.json.JSONCell;
import org.knime.core.data.json.JSONCellFactory;
import org.knime.core.data.time.duration.DurationCell;
import org.knime.core.data.time.duration.DurationCellFactory;
import org.knime.core.data.time.localdate.LocalDateCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCell;
import org.knime.core.data.time.localtime.LocalTimeCell;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.data.time.period.PeriodCell;
import org.knime.core.data.time.period.PeriodCellFactory;
import org.knime.core.data.time.zoneddatetime.ZonedDateTimeCell;
import org.knime.core.data.time.zoneddatetime.ZonedDateTimeCellFactory;
import org.knime.core.data.uri.URIContent;
import org.knime.core.data.uri.URIDataCell;
import org.knime.core.data.vector.bitvector.DenseBitVector;
import org.knime.core.data.vector.bitvector.DenseBitVectorCell;
import org.knime.core.data.vector.bytevector.DenseByteVector;
import org.knime.core.data.vector.bytevector.DenseByteVectorCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DataTypeMappingTest extends AbstractParametrizedDBTest {

    private static final int BATCH_SIZE = 1;

    private static final boolean FAIL_ON_ERROR = true;

    private static final ExecutionMonitor EXECUTION_MONITOR = new ExecutionMonitor();

    private static final String STRING = "string";

    private static final String INTEGER = "int";

    private static final String LONG = "long";

    private static final String DOUBLE = "double";

    private static final String BOOLEAN = "boolean";

    private static final String DATE = "date";

    private static final String TIME = "time";

    private static final String DATE_TIME = "datetime";

    private static final String ZONED_DATE_TIME = "zoneddatetime";

    private static final String DURATION = "duration";

    private static final String PERIOD = "period";

    private static final String BIT_VECTOR = "bitvector";

    private static final String BYTE_VECTOR = "bytevector";

    private static final String URI = "uri";

    private static final String JSON = "json";

    public DataTypeMappingTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void stringTypeTest() throws Exception {
        //given
        final String typeUnderTest = STRING;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<String> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof StringCell) {
                    list.add(((StringCell)cell).getStringValue());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems("aaa", "bbb"));
        }
    }

    @Test
    public void intTypeTest() throws Exception {
        //given
        final String typeUnderTest = INTEGER;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<Integer> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof IntCell) {
                    list.add(((IntCell)cell).getIntValue());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(-1, 33_000));
        }
    }

    @Test
    public void longTypeTest() throws Exception {
        //given
        final String typeUnderTest = LONG;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<Long> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof LongCell) {
                    list.add(((LongCell)cell).getLongValue());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(-5987L, 2_200_000_000L));
        }
    }

    @Test
    public void doubleTypeTest() throws Exception {
        //given
        final String typeUnderTest = DOUBLE;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<Double> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof DoubleCell) {
                    list.add(((DoubleCell)cell).getDoubleValue());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(-1.0, 2.123E+40));
        }
    }

    @Test
    public void booleanTypeTest() throws Exception {
        //given
        final String typeUnderTest = BOOLEAN;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 4);

            // when
            final List<Boolean> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof BooleanCell) {
                    list.add(((BooleanCell)cell).getBooleanValue());
                }
            });

            // then
            if (MSAccess.DB_TYPE.equals(session.getDBType())) {
                // UCanAccess driver replaces NULL values to the "false" on for the BOOLEAN/YESNO data type.
                Assert.assertThat(values.size(), CoreMatchers.is(4));
                Assert.assertThat(values, CoreMatchers.hasItems(false, true, false, true));
            } else {
                Assert.assertThat(values.size(), CoreMatchers.is(3));
                Assert.assertThat(values, CoreMatchers.hasItems(true, false, true));
            }
        }
    }

    @Test
    public void localDateTypeTest() throws Exception {
        //given
        final String typeUnderTest = DATE;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<LocalDate> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof LocalDateCell) {
                    list.add(((LocalDateCell)cell).getLocalDate());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(LocalDate.of(2018, 10, 10), LocalDate.of(2018, 10, 11)));
        }
    }

    @Test
    public void localTimeTypeTest() throws Exception {
        //given
        final String typeUnderTest = TIME;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<LocalTime> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof LocalTimeCell) {
                    list.add(((LocalTimeCell)cell).getLocalTime());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));

            // The java.sql.Time JDBC type doesn't support milliseconds!
            Assert.assertThat(values, CoreMatchers.hasItems(LocalTime.of(5, 10), LocalTime.of(23, 59, 35)));
        }
    }

    @Test
    public void localDateTimeTypeTest() throws Exception {
        //given
        final String typeUnderTest = DATE_TIME;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<LocalDateTime> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof LocalDateTimeCell) {
                    list.add(((LocalDateTimeCell)cell).getLocalDateTime());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));

            // Microseconds are not supported by the SQLite JDBC driver.
            // Also the "datetime2" datatype is not supported by the JDTS driver.
            // So we can use the "datetime2" as a default datetime type for the MS SQL Server database.   
            // https://sourceforge.net/p/jtds/feature-requests/73/
            if (SQLite.DB_TYPE.equals(getType()) || MSSQLServer.DB_TYPE.equals(getType())) {
                Assert.assertThat(values, CoreMatchers.hasItems(LocalDateTime.of(2018, 10, 10, 5, 10),
                    LocalDateTime.of(2018, 10, 11, 23, 59, 35, 123_000_000)));
            } else {
                Assert.assertThat(values, CoreMatchers.hasItems(LocalDateTime.of(2018, 10, 10, 5, 10),
                    LocalDateTime.of(2018, 10, 11, 23, 59, 35, 123_456_000)));
            }
        }

    }

    @Test
    public void zonedDateTimeTypeTest() throws Exception {
        //given
        final String typeUnderTest = ZONED_DATE_TIME;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<ZonedDateTime> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof ZonedDateTimeCell) {
                    list.add(((ZonedDateTimeCell)cell).getZonedDateTime());
                }
            });

            // then
            final ZonedDateTime firstValue =
                ZonedDateTime.of(2018, 10, 10, 05, 05, 0, 0, ZoneId.ofOffset("", ZoneOffset.ofHours(0)));
            final ZonedDateTime secondValue =
                ZonedDateTime.of(2018, 10, 11, 23, 59, 0, 0, ZoneId.ofOffset("", ZoneOffset.ofHours(1)));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(firstValue, secondValue));
        }
    }

    @Test
    public void durationTypeTest() throws Exception {
        //given
        final String typeUnderTest = DURATION;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<Duration> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof DurationCell) {
                    list.add(((DurationCell)cell).getDuration());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(Duration.ofMinutes(3), Duration.ofSeconds(15)));
        }
    }

    @Test
    public void periodTypeTest() throws Exception {
        //given
        final String typeUnderTest = PERIOD;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 4);

            // when
            final List<Period> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof PeriodCell) {
                    list.add(((PeriodCell)cell).getPeriod());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(3));
            Assert.assertThat(values,
                CoreMatchers.hasItems(Period.ofMonths(3), Period.ofYears(15), Period.of(3, 2, 10)));
        }
    }

    @Test
    @Ignore
    public void bitVectorTypeTest() throws Exception {
        //given
        final String typeUnderTest = BIT_VECTOR;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<DenseBitVector> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof DenseBitVectorCell) {
                    list.add(((DenseBitVectorCell)cell).getBitVectorCopy());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(new DenseBitVector(new long[]{0b010101}, 6),
                new DenseBitVector(new long[]{0b11101010}, 8)));
        }
    }

    @Test
    @Ignore
    public void byteVectorTypeTest() throws Exception {
        //given
        final String typeUnderTest = BYTE_VECTOR;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<DenseByteVector> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof DenseByteVectorCell) {
                    list.add(((DenseByteVectorCell)cell).getByteVectorCopy());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(
                new DenseByteVector(new byte[]{Byte.valueOf("0000"), Byte.valueOf("1234")}),
                new DenseByteVector(new byte[]{Byte.valueOf("0123"), Byte.valueOf("4567"), Byte.valueOf("78910")})));
        }
    }

    @Test
    @Ignore
    public void uriTypeTest() throws Exception {
        //given
        final String typeUnderTest = URI;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<URIContent> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof URIDataCell) {
                    list.add(((URIDataCell)cell).getURIContent());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values,
                CoreMatchers.hasItems(new URIContent(new URI("knime:////a"), ""), new URIContent(new URI("asd"), "")));
        }
    }

    @Test
    @Ignore
    public void jsonTypeTest() throws Exception {
        //given
        final String typeUnderTest = JSON;
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            writeTestData(session, typeUnderTest, 3);

            // when
            final List<JsonValue> values = readTestData(session, typeUnderTest, (list, cell) -> {
                if (cell instanceof JSONCell) {
                    list.add(((JSONCell)cell).getJsonValue());
                }
            });

            // then
            Assert.assertThat(values.size(), CoreMatchers.is(2));

            final JsonValue firstJson =
                ((JSONCell)JSONCellFactory.create("[{ \"data\": \"data\" }]", false)).getJsonValue();
            final JsonValue secondJson = ((JSONCell)JSONCellFactory
                .create("[{ \"data\": \"data\" }, {\"data1\":\"data1\", \"data2\": \"data2\"}]", false)).getJsonValue();

            Assert.assertThat(values, CoreMatchers.hasItems(firstJson, secondJson));
        }
    }

    //----------------------------- Private methods -----------------------------//

    private void writeTestData(final DBSession session, final String typeUnderTest, final int expectedRowNumbers)
        throws Exception {
        //given
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DATA_TYPE_MAPPING_CSV_PATH + typeUnderTest + ".csv");

        final DefaultDBTable table = new DefaultDBTable(getTableNameFor(typeUnderTest), "");

        createTable(session, dataTableFromCSV, table, session.getDBType());
        final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV);
        final DBWriter dbWriter = session.getAgent(DBWriter.class);

        // when
        dbWriter.insert(EXECUTION_MONITOR, table, insertParameters);

        // then
        final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
        Assert.assertThat(actualRowNumbers, Matchers.is(expectedRowNumbers));
    }

    private static String getTableNameFor(final String typeUnderTest) {
        return typeUnderTest + "_type_test";
    }

    private static void createTable(final DBSession session, final DataTableFromCSV dataTableFromCSV,
        final DefaultDBTable table, final DBType dbType) throws CanceledExecutionException, SQLException {
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

        final DBTypeMappingService<?, ?> mapping = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
        final SQLType sqlType = mapping.getDefaultSQLTypeFor(dataTableFromCSV.getColumnTypes()[0]);
        final String type = mapping.getColumnType(sqlType);
        final String columnName = dataTableFromCSV.getColumnNames()[0];
        final CreateTableParameters parameters = CreateTableParameters
            .builder(table, new DBColumn[]{new DBColumn(columnName, type, false)}, new DBUniqueConstraint[0]).build();

        structureManipulator.createTable(EXECUTION_MONITOR, parameters);
    }

    private InsertParameters getWriterParameters(final DataTableFromCSV dataTableFromCSV) {
        final InputData inputData = dataTableFromCSV.getInputDataForWriter();
        final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
        return new InsertParameters(uiParameters, inputData, dataTableFromCSV.getColumnNames(),
            createKnimeToExternalMapping());
    }

    private <T> List<T> readTestData(final DBSession session, final String typeUnderTest,
        final BiConsumer<List<T>, DataCell> readerBiConsumer) throws Exception {
        //given
        final DefaultDBTable table = new DefaultDBTable(getTableNameFor(typeUnderTest), "");

        final SQLQuery query = crerateSelectQuery(session.getDialect(), table, typeUnderTest);

        final ReaderFunction<List<T>> readerFunction = rowOutput -> {
            final List<T> list = new ArrayList<>();
            while (rowOutput.hasNext()) {
                final DataRow row = rowOutput.next();
                final DataCell cell = row.getCell(0);
                readerBiConsumer.accept(list, cell);
            }
            return list;
        };

        final Map<String, SQLType> columnTypeMap = getValidator().getColumnTypeMappingFor(query.toString());

        final DBReader dbReader = session.getAgent(DBReader.class);

        // when
        return dbReader.read(readerFunction, EXECUTION_MONITOR, query,
            getExternalToKnimeMapping(session, columnTypeMap));
    }

    private static SQLQuery crerateSelectQuery(final DBSQLDialect dialect, final DBSchemaObject schemaObject,
        final String column) {
        return new SQLQuery("SELECT * FROM " + dialect.createFullName(schemaObject) + " WHERE "
            + dialect.delimit(column) + " IS NOT NULL");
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
        addRule(typeMapping, DURATION, columnTypeMap.get(DURATION), STRING_TO_DURATION_CELL);
        addRule(typeMapping, PERIOD, columnTypeMap.get(PERIOD), STRING_TO_PERIOD_CELL);

        // Database specific "Mapping by Name"
        if (MSAccess.DB_TYPE.equals(type)) {
            addRule(typeMapping, DATE, columnTypeMap.get(DATE), LOCAL_DATE_TO_DATE_CELL);
            addRule(typeMapping, TIME, columnTypeMap.get(TIME), LOCAL_TIME_TO_TIME_CELL);
            addRule(typeMapping, ZONED_DATE_TIME, columnTypeMap.get(ZONED_DATE_TIME), STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (MySQL.DB_TYPE.equals(type)) {
            addRule(typeMapping, ZONED_DATE_TIME, columnTypeMap.get(ZONED_DATE_TIME), STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (Postgres.DB_TYPE.equals(type)) {
            addRule(typeMapping, ZONED_DATE_TIME, columnTypeMap.get(ZONED_DATE_TIME), STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (MSSQLServer.DB_TYPE.equals(type)) {

            if (isJTDSDriver(session)) {
                addRule(typeMapping, DATE, columnTypeMap.get(DATE), STRING_TO_DATE_CELL);
                addRule(typeMapping, TIME, columnTypeMap.get(TIME), STRING_TO_TIME_CELL);
            }
            addRule(typeMapping, ZONED_DATE_TIME, columnTypeMap.get(ZONED_DATE_TIME), STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (Oracle.DB_TYPE.equals(type)) {
            addRule(typeMapping, BOOLEAN, columnTypeMap.get(BOOLEAN), BOOLEAN_TO_BOOLEAN_CELL);
            addRule(typeMapping, INTEGER, columnTypeMap.get(INTEGER), INTEGER_TO_INT_CELL);
            addRule(typeMapping, LONG, columnTypeMap.get(LONG), LONG_TO_LONG_CELL);
            addRule(typeMapping, TIME, columnTypeMap.get(TIME), LOCAL_TIME_TO_TIME_CELL);
            addRule(typeMapping, ZONED_DATE_TIME, columnTypeMap.get(ZONED_DATE_TIME), STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (Db2.DB_TYPE.equals(type)) {
            addRule(typeMapping, ZONED_DATE_TIME, columnTypeMap.get(ZONED_DATE_TIME), STRING_TO_ZONED_DATE_TIME_CELL);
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

    private static boolean isJTDSDriver(final DBSession session) {

        return session.getSessionInformation().getDriverDefinition().getDriverClass()
            .startsWith("net.sourceforge.jtds.jdbc.");
    }

}
