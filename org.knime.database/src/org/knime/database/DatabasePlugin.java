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
 *
 * History
 *   Mar 28, 2018 (Noemi_Balassa): created
 */
package org.knime.database;

import java.io.InputStream;
import java.io.Writer;
import java.math.BigDecimal;
import java.sql.Clob;
import java.sql.Date;
import java.sql.JDBCType;
import java.sql.SQLType;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.core.runtime.Plugin;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.node.NodeLogger;
import org.knime.database.datatype.mapping.DBCellValueConsumerFactory;
import org.knime.database.datatype.mapping.DBCellValueProducerFactory;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.driver.DBDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.MutableDriverLocator;
import org.osgi.framework.BundleContext;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 * KNIME Database plug-in.
 *
 * @author Noemi Balassa
 */
public class DatabasePlugin extends Plugin {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabasePlugin.class);

    // FIXME: Eliminate the code duplication between this class and DatabaseDriverTableEditor.
    private static final String PREFERENCE_KEY_DATABASE_TYPE = "database_type";

    private static final String PREFERENCE_KEY_DESCRIPTION = "description";

    private static final String PREFERENCE_KEY_DRIVER_CLASS = "driver_class";

    private static final String PREFERENCE_KEY_NAME = "name";

    private static final String PREFERENCE_KEY_URL_TEMPLATE = "url_template";

    private static final String PREFERENCE_KEY_VERSION = "version";

    private static final String PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS = "/drivers";

    private static DatabasePlugin plugin;

    /**
     * Gets the shared instance.
     *
     * @return the shared instance.
     */
    public static DatabasePlugin getInstance() {
        return plugin;
    }

    private static void registerConsumers() {
        final DBCellValueConsumerFactory<String> varcharStringConsumer =
            new DBCellValueConsumerFactory<>(String.class, JDBCType.VARCHAR, (ps, colIdx, v) -> {
                ps.setString(colIdx, v);
            });
        final DBCellValueConsumerFactory<Object> varcharObjectConsumer =
            new DBCellValueConsumerFactory<>(Object.class, JDBCType.VARCHAR, (ps, colIdx, v) -> {
                ps.setString(colIdx, v.toString());
            });
        final DBCellValueConsumerFactory<String> clobConsumer =
            new DBCellValueConsumerFactory<>(String.class, JDBCType.CLOB, (ps, colIdx, v) -> {
                final Clob clob = ps.getConnection().createClob();
                try (Writer clobWriter = clob.setCharacterStream(1);) {
                    clobWriter.write(v);
                    ps.setClob(colIdx, clob);
                }
            });
        final DBCellValueConsumerFactory<Integer> integerConsumer =
            new DBCellValueConsumerFactory<>(Integer.class, JDBCType.INTEGER, (ps, colIdx, v) -> {
                ps.setInt(colIdx, v);
            });
        final DBCellValueConsumerFactory<Double> doubleConsumer =
            new DBCellValueConsumerFactory<>(Double.class, JDBCType.DOUBLE, (ps, colIdx, v) -> {
                ps.setDouble(colIdx, v);
            });
        final DBCellValueConsumerFactory<Integer> numericIntegerConsumer =
            new DBCellValueConsumerFactory<>(Integer.class, JDBCType.NUMERIC, (ps, colIdx, v) -> {
                ps.setInt(colIdx, v);
            });
        final DBCellValueConsumerFactory<Long> numericLongConsumer =
            new DBCellValueConsumerFactory<>(Long.class, JDBCType.NUMERIC, (ps, colIdx, v) -> {
                ps.setLong(colIdx, v);
            });
        final DBCellValueConsumerFactory<Double> numericDoubleConsumer =
            new DBCellValueConsumerFactory<>(Double.class, JDBCType.NUMERIC, (ps, colIdx, v) -> {
                ps.setBigDecimal(colIdx, BigDecimal.valueOf(v));
            });
        final DBCellValueConsumerFactory<Long> bigintLongConsumer =
            new DBCellValueConsumerFactory<>(Long.class, JDBCType.BIGINT, (ps, colIdx, v) -> {
                ps.setLong(colIdx, v);
            });
        final DBCellValueConsumerFactory<Double> decimalDoubleConsumer =
            new DBCellValueConsumerFactory<>(Double.class, JDBCType.DECIMAL, (ps, colIdx, v) -> {
                ps.setBigDecimal(colIdx, BigDecimal.valueOf(v));
            });
        // Date and time
        final DBCellValueConsumerFactory<Duration> numericDurationConsumer =
            new DBCellValueConsumerFactory<>(Duration.class, JDBCType.NUMERIC, (ps, colIdx, v) -> {
                ps.setLong(colIdx, v.getSeconds());
            });
        final DBCellValueConsumerFactory<LocalDate> dateLocalDateConsumer =
            new DBCellValueConsumerFactory<>(LocalDate.class, JDBCType.DATE, (ps, colIdx, v) -> {
                ps.setDate(colIdx, Date.valueOf(v));
            });
        final DBCellValueConsumerFactory<LocalTime> timeLocalTimeConsumer =
                new DBCellValueConsumerFactory<>(LocalTime.class, JDBCType.TIME, (ps, colIdx, v) -> {
                    ps.setTime(colIdx, Time.valueOf(v));
                });
        final DBCellValueConsumerFactory<LocalDateTime> timestampLocalDateTimeConsumer =
            new DBCellValueConsumerFactory<>(LocalDateTime.class, JDBCType.TIMESTAMP, (ps, colIdx, v) -> {
                ps.setTimestamp(colIdx, Timestamp.valueOf(v));
            });
        final DBCellValueConsumerFactory<Period> varcharPeriodConsumer =
            new DBCellValueConsumerFactory<>(Period.class, JDBCType.VARCHAR, (ps, colIdx, v) -> {
                ps.setString(colIdx, v.toString());
            });
        final DBCellValueConsumerFactory<Boolean> booleanConsumer =
                new DBCellValueConsumerFactory<>(Boolean.class, JDBCType.BOOLEAN, (ps, colIdx, v) -> {
                    ps.setBoolean(colIdx, v);
                });
        final DBCellValueConsumerFactory<InputStream> binaryInputStreamConsumer =
                new DBCellValueConsumerFactory<>(InputStream.class, JDBCType.BINARY, (ps, colIdx, v) -> {
                    ps.setBinaryStream(colIdx, v);
                });

        final ConsumerRegistry<SQLType, DBDestination> mfd = MappingFramework.forDestinationType(DBDestination.class);
        mfd.unregisterAllConsumers().register(varcharStringConsumer).register(varcharObjectConsumer)
            .register(clobConsumer).register(integerConsumer).register(doubleConsumer).register(numericIntegerConsumer)
            .register(numericLongConsumer).register(numericDoubleConsumer).register(bigintLongConsumer)
            .register(decimalDoubleConsumer).register(numericDurationConsumer).register(dateLocalDateConsumer)
            .register(timeLocalTimeConsumer).register(timestampLocalDateTimeConsumer).register(varcharPeriodConsumer)
            .register(booleanConsumer).register(binaryInputStreamConsumer);
    }

    private static void registerProducers() {
        final DBCellValueProducerFactory<String> stringVarcharProducer =
            new DBCellValueProducerFactory<>(JDBCType.VARCHAR, String.class, (rs, columnIndex) -> {
                return rs.getString(columnIndex);
            });
        final DBCellValueProducerFactory<String> clobProducer =
            new DBCellValueProducerFactory<>(JDBCType.CLOB, String.class, (rs, columnIndex) -> {
                final Clob clob = rs.getClob(columnIndex);
                return clob == null ? null : clob.getSubString(1, (int)clob.length());
            });
        final DBCellValueProducerFactory<Integer> integerTinyintProducer =
                new DBCellValueProducerFactory<>(JDBCType.TINYINT, Integer.class, (rs, columnIndex) -> {
                    final int value = rs.getByte(columnIndex);
                    return rs.wasNull() ? null : value;
                });
        final DBCellValueProducerFactory<Integer> integerSmallintProducer =
                new DBCellValueProducerFactory<>(JDBCType.SMALLINT, Integer.class, (rs, columnIndex) -> {
                    final int value = rs.getShort(columnIndex);
                    return rs.wasNull() ? null : value;
                });
        final DBCellValueProducerFactory<Double> doubleIntegerProducer =
                new DBCellValueProducerFactory<>(JDBCType.INTEGER, Double.class, (rs, columnIndex) -> {
                    final double value = rs.getDouble(columnIndex);
                    return rs.wasNull() ? null : value;
                });
        final DBCellValueProducerFactory<Integer> integerProducer =
            new DBCellValueProducerFactory<>(JDBCType.INTEGER, Integer.class, (rs, columnIndex) -> {
                final int value = rs.getInt(columnIndex);
                return rs.wasNull() ? null : value;
            });
        final DBCellValueProducerFactory<Double> doubleRealProducer =
                new DBCellValueProducerFactory<>(JDBCType.REAL, Double.class, (rs, columnIndex) -> {
                    final double value = rs.getFloat(columnIndex);
                    return rs.wasNull() ? null : value;
                });
        final DBCellValueProducerFactory<Double> doubleFloatProducer =
                new DBCellValueProducerFactory<>(JDBCType.FLOAT, Double.class, (rs, columnIndex) -> {
                    final double value = rs.getFloat(columnIndex);
                    return rs.wasNull() ? null : value;
                });
        final DBCellValueProducerFactory<Double> doubleProducer =
            new DBCellValueProducerFactory<>(JDBCType.DOUBLE, Double.class, (rs, columnIndex) -> {
                final double value = rs.getDouble(columnIndex);
                return rs.wasNull() ? null : value;
            });
        final DBCellValueProducerFactory<Integer> integerNumericProducer =
            new DBCellValueProducerFactory<>(JDBCType.NUMERIC, Integer.class, (rs, columnIndex) -> {
                final int value = rs.getInt(columnIndex);
                return rs.wasNull() ? null : value;
            });
        final DBCellValueProducerFactory<Long> longNumericProducer =
            new DBCellValueProducerFactory<>(JDBCType.NUMERIC, Long.class, (rs, columnIndex) -> {
                final long value = rs.getLong(columnIndex);
                return rs.wasNull() ? null : value;
            });
        final DBCellValueProducerFactory<Double> doubleNumericProducer =
            new DBCellValueProducerFactory<>(JDBCType.NUMERIC, Double.class, (rs, columnIndex) -> {
                final BigDecimal value = rs.getBigDecimal(columnIndex);
                return value == null ? null : value.doubleValue();
            });
        final DBCellValueProducerFactory<Double> doubleBigintProducer =
            new DBCellValueProducerFactory<>(JDBCType.BIGINT, Double.class, (rs, columnIndex) -> {
                final double value = rs.getDouble(columnIndex);
                return rs.wasNull() ? null : value;
            });
        final DBCellValueProducerFactory<Long> longBigintProducer =
            new DBCellValueProducerFactory<>(JDBCType.BIGINT, Long.class, (rs, columnIndex) -> {
                final long value = rs.getLong(columnIndex);
                return rs.wasNull() ? null : value;
            });
        final DBCellValueProducerFactory<Double> doubleDecimalProducer =
            new DBCellValueProducerFactory<>(JDBCType.DECIMAL, Double.class, (rs, columnIndex) -> {
                final BigDecimal value = rs.getBigDecimal(columnIndex);
                return value == null ? null : value.doubleValue();
            });
        // Date and time
        final DBCellValueProducerFactory<Duration> durationNumericProducer =
            new DBCellValueProducerFactory<>(JDBCType.NUMERIC, Duration.class, (rs, columnIndex) -> {
                final long value = rs.getLong(columnIndex);
                return rs.wasNull() ? null : Duration.ofSeconds(value);
            });
        final DBCellValueProducerFactory<LocalDate> localDateDateProducer =
            new DBCellValueProducerFactory<>(JDBCType.DATE, LocalDate.class, (rs, columnIndex) -> {
                final Date value = rs.getDate(columnIndex);
                return value == null ? null : value.toLocalDate();
            });
        final DBCellValueProducerFactory<LocalDateTime> localDateTimeTimestampProducer =
            new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP, LocalDateTime.class, (rs, columnIndex) -> {
                final Timestamp value = rs.getTimestamp(columnIndex);
                return value == null ? null : value.toLocalDateTime();
            });
        final DBCellValueProducerFactory<LocalTime> localTimeTimeProducer =
            new DBCellValueProducerFactory<>(JDBCType.TIME, LocalTime.class, (rs, columnIndex) -> {
                final Time value = rs.getTime(columnIndex);
                return value == null ? null : value.toLocalTime();
            });
        final DBCellValueProducerFactory<Period> periodVarcharProducer =
            new DBCellValueProducerFactory<>(JDBCType.VARCHAR, Period.class, (rs, columnIndex) -> {
                final String value = rs.getString(columnIndex);
                return value == null ? null : Period.parse(value);
            });
        final DBCellValueProducerFactory<Boolean> booleanProducer =
                new DBCellValueProducerFactory<>(JDBCType.BOOLEAN, Boolean.class, (rs, columnIndex) -> {
                    final boolean value = rs.getBoolean(columnIndex);
                    return rs.wasNull() ? null : value;
                });
        final DBCellValueProducerFactory<Boolean> booleanBitProducer =
                new DBCellValueProducerFactory<>(JDBCType.BIT, Boolean.class, (rs, columnIndex) -> {
                    final boolean value = rs.getBoolean(columnIndex);
                    return rs.wasNull() ? null : value;
                });
        final DBCellValueProducerFactory<InputStream> inputStreamBinaryProducer =
                new DBCellValueProducerFactory<>(JDBCType.BINARY, InputStream.class, (rs, columnIndex) -> {
                    final InputStream value = rs.getBinaryStream(columnIndex);
                    return rs.wasNull() ? null : value;
                });
        // Register the specific producers
        final ProducerRegistry<SQLType, DBSource> producerRegistry = MappingFramework.forSourceType(DBSource.class);
        producerRegistry.unregisterAllProducers().register(stringVarcharProducer).register(clobProducer)
            .register(integerTinyintProducer).register(integerSmallintProducer)
            .register(doubleIntegerProducer).register(integerProducer)
            .register(doubleRealProducer).register(doubleFloatProducer).register(doubleProducer)
            .register(integerNumericProducer).register(longNumericProducer).register(doubleNumericProducer)
            .register(doubleBigintProducer).register(longBigintProducer).register(doubleDecimalProducer)
            .register(durationNumericProducer).register(localDateDateProducer).register(localDateTimeTimestampProducer)
            .register(localTimeTimeProducer).register(periodVarcharProducer)
            .register(booleanProducer).register(booleanBitProducer).register(inputStreamBinaryProducer);
        // Register the generic object and string producers for all known SQL types
        for (final SQLType sqlType : JDBCType.values()) {
            final DBCellValueProducerFactory<Object> objectProducer =
                new DBCellValueProducerFactory<>(sqlType, Object.class, (rs, columnIndex) -> {
                    return rs.getObject(columnIndex);
                });
            producerRegistry.register(objectProducer);
            if (sqlType != JDBCType.VARCHAR && sqlType != JDBCType.CLOB) {
                final DBCellValueProducerFactory<String> stringProducer =
                    new DBCellValueProducerFactory<>(sqlType, String.class, (rs, columnIndex) -> {
                        final Object object = rs.getObject(columnIndex);
                        return object == null || rs.wasNull() ? null : object.toString();
                    });
                producerRegistry.register(stringProducer);
            }
        }
    }

    /**
     * Registers the mappings from Java types to database types.
     */
    private static void registerTypeMappings() {
        registerConsumers();
        registerProducers();
    }

    private static void setInstance(final DatabasePlugin instance) {
        plugin = instance;
    }

    /**
     * Constructs a {@link DatabasePlugin} object.
     */
    public DatabasePlugin() {
        setInstance(this);
    }

    /**
     * Registers the drivers defined on the UI.
     */
    public void registerDrivers() {
        DBDriverRegistry.getInstance().register(collectDriverLocators());
    }

    @Override
    public void start(final BundleContext context) throws Exception {
        registerDrivers();
        registerTypeMappings();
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

    private Collection<DBDriverLocator> collectDriverLocators() {
        Collection<DBDriverLocator> result = Collections.emptyList();
        final IEclipsePreferences driversNode = InstanceScope.INSTANCE.getNode(getDriversNodeQualifier());
        if (driversNode != null) {
            try {
                final String[] childrenNames = driversNode.childrenNames();
                if (childrenNames.length > 0) {
                    result = new ArrayList<>(childrenNames.length);
                }
                for (final String driverNodeName : childrenNames) {
                    final Preferences driverNode = driversNode.node(driverNodeName);
                    final String dbTypeId = StringUtils.stripToEmpty(driverNode.get(PREFERENCE_KEY_DATABASE_TYPE, ""));
                    final DBType dbType = dbTypeId.isEmpty() ? DBType.DEFAULT
                        : DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType(dbTypeId);
                    final MutableDriverLocator locator = new MutableDriverLocator(driverNodeName, // ID
                        driverNode.get(PREFERENCE_KEY_NAME, driverNodeName), // The ID if the name is missing.
                        driverNode.get(PREFERENCE_KEY_DRIVER_CLASS, ""), dbType,
                        driverNode.get(PREFERENCE_KEY_DESCRIPTION, ""), driverNode.get(PREFERENCE_KEY_URL_TEMPLATE, ""),
                        driverNode.get(PREFERENCE_KEY_VERSION, ""));
                    try {
                        if (driverNode.nodeExists("paths")) {
                            final Preferences driverPathsNode = driverNode.node("paths");
                            final String[] keys = driverPathsNode.keys();
                            if (keys.length > 0) {
                                final Map<Integer, String> paths = new TreeMap<>();
                                for (final String key : keys) {
                                    final Integer index;
                                    try {
                                        index = Integer.valueOf(key);
                                    } catch (final NumberFormatException exception) {
                                        LOGGER.error("Invalid driver path key.", exception);
                                        continue;
                                    }
                                    final String path = driverPathsNode.get(key, "");
                                    if (!path.isEmpty()) {
                                        if (null != paths.putIfAbsent(index, path)) {
                                            LOGGER.error("Multiple values for the same database driver path index."
                                                + " The first value is retained.");
                                        }
                                    }
                                }
                                locator.setDriverPaths(paths.values());
                            }
                        }
                    } catch (final BackingStoreException exception) {
                        LOGGER.error("Database driver paths for driver \"" + driverNodeName + "\" could not be loaded.",
                            exception);
                    }
                    result.add(locator);
                }
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
        return result;
    }

    private String getDriversNodeQualifier() {
        return getBundle().getSymbolicName().concat(PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS);
    }
}
