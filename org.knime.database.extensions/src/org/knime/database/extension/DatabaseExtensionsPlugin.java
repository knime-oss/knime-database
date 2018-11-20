/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.extension;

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
import java.util.Calendar;
import java.util.TimeZone;

import org.eclipse.core.runtime.Plugin;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.rowfilter.registry.OperatorValue;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBCellValueConsumerFactory;
import org.knime.database.datatype.mapping.DBCellValueProducerFactory;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.msaccess.MSAccessDestination;
import org.knime.database.extension.msaccess.MSAccessSource;
import org.knime.database.extension.msaccess.agent.rowfilter.MSAccessDBOperatorFunctionBetween;
import org.knime.database.extension.msaccess.agent.rowfilter.MSAccessDBOperatorUnaryFunction;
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
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseExtensionsPlugin.class);

    //we tread all local date and time cells as UTC when we write them to the database and when we read them back
    private static final Calendar CALENDAR = Calendar.getInstance(TimeZone.getDefault());
    //private static final Calendar CALENDAR = Calendar.getInstance(TimeZone.getTimeZone("UTC"));

    private static DatabaseExtensionsPlugin plugin;

    /**
     * Gets the shared instance.
     *
     * @return the shared instance.
     */
    public static DatabaseExtensionsPlugin getInstance() {
        return plugin;
    }

    //------------------------------ SQLite ------------------------------//

    private static void registerSQLiteProducers() {
        // Register SQLite specific producers
        final ProducerRegistry<SQLType, SQLiteSource> reg = MappingFramework.forSourceType(SQLiteSource.class);
        reg.setParent(DBSource.class);
        reg.unregisterAllProducers();

        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP_WITH_TIMEZONE, ZonedDateTime.class,
            (rs, columnIndex) -> {
                final String value = rs.getString(columnIndex);
                return value == null ? null : OffsetDateTime.parse(value).toZonedDateTime();
            }));
    }

    //------------------------------ MS Access ------------------------------//

    private static void registerMSAccessConsumers() {
        // Register MSAccess specific consumers
        final ConsumerRegistry<SQLType, MSAccessDestination> reg =
            MappingFramework.forDestinationType(MSAccessDestination.class);
        reg.setParent(DBDestination.class);
        reg.unregisterAllConsumers();

        reg.register(new DBCellValueConsumerFactory<>(LocalDate.class, JDBCType.TIMESTAMP, (ps, colIdx, v) -> {
            ps.setDate(colIdx, Date.valueOf(v));
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalTime.class, JDBCType.TIMESTAMP, (ps, colIdx, v) -> {
            ps.setTime(colIdx, Time.valueOf(v));
        }));
    }

    private static void registerMSAccessProducers() {
        // Register MSAccess specific producers
        final ProducerRegistry<SQLType, MSAccessSource> reg = MappingFramework.forSourceType(MSAccessSource.class);
        reg.setParent(DBSource.class);
        reg.unregisterAllProducers();

        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP, LocalDate.class, (rs, columnIndex) -> {
            final Date value = rs.getDate(columnIndex);
            return value == null ? null : value.toLocalDate();
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP, LocalTime.class, (rs, columnIndex) -> {
            final Time value = rs.getTime(columnIndex);
            return value == null ? null : value.toLocalTime();
        }));
    }

    //------------------------------ MySQL ------------------------------//

    private static void registerMySQLConsumers() {
        // Register MSAccess specific consumers
        final ConsumerRegistry<SQLType, MySQLDestination> reg =
            MappingFramework.forDestinationType(MySQLDestination.class);
        reg.setParent(DBDestination.class);
        reg.unregisterAllConsumers();

        reg.register(new DBCellValueConsumerFactory<>(LocalDate.class, JDBCType.DATE, (ps, colIdx, v) -> {
            //use fixed calendar object to prevent unwanted time conversion
            ps.setDate(colIdx, Date.valueOf(v), CALENDAR);
            //This should work according to
            //http://mail.openjdk.java.net/pipermail/jdbc-spec-discuss/2012-December/000010.html
            //ps.setObject(colIdx, v, JDBCType.DATE);
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalTime.class, JDBCType.TIME, (ps, colIdx, v) -> {
            //use fixed calendar object to prevent unwanted time conversion
            ps.setTime(colIdx, Time.valueOf(v), CALENDAR);
            //This should work according to
            //http://mail.openjdk.java.net/pipermail/jdbc-spec-discuss/2012-December/000010.html
            //ps.setObject(colIdx, v, JDBCType.TIME);
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalDateTime.class, JDBCType.TIMESTAMP, (ps, colIdx, v) -> {
            //use fixed calendar object to prevent unwanted time conversion
            ps.setTimestamp(colIdx, Timestamp.valueOf(v), CALENDAR);
            //This should work with Java 8 according to
            //http://mail.openjdk.java.net/pipermail/jdbc-spec-discuss/2012-December/000010.html
            //ps.setObject(colIdx, v, JDBCType.TIMESTAMP);
        }));
    }

    private static void registerMySQLProducers() {
        // Register MSAccess specific producers
        final ProducerRegistry<SQLType, MySQLSource> reg = MappingFramework.forSourceType(MySQLSource.class);
        reg.setParent(DBSource.class);
        reg.unregisterAllProducers();

        reg.register(new DBCellValueProducerFactory<>(JDBCType.DATE, LocalDate.class, (rs, columnIndex) -> {
            //use fixed calendar object to prevent unwanted time conversion
            final Date value = rs.getDate(columnIndex, CALENDAR);
            return value == null ? null : value.toLocalDate();
            //This should work with Java 8 according to
            //http://mail.openjdk.java.net/pipermail/jdbc-spec-discuss/2012-December/000010.html
            //return rs.getObject(columnIndex, LocalDate.class);
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIME, LocalTime.class, (rs, columnIndex) -> {
            //use fixed calendar object to prevent unwanted time conversion
            final Time value = rs.getTime(columnIndex, CALENDAR);
            return value == null ? null : value.toLocalTime();
            //This should work with Java 8 according to
            //http://mail.openjdk.java.net/pipermail/jdbc-spec-discuss/2012-December/000010.html
            //return rs.getObject(columnIndex, LocalTime.class);
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP, LocalDateTime.class, (rs, columnIndex) -> {
            //use fixed calendar object to prevent unwanted time conversion
            final Timestamp value = rs.getTimestamp(columnIndex, CALENDAR);
            return value == null ? null : value.toLocalDateTime();
            //This should work with Java 8 according to
            //http://mail.openjdk.java.net/pipermail/jdbc-spec-discuss/2012-December/000010.html
            //return rs.getObject(columnIndex, LocalDateTime.class);
        }));
    }

    /**
     * Registers the mappings from Java types to database types.
     */
    private static void registerTypeMappings() {

        registerSQLiteProducers();

        registerMSAccessConsumers();
        registerMSAccessProducers();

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
