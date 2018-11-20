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

import static org.knime.database.TestResources.TYPE_MAPPING_CSV_PATH;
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

import javax.json.JsonValue;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterRegistry;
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
public class TypeMappingTest extends AbstractParametrizedDBTest {

    private static final int BATCH_SIZE = 1;

    private static final boolean FAIL_ON_ERROR = true;

    public TypeMappingTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    private static InsertParameters getWriterParameters(final DataTableFromCSV dataTableFromCSV, final DBType dbType) {
        final InputData inputData = dataTableFromCSV.getInputDataForWriter();
        final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
        return new InsertParameters(uiParameters, inputData, dataTableFromCSV.getColumnNames(),
            getKnimeToExternalTypeMapping(dbType));
    }

    private static void createTable(final CloseableDBSession session, final DataTableFromCSV dataTableFromCSV,
        final DefaultDBTable table, final ExecutionMonitor executionMonitor, final DBType dbType)
        throws CanceledExecutionException, SQLException {
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

        final DBTypeMappingService<?, ?> mapping = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
        final SQLType sqlType = mapping.getDefaultSQLTypeFor(dataTableFromCSV.getColumnTypes()[0]);
        final String type = mapping.getColumnType(sqlType);
        final String columnName = dataTableFromCSV.getColumnNames()[0];
        final CreateTableParameters parameters = CreateTableParameters
            .builder(table, new DBColumn[]{new DBColumn(columnName, type, false)}, new DBUniqueConstraint[0]).build();

        structureManipulator.createTable(executionMonitor, parameters);
    }

    private static SQLQuery crerateSelectQuery(final DBSQLDialect dialect, final DBSchemaObject schemaObject,
        final String column) {
        return new SQLQuery("SELECT * FROM " + dialect.createFullName(schemaObject) + " WHERE "
            + dialect.delimit(column) + " IS NOT NULL");
    }

