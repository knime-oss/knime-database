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

package org.knime.database.extension;

import java.io.InputStream;
import java.sql.Date;
import java.sql.JDBCType;
import java.sql.SQLType;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;

import org.eclipse.core.runtime.Plugin;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.knime.base.data.filter.row.dialog.registry.OperatorValue;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.node.NodeLogger;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBCellValueConsumerFactory;
import org.knime.database.datatype.mapping.DBCellValueProducerFactory;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.extension.bigquery.BigQueryDestination;
import org.knime.database.extension.bigquery.BigQuerySource;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.msaccess.MSAccessDestination;
import org.knime.database.extension.msaccess.MSAccessSource;
import org.knime.database.extension.msaccess.agent.rowfilter.MSAccessDBOperatorFunctionBetween;
import org.knime.database.extension.msaccess.agent.rowfilter.MSAccessDBOperatorUnaryFunction;
import org.knime.database.extension.mssql.MSSQLServerDestination;
import org.knime.database.extension.mssql.MSSQLServerSource;
import org.knime.database.extension.mysql.MySQLDestination;
import org.knime.database.extension.mysql.MySQLSource;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.extension.sqlite.SQLiteSource;
import org.knime.database.extension.sqlite.agent.rowfilter.SQLiteDBOperatorFunctionBetween;
import org.knime.database.extension.sqlite.agent.rowfilter.SQLiteDBOperatorUnaryFunction;
import org.osgi.framework.BundleContext;
import org.osgi.service.prefs.BackingStoreException;

/**
 * KNIME database extensions plug-in.
 *
 * @author Viktor Buria
 */
public class DatabaseExtensionsPlugin extends Plugin {
    private static final Calendar CALENDAR = Calendar.getInstance();

