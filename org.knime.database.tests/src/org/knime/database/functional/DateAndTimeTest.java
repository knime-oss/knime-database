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

import static java.sql.JDBCType.TIMESTAMP_WITH_TIMEZONE;
import static java.sql.JDBCType.VARCHAR;
import static java.time.temporal.ChronoUnit.HOURS;
import static org.hamcrest.CoreMatchers.anyOf;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.Assume.assumeThat;
import static org.knime.database.testing.framework.DBSessionTestHelper.createDBSession;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.FILE_STORE_FACTORY_CREATOR;
import static org.knime.datatype.mapping.DataTypeMappingDirection.EXTERNAL_TO_KNIME;
import static org.knime.datatype.mapping.DataTypeMappingDirection.KNIME_TO_EXTERNAL;

import java.sql.SQLException;
import java.sql.SQLType;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.time.zoneddatetime.ZonedDateTimeCellFactory;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.DBRowOutput;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.extension.deprecated.mssql.MSSQLServerDriverLocator;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableBuilder;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingService;

/**
 * Database date and time writing+reading tests.
 *
 * @author Noemi Balassa
 */
@SuppressWarnings("javadoc")
public class DateAndTimeTest extends AbstractParametrizedDBTest {
    private static final String COLUMN_NAME_VALUE_WITH_TIME_ZONE = "value_with_tz";

    private static final String[] COLUMN_NAMES = {COLUMN_NAME_VALUE_WITH_TIME_ZONE};

    private static final ZoneId TIME_ZONE_ID_ECT = ZoneId.of(ZoneId.SHORT_IDS.get("ECT"));

    private static final ZoneId TIME_ZONE_ID_UTC = ZoneId.of("UTC");

    private static <X> Optional<ConsumptionPath> findPath(final DataTypeMappingService<X, ?, ?> service,
        final DataType knimeType, final X externalType) {
        final Collection<ConsumptionPath> consumptionPaths =
            service.getConsumerRegistry().getAvailableConsumptionPaths(knimeType);
        if (consumptionPaths.isEmpty()) {
            return Optional.empty();
        }
        for (final ConsumptionPath consumptionPath : consumptionPaths) {
            if (consumptionPath.m_consumerFactory.getDestinationType().equals(externalType)) {
                return Optional.of(consumptionPath);
            }
        }
        return Optional.empty();
    }

    private static <X> Optional<ProductionPath> findPath(final DataTypeMappingService<X, ?, ?> service,
        final X externalType, final DataType knimeType) {
        final Collection<ProductionPath> productionPaths =
            service.getProducerRegistry().getAvailableProductionPaths(externalType);
        if (productionPaths.isEmpty()) {
            return Optional.empty();
        }
        for (final ProductionPath productionPath : productionPaths) {
            if (productionPath.m_converterFactory.getDestinationType().equals(knimeType)) {
                return Optional.of(productionPath);
            }
        }
        return Optional.empty();
    }

    private static List<ZonedDateTime> getZonedDateTimesWithMixedTimeZones() {
        final ZonedDateTime ectStartTime = ZonedDateTime.of(2019, 3, 31, 0, 0, 0, 0, TIME_ZONE_ID_ECT);
        final ZonedDateTime utcStartTime = ectStartTime.withZoneSameInstant(TIME_ZONE_ID_UTC);
        final List<ZonedDateTime> zonedDateTimes = new ArrayList<>(6);
        for (int i = 0; 5 > i; ++i) {
            zonedDateTimes.add(ectStartTime.plus(i, HOURS));
        }
        zonedDateTimes.add(utcStartTime.plus(5, HOURS));
        return zonedDateTimes;
    }

    private static List<DataRow> toList(final DBRowOutput rowOutput) {
        final List<DataRow> dataRows = new ArrayList<>();
        while (rowOutput.hasNext()) {
            dataRows.add(rowOutput.next());
        }
        return dataRows;
    }

    public DateAndTimeTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Override
    public void resetDatabase() throws SQLException {
        super.resetDatabase();
    }

    @Test
    public void writeAndReadZonedDateTimesToAndFromTimestampWithTimezone() throws Exception {
        assumeThat(getType(), is(equalTo(Oracle.DB_TYPE)));
        final List<ZonedDateTime> zonedDateTimes = getZonedDateTimesWithMixedTimeZones();
        final DataTableBuilder zonedDataBuilder =
            new DataTableBuilder().withColumn(COLUMN_NAME_VALUE_WITH_TIME_ZONE, ZonedDateTimeCellFactory.TYPE);
        zonedDateTimes.forEach(zonedDataBuilder::addRow);
        writeAndReadDatesAndTimes(zonedDataBuilder.getRowInput(), zonedDataBuilder.getDataRows());
    }