    @Test
    public void stringTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "string.csv");
            final DefaultDBTable table = new DefaultDBTable("stringtypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "string");

            final ReaderFunction<List<String>> readerFunction = rowOutput -> {
                final List<String> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof StringCell) {
                        list.add(((StringCell)cell).getStringValue());
                    }
                }
                return list;
            };

            final List<String> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems("aaa", "bbb"));
        }
    }

    @Test
    public void intTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "int.csv");
            final DefaultDBTable table = new DefaultDBTable("inttypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "int");

            final ReaderFunction<List<Integer>> readerFunction = rowOutput -> {
                final List<Integer> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof IntCell) {
                        list.add(((IntCell)cell).getIntValue());
                    }
                }
                return list;
            };

            final List<Integer> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(1, 2));
        }
    }

    @Test
    public void longTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "long.csv");
            final DefaultDBTable table = new DefaultDBTable("longtypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "long");

            final ReaderFunction<List<Long>> readerFunction = rowOutput -> {
                final List<Long> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof LongCell) {
                        list.add(((LongCell)cell).getLongValue());
                    }
                }
                return list;
            };

            final List<Long> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(5987L, 147811L));
        }
    }

    @Test
    public void doubleTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "double.csv");
            final DefaultDBTable table = new DefaultDBTable("doubletypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "double");

            final ReaderFunction<List<Double>> readerFunction = rowOutput -> {
                final List<Double> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof DoubleCell) {
                        list.add(((DoubleCell)cell).getDoubleValue());
                    }
                }
                return list;
            };

            final List<Double> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(1.0, 2.5));
        }
    }

    @Test
    public void booleanTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "boolean.csv");
            final DefaultDBTable table = new DefaultDBTable("booleantypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(4));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "boolean");

            final ReaderFunction<List<Boolean>> readerFunction = rowOutput -> {
                final List<Boolean> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof BooleanCell) {
                        list.add(((BooleanCell)cell).getBooleanValue());
                    }
                }
                return list;
            };

            final List<Boolean> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            if (MSAccess.DB_TYPE.equals(dbType)) {
                // It seams that the UCanAccess driver doesn't support the nullable boolean type.
                // FIXME: Optional: investigate that issue and try to find proper boolean type if any.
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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "date.csv");
            final DefaultDBTable table = new DefaultDBTable("datetypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "date");

            final ReaderFunction<List<LocalDate>> readerFunction = rowOutput -> {
                final List<LocalDate> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof LocalDateCell) {
                        list.add(((LocalDateCell)cell).getLocalDate());
                    }
                }
                return list;
            };

            final List<LocalDate> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(LocalDate.of(2018, 10, 10), LocalDate.of(2018, 10, 11)));
        }
    }

    @Test
    public void localTimeTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "time.csv");
            final DefaultDBTable table = new DefaultDBTable("timetypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "time");

            final ReaderFunction<List<LocalTime>> readerFunction = rowOutput -> {
                final List<LocalTime> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof LocalTimeCell) {
                        list.add(((LocalTimeCell)cell).getLocalTime());
                    }
                }
                return list;
            };

            final List<LocalTime> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(LocalTime.of(5, 5), LocalTime.of(23, 59)));
        }
    }

    @Test
    public void localDateTimeTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "datetime.csv");
            final DefaultDBTable table = new DefaultDBTable("datetimetypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "datetime");

            final ReaderFunction<List<LocalDateTime>> readerFunction = rowOutput -> {
                final List<LocalDateTime> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof LocalDateTimeCell) {
                        list.add(((LocalDateTimeCell)cell).getLocalDateTime());
                    }
                }
                return list;
            };

            final List<LocalDateTime> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values,
                CoreMatchers.hasItems(LocalDateTime.of(2018, 10, 10, 5, 5), LocalDateTime.of(2018, 10, 11, 23, 59)));
        }
    }

    @Test
    public void zonedDateTimeTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "zoneddatetime.csv");
            final DefaultDBTable table = new DefaultDBTable("zoneddatetimetypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "zoneddatetime");

            final ReaderFunction<List<ZonedDateTime>> readerFunction = rowOutput -> {
                final List<ZonedDateTime> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof ZonedDateTimeCell) {
                        list.add(((ZonedDateTimeCell)cell).getZonedDateTime());
                    }
                }
                return list;
            };

            final List<ZonedDateTime> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "duration.csv");
            final DefaultDBTable table = new DefaultDBTable("durationtypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "duration");

            final ReaderFunction<List<Duration>> readerFunction = rowOutput -> {
                final List<Duration> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof DurationCell) {
                        list.add(((DurationCell)cell).getDuration());
                    }
                }
                return list;
            };

            final List<Duration> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(Duration.ofMinutes(3), Duration.ofSeconds(15)));
        }
    }

    @Test
    public void periodTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "period.csv");
            final DefaultDBTable table = new DefaultDBTable("periodtypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(4));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "period");

            final ReaderFunction<List<Period>> readerFunction = rowOutput -> {
                final List<Period> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof PeriodCell) {
                        list.add(((PeriodCell)cell).getPeriod());
                    }
                }
                return list;
            };

            final List<Period> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(3));
            Assert.assertThat(values,
                CoreMatchers.hasItems(Period.ofMonths(3), Period.ofYears(15), Period.of(3, 2, 10)));
        }
    }

    @Test
    @Ignore
    public void bitVectorTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "bitvector.csv");
            final DefaultDBTable table = new DefaultDBTable("bitvectortypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "bitvector");

            final ReaderFunction<List<DenseBitVector>> readerFunction = rowOutput -> {
                final List<DenseBitVector> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof DenseBitVectorCell) {
                        list.add(((DenseBitVectorCell)cell).getBitVectorCopy());
                    }
                }
                return list;
            };

            final List<DenseBitVector> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values, CoreMatchers.hasItems(new DenseBitVector(new long[]{0b010101}, 6),
                new DenseBitVector(new long[]{0b11101010}, 8)));
        }
    }

    @Test
    @Ignore
    public void byteVectorTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "bytevector.csv");
            final DefaultDBTable table = new DefaultDBTable("bytevectortypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "bytevector");

            final ReaderFunction<List<DenseByteVector>> readerFunction = rowOutput -> {
                final List<DenseByteVector> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof DenseByteVectorCell) {
                        list.add(((DenseByteVectorCell)cell).getByteVectorCopy());
                    }
                }
                return list;
            };

            final List<DenseByteVector> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "uri.csv");
            final DefaultDBTable table = new DefaultDBTable("uritypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(2));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "uri");

            final ReaderFunction<List<URIContent>> readerFunction = rowOutput -> {
                final List<URIContent> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof URIDataCell) {
                        list.add(((URIDataCell)cell).getURIContent());
                    }
                }
                return list;
            };

            final List<URIContent> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));
            Assert.assertThat(values,
                CoreMatchers.hasItems(new URIContent(new URI("knime:////a"), ""), new URIContent(new URI("asd"), "")));
        }
    }

    @Test
    @Ignore
    public void jsonTypeTest() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(TYPE_MAPPING_CSV_PATH + "json.csv");
            final DefaultDBTable table = new DefaultDBTable("jsontypetest", "");

            final DBType dbType = session.getDBType();

            createTable(session, dataTableFromCSV, table, executionMonitor, dbType);
            final InsertParameters insertParameters = getWriterParameters(dataTableFromCSV, dbType);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            Assert.assertThat(actualRowNumbers, Matchers.is(2));

            final DBReader dbReader = session.getAgent(DBReader.class);

            final SQLQuery query = crerateSelectQuery(session.getDialect(), table, "json");

            final ReaderFunction<List<JsonValue>> readerFunction = rowOutput -> {
                final List<JsonValue> list = new ArrayList<>();
                while (rowOutput.hasNext()) {
                    final DataRow row = rowOutput.next();
                    final DataCell cell = row.getCell(0);
                    if (cell instanceof JSONCell) {
                        list.add(((JSONCell)cell).getJsonValue());
                    }
                }
                return list;
            };

            final List<JsonValue> values =
                dbReader.read(readerFunction, executionMonitor, query, getExternalToKnimeTypeMapping(session));

            Assert.assertThat(values.size(), CoreMatchers.is(2));

            final JsonValue firstJson =
                ((JSONCell)JSONCellFactory.create("[{ \"data\": \"data\" }]", false)).getJsonValue();
            final JsonValue secondJson = ((JSONCell)JSONCellFactory
                .create("[{ \"data\": \"data\" }, {\"data1\":\"data1\", \"data2\": \"data2\"}]", false)).getJsonValue();

            Assert.assertThat(values, CoreMatchers.hasItems(firstJson, secondJson));
        }
    }

    //-------------------- Type Mapping --------------------//

    private static final JavaToDataCellConverterFactory<Boolean> BOOLEAN_TO_BOOLEAN_CELL =
        JavaToDataCellConverterRegistry.getInstance().getConverterFactories(Boolean.class, BooleanCellFactory.TYPE)
            .iterator().next();

    private static final JavaToDataCellConverterFactory<Integer> INTEGER_TO_INT_CELL = JavaToDataCellConverterRegistry
        .getInstance().getConverterFactories(Integer.class, IntCellFactory.TYPE).iterator().next();

    private static final JavaToDataCellConverterFactory<Long> LONG_TO_LONG_CELL = JavaToDataCellConverterRegistry
        .getInstance().getConverterFactories(Long.class, LongCellFactory.TYPE).iterator().next();

    private static final JavaToDataCellConverterFactory<LocalDate> LOCAL_DATE_TO_DATE_CELL =
        JavaToDataCellConverterRegistry.getInstance().getConverterFactories(LocalDate.class, LocalDateCellFactory.TYPE)
            .iterator().next();

    private static final JavaToDataCellConverterFactory<LocalTime> LOCAL_TIME_TO_TIME_CELL =
        JavaToDataCellConverterRegistry.getInstance().getConverterFactories(LocalTime.class, LocalTimeCellFactory.TYPE)
            .iterator().next();

    private static final JavaToDataCellConverterFactory<String> STRING_TO_DATE_CELL = JavaToDataCellConverterRegistry
        .getInstance().getConverterFactories(String.class, LocalDateCellFactory.TYPE).iterator().next();

    private static final JavaToDataCellConverterFactory<String> STRING_TO_TIME_CELL = JavaToDataCellConverterRegistry
        .getInstance().getConverterFactories(String.class, LocalTimeCellFactory.TYPE).iterator().next();

    private static final JavaToDataCellConverterFactory<String> STRING_TO_ZONED_DATE_TIME_CELL =
        JavaToDataCellConverterRegistry.getInstance().getConverterFactories(String.class, ZonedDateTimeCellFactory.TYPE)
            .iterator().next();

    private static final JavaToDataCellConverterFactory<String> STRING_TO_DURATION_CELL =
        JavaToDataCellConverterRegistry.getInstance().getConverterFactories(String.class, DurationCellFactory.TYPE)
            .iterator().next();

    private static final JavaToDataCellConverterFactory<String> STRING_TO_PERIOD_CELL = JavaToDataCellConverterRegistry
        .getInstance().getConverterFactories(String.class, PeriodCellFactory.TYPE).iterator().next();

    private static DataTypeMappingConfiguration<SQLType> getExternalToKnimeTypeMapping(final DBSession session) {

        final DBType type = session.getDBType();

        final DataTypeMappingConfiguration<SQLType> defaultTypeMapping = DBTypeMappingRegistry.getInstance()
            .getDBTypeMappingService(type).newDefaultExternalToKnimeMappingConfiguration();

        // Common input rules 
        defaultTypeMapping.addRule("duration", false, STRING_TO_DURATION_CELL).addRule("period", false,
            STRING_TO_PERIOD_CELL);

        // Database specific input rules
        if (MSAccess.DB_TYPE.equals(type)) {
            return defaultTypeMapping.addRule("date", false, LOCAL_DATE_TO_DATE_CELL)
                .addRule("time", false, LOCAL_TIME_TO_TIME_CELL)
                .addRule("zoneddatetime", false, STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (MySQL.DB_TYPE.equals(type)) {
            return defaultTypeMapping.addRule("zoneddatetime", false, STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (Postgres.DB_TYPE.equals(type)) {
            return defaultTypeMapping.addRule("zoneddatetime", false, STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (MSSQLServer.DB_TYPE.equals(type)) {

            if (isJTDSDriver(session)) {
                defaultTypeMapping.addRule("date", false, STRING_TO_DATE_CELL).addRule("time", false,
                    STRING_TO_TIME_CELL);
            }
            return defaultTypeMapping.addRule("zoneddatetime", false, STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (Oracle.DB_TYPE.equals(type)) {
            return defaultTypeMapping.addRule("boolean", false, BOOLEAN_TO_BOOLEAN_CELL)
                .addRule("int", false, INTEGER_TO_INT_CELL).addRule("long", false, LONG_TO_LONG_CELL)
                .addRule("time", false, LOCAL_TIME_TO_TIME_CELL)
                .addRule("zoneddatetime", false, STRING_TO_ZONED_DATE_TIME_CELL);

        } else if (Db2.DB_TYPE.equals(type)) {
            return defaultTypeMapping.addRule("zoneddatetime", false, STRING_TO_ZONED_DATE_TIME_CELL);
        }
        return defaultTypeMapping;
    }

    private static DataTypeMappingConfiguration<SQLType> getKnimeToExternalTypeMapping(final DBType type) {
        return DBTypeMappingRegistry.getInstance().getDBTypeMappingService(type)
            .newDefaultKnimeToExternalMappingConfiguration();
    }

    private static boolean isJTDSDriver(final DBSession session) {

        return session.getSessionInformation().getDriverDefinition().getDriverClass()
            .startsWith("net.sourceforge.jtds.jdbc.");
    }

}