    private static final DateTimeFormatter DATE_TIME_FORMATTER_MS_SQL_SERVER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSSS ZZZZZ");

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseExtensionsPlugin.class);

    private static DatabaseExtensionsPlugin plugin;

    /**
     * Gets the shared instance.
     *
     * @return the shared instance.
     */
    public static DatabaseExtensionsPlugin getInstance() {
        return plugin;
    }

    //------------------------------ BigQuery ------------------------------//

    private static void registerBigQueryConsumers() {
        final ConsumerRegistry<SQLType, BigQueryDestination> registry =
                MappingFramework.forDestinationType(BigQueryDestination.class);
        registry.setParent(DBDestination.class);
        registry.unregisterAllConsumers();
    }

    private static void registerBigQueryProducers() {
        final ProducerRegistry<SQLType, BigQuerySource> registry =
                MappingFramework.forSourceType(BigQuerySource.class);
        registry.setParent(DBSource.class);
        registry.unregisterAllProducers();
    }

    //------------------------------ SQLite ------------------------------//

    private static void registerSQLiteProducers() {
        // Register SQLite specific producers
        final ProducerRegistry<SQLType, SQLiteSource> reg = MappingFramework.forSourceType(SQLiteSource.class);
        reg.setParent(DBSource.class);
        reg.unregisterAllProducers();

        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP_WITH_TIMEZONE, ZonedDateTime.class,
            (rs, parameters) -> {
                final String value = rs.getString(parameters.getColumnIndex());
                return value == null || rs.wasNull() ? null : OffsetDateTime.parse(value).toZonedDateTime();
            }));
    }

    //------------------------------ MS Access ------------------------------//

    private static void registerMSAccessConsumers() {
        // Register MSAccess specific consumers
        final ConsumerRegistry<SQLType, MSAccessDestination> reg =
            MappingFramework.forDestinationType(MSAccessDestination.class);
        reg.setParent(DBDestination.class);
        reg.unregisterAllConsumers();

        reg.register(new DBCellValueConsumerFactory<>(LocalDate.class, JDBCType.TIMESTAMP, (ps, parameters, v) -> {
            ps.setDate(parameters.getColumnIndex(), Date.valueOf(v));
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalTime.class, JDBCType.TIMESTAMP, (ps, parameters, v) -> {
            ps.setTime(parameters.getColumnIndex(), Time.valueOf(v));
        }));
    }

    private static void registerMSAccessProducers() {
        // Register MSAccess specific producers
        final ProducerRegistry<SQLType, MSAccessSource> reg = MappingFramework.forSourceType(MSAccessSource.class);
        reg.setParent(DBSource.class);
        reg.unregisterAllProducers();

        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP, LocalDate.class, (rs, parameters) -> {
            final Date value = rs.getDate(parameters.getColumnIndex());
            return value == null ? null : value.toLocalDate();
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP, LocalTime.class, (rs, parameters) -> {
            final Time value = rs.getTime(parameters.getColumnIndex());
            return value == null ? null : value.toLocalTime();
        }));
    }

    //------------------------------ MS SQL Server ------------------------------//

    private static void registerMsSqlServerConsumers() {
        final ConsumerRegistry<SQLType, MSSQLServerDestination> reg =
            MappingFramework.forDestinationType(MSSQLServerDestination.class);
        reg.setParent(DBDestination.class);
        reg.unregisterAllConsumers();

        reg.register(new DBCellValueConsumerFactory<>(ZonedDateTime.class, JDBCType.VARCHAR, (ps, parameters, v) -> {
            ps.setString(parameters.getColumnIndex(), DATE_TIME_FORMATTER_MS_SQL_SERVER.format(v.toOffsetDateTime()));
        }));
    }

    private static void registerMsSqlServerProducers() {
        final ProducerRegistry<SQLType, MSSQLServerSource> reg =
            MappingFramework.forSourceType(MSSQLServerSource.class);
        reg.setParent(DBSource.class);
        reg.unregisterAllProducers();

        reg.register(new DBCellValueProducerFactory<>(JDBCType.VARCHAR, ZonedDateTime.class, (rs, parameters) -> {
            final String value = rs.getString(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null
                : DATE_TIME_FORMATTER_MS_SQL_SERVER.parse(value, OffsetDateTime::from).toZonedDateTime();
        }));
    }

    //------------------------------ MySQL ------------------------------//
    // The calendar is used to avoid a MySQL 8 driver bug: https://bugs.mysql.com/bug.php?id=91112

    private static void registerMySQLConsumers() {
        final ConsumerRegistry<SQLType, MySQLDestination> reg =
            MappingFramework.forDestinationType(MySQLDestination.class);
        reg.setParent(DBDestination.class);
        reg.unregisterAllConsumers();

        reg.register(new DBCellValueConsumerFactory<>(LocalDate.class, JDBCType.DATE, (ps, parameters, v) -> {
            ps.setDate(parameters.getColumnIndex(), Date.valueOf(v), CALENDAR);
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalDateTime.class, JDBCType.TIMESTAMP, (ps, parameters, v) -> {
            ps.setTimestamp(parameters.getColumnIndex(), Timestamp.valueOf(v), CALENDAR);
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalTime.class, JDBCType.TIME, (ps, parameters, v) -> {
            ps.setTime(parameters.getColumnIndex(), Time.valueOf(v), CALENDAR);
        }));
        reg.register(
            new DBCellValueConsumerFactory<>(InputStream.class, JDBCType.BLOB, (ps, parameters, v) -> {
                ps.setBinaryStream(parameters.getColumnIndex(), v);
            }));
    }

    private static void registerMySQLProducers() {
        final ProducerRegistry<SQLType, MySQLSource> reg = MappingFramework.forSourceType(MySQLSource.class);
        reg.setParent(DBSource.class);
        reg.unregisterAllProducers();

        reg.register(new DBCellValueProducerFactory<>(JDBCType.DATE, LocalDate.class, (rs, parameters) -> {
            final Date value = rs.getDate(parameters.getColumnIndex(), CALENDAR);
            return value == null ? null : value.toLocalDate();
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIME, LocalTime.class, (rs, parameters) -> {
            final Time value = rs.getTime(parameters.getColumnIndex(), CALENDAR);
            return value == null ? null : value.toLocalTime();
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP, LocalDateTime.class, (rs, parameters) -> {
            final Timestamp value = rs.getTimestamp(parameters.getColumnIndex(), CALENDAR);
            return value == null || rs.wasNull() ? null : value.toLocalDateTime();
        }));
    }

    /**
     * Registers the mappings from Java types to database types.
     */
    private static void registerTypeMappings() {
        registerBigQueryConsumers();
        registerBigQueryProducers();

        registerSQLiteProducers();

        registerMSAccessConsumers();
        registerMSAccessProducers();

        registerMsSqlServerConsumers();
        registerMsSqlServerProducers();

        registerMySQLConsumers();
        registerMySQLProducers();
    }

    /**
     * Registers the operators for SQLite database Row Filter component.
     */
    private static void registerSQLiteRowFilterOperators() {
        // Functions
        final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(SQLite.DB_TYPE);

        final DBOperatorFunction unaryFunction = new SQLiteDBOperatorUnaryFunction();

        // EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.EQUAL, OperatorValue.builder(unaryFunction).build());

        // NOT EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.NOT_EQUAL, OperatorValue.builder(unaryFunction).build());

        // GREATER
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER, OperatorValue.builder(unaryFunction).build());

        // GREATER OR EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER_OR_EQUAL,
            OperatorValue.builder(unaryFunction).build());

        // LESS
        operatorRegistry.addDateTimeOperator(DBOperators.LESS, OperatorValue.builder(unaryFunction).build());

        // LESS OR EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.LESS_OR_EQUAL, OperatorValue.builder(unaryFunction).build());

        // BETWEEN
        operatorRegistry.addDateTimeOperator(DBOperators.BETWEEN,
            OperatorValue.<DBOperatorFunction> builder(new SQLiteDBOperatorFunctionBetween()).build());

        /* TODO: AP-10402: Support "IN" operation in DB Row Filter node
        // IN
        operatorRegistry.addDateTimeOperator(DBOperators.IN,
            OperatorValue.<DBOperatorFunction> builder(new SQLiteDBOperatorFunctionIn()).build());*/
    }

    /**
     * Registers the operators for Microsoft Access database Row Filter component.
     */
    private static void registerMSAccessRowFilterOperators() {
        // Functions
        final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(MSAccess.DB_TYPE);

        final DBOperatorFunction unaryFunction = new MSAccessDBOperatorUnaryFunction();

        // EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.EQUAL, OperatorValue.builder(unaryFunction).build());

        // NOT EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.NOT_EQUAL, OperatorValue.builder(unaryFunction).build());

        // GREATER
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER, OperatorValue.builder(unaryFunction).build());

        // GREATER OR EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER_OR_EQUAL,
            OperatorValue.builder(unaryFunction).build());

        // LESS
        operatorRegistry.addDateTimeOperator(DBOperators.LESS, OperatorValue.builder(unaryFunction).build());

        // LESS OR EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.LESS_OR_EQUAL, OperatorValue.builder(unaryFunction).build());

        // BETWEEN
        operatorRegistry.addDateTimeOperator(DBOperators.BETWEEN,
            OperatorValue.<DBOperatorFunction> builder(new MSAccessDBOperatorFunctionBetween()).build());

        /* TODO: AP-10402: Support "IN" operation in DB Row Filter node
        // IN
        operatorRegistry.addDateTimeOperator(DBOperators.IN,
            OperatorValue.<DBOperatorFunction> builder(new MSAccessDBOperatorFunctionIn()).build());*/
    }

    private static void setInstance(final DatabaseExtensionsPlugin instance) {
        plugin = instance;
    }

    /**
     * Constructs a {@link DatabaseExtensionsPlugin} object.
     */
    public DatabaseExtensionsPlugin() {
        setInstance(this);
    }

    @Override
    public void start(final BundleContext context) throws Exception {
        registerTypeMappings();
        registerSQLiteRowFilterOperators();
        registerMSAccessRowFilterOperators();
    }

    @Override
    public void stop(final BundleContext context) throws Exception {
        plugin = null;
        // This plug-in does not extend AbstractUIPlugin, thus the preferences need to be explicitly saved.
        try {
            InstanceScope.INSTANCE.getNode(getBundle().getSymbolicName()).flush();
        } catch (final BackingStoreException exception) {
            // The message is inspired by the built-in Eclipse message.
            LOGGER.error("Problems saving the database plug-in preferences.", exception);
        } finally {
            super.stop(context);
        }
    }
}