    @Test
    public void writeZonedAndReadOffsetDateTimesToAndFromTimestampWithTimezone() throws Exception {
        assumeThat(getType(), is(anyOf(equalTo(H2.DB_TYPE), equalTo(SQLite.DB_TYPE), equalTo(MSSQLServer.DB_TYPE))));
        final List<ZonedDateTime> zonedDateTimes = getZonedDateTimesWithMixedTimeZones();
        final DataTableBuilder zonedDataBuilder =
            new DataTableBuilder().withColumn(COLUMN_NAME_VALUE_WITH_TIME_ZONE, ZonedDateTimeCellFactory.TYPE);
        zonedDateTimes.forEach(zonedDataBuilder::addRow);
        final DataTableBuilder offsetDataBuilder =
            new DataTableBuilder().withColumn(COLUMN_NAME_VALUE_WITH_TIME_ZONE, ZonedDateTimeCellFactory.TYPE);
        zonedDateTimes.stream().map(ZonedDateTime::withFixedOffsetZone).forEach(offsetDataBuilder::addRow);
        writeAndReadDatesAndTimes(zonedDataBuilder.getRowInput(), offsetDataBuilder.getDataRows());
    }

    @Test
    public void writeZonedAndReadUtcOffsetDateTimesToAndFromTimestampWithTimezone() throws Exception {
        assumeThat(getType(), is(equalTo(Postgres.DB_TYPE)));
        final List<ZonedDateTime> zonedDateTimes = getZonedDateTimesWithMixedTimeZones();
        final DataTableBuilder zonedDataBuilder =
            new DataTableBuilder().withColumn(COLUMN_NAME_VALUE_WITH_TIME_ZONE, ZonedDateTimeCellFactory.TYPE);
        zonedDateTimes.forEach(zonedDataBuilder::addRow);
        final DataTableBuilder utcOffsetDataBuilder =
            new DataTableBuilder().withColumn(COLUMN_NAME_VALUE_WITH_TIME_ZONE, ZonedDateTimeCellFactory.TYPE);
        zonedDateTimes.stream().map(zonedDateTime -> zonedDateTime.withZoneSameInstant(TIME_ZONE_ID_UTC))
            .map(ZonedDateTime::withFixedOffsetZone).forEach(utcOffsetDataBuilder::addRow);
        // Do not create the table a second time, only read the data with a different time-zone.
        writeAndReadDatesAndTimes(zonedDataBuilder.getRowInput(), utcOffsetDataBuilder.getDataRows());
    }

    private void writeAndReadDatesAndTimes(final RowInput rowInput, final List<DataRow> expectedDataRows)
        throws Exception {
        // Given
        final Database<?> database = getDatabase();
        try (CloseableDBSession session = createDBSession(database, EXECUTION_MONITOR)) {
            final DBTable table = new DefaultDBTable("date_and_time_0");
            final boolean sqlServer = MSSQLServer.DB_TYPE.equals(database.getType());
            session.getAgent(DBStructureManipulator.class).createTable(EXECUTION_MONITOR, CreateTableParameters // Forced line break.
                .builder(table).withColumns(new DBColumn(COLUMN_NAME_VALUE_WITH_TIME_ZONE,
                    sqlServer ? "datetimeoffset" : "timestamp with time zone", true))
                .withIfNotExists(true).build());
            final DataTypeMappingService<SQLType, ?, ?> typeMappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(getType());
            final SQLType sqlType = sqlServer
                && MSSQLServerDriverLocator.DRIVER_ID.equals(database.getDriver().getDriverDefinition().getId())
                    ? VARCHAR : TIMESTAMP_WITH_TIMEZONE;
            final DataTypeMappingConfiguration<SQLType> knimeToExternalTypeMappingConfiguration =
                typeMappingService.createMappingConfiguration(KNIME_TO_EXTERNAL);
            knimeToExternalTypeMappingConfiguration.addRule(ZonedDateTimeCellFactory.TYPE,
                findPath(typeMappingService, ZonedDateTimeCellFactory.TYPE, sqlType).get());
            final DataTypeMappingConfiguration<SQLType> externalToKnimeTypeMappingConfiguration =
                typeMappingService.createMappingConfiguration(EXTERNAL_TO_KNIME);
            externalToKnimeTypeMappingConfiguration
                .addRule(findPath(typeMappingService, sqlType, ZonedDateTimeCellFactory.TYPE).get());
            // When
            session.getAgent(DBWriter.class).insert(EXECUTION_MONITOR, table,
                new InsertParameters(new UIParameters(1, true), new InputData(rowInput), COLUMN_NAMES,
                    knimeToExternalTypeMappingConfiguration));
            final SQLQuery query =
                session.getDialect().dataManipulation().createSelectStatement(table.getSchemaName(), table.getName());
            final List<DataRow> readEctData = session.getAgent(DBReader.class).read(EXECUTION_MONITOR,
                FILE_STORE_FACTORY_CREATOR, DateAndTimeTest::toList, query, externalToKnimeTypeMappingConfiguration);
            // Then
            assertThat(readEctData, is(equalTo(expectedDataRows)));
        }
    }
}
