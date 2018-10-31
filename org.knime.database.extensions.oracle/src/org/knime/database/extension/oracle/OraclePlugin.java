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
package org.knime.database.extension.oracle;

import java.math.BigDecimal;
import java.sql.JDBCType;
import java.sql.SQLType;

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
import org.knime.database.extension.oracle.agent.rowfilter.OracleDBOperatorFunctionBetween;
import org.knime.database.extension.oracle.agent.rowfilter.OracleDBOperatorUnaryFunction;
import org.osgi.framework.BundleContext;
import org.osgi.service.prefs.BackingStoreException;

/**
 * KNIME Database plug-in.
 *
 * @author Noemi Balassa
 */
public class OraclePlugin extends Plugin {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(OraclePlugin.class);

    private static OraclePlugin plugin;

    /**
     * Gets the shared instance.
     *
     * @return the shared instance.
     */
    public static OraclePlugin getInstance() {
        return plugin;
    }

    private static void registerConsumers() {
        final DBCellValueConsumerFactory<Double, OracleDestination, OracleSource> numericDoubleConsumer =
                new DBCellValueConsumerFactory<>(Double.class, JDBCType.NUMERIC, (ps, colIdx, v) -> {
                    ps.setBigDecimal(colIdx, BigDecimal.valueOf(v));
                });
        final DBCellValueConsumerFactory<Long, OracleDestination, OracleSource> numericLongConsumer =
                new DBCellValueConsumerFactory<>(Long.class, JDBCType.NUMERIC, (ps, colIdx, v) -> {
                    ps.setLong(colIdx, v);
                });
        final DBCellValueConsumerFactory<Integer, OracleDestination, OracleSource> numericIntegerConsumer =
                new DBCellValueConsumerFactory<>(Integer.class, JDBCType.NUMERIC, (ps, colIdx, v) -> {
                    ps.setInt(colIdx, v);
                });

        final ConsumerRegistry<SQLType, OracleDestination> consumerRegistry =
                MappingFramework.forDestinationType(OracleDestination.class);

        consumerRegistry.setParent(DBDestination.class);

        consumerRegistry.unregisterAllConsumers().register(numericIntegerConsumer).register(numericLongConsumer)
            .register(numericDoubleConsumer);
    }

    private static void registerProducers() {
        final DBCellValueProducerFactory<Double, OracleDestination, OracleSource> doubleNumericProducer =
                new DBCellValueProducerFactory<>(JDBCType.NUMERIC, Double.class, (rs, columnIndex) -> {
                    final BigDecimal value = rs.getBigDecimal(columnIndex);
                    return value == null ? null : value.doubleValue();
                });
        final DBCellValueProducerFactory<Long, OracleDestination, OracleSource> longNumericProducer =
            new DBCellValueProducerFactory<>(JDBCType.NUMERIC, Long.class, (rs, columnIndex) -> {
                final long value = rs.getLong(columnIndex);
                return rs.wasNull() ? null : value;
            });
        final DBCellValueProducerFactory<Integer, OracleDestination, OracleSource> integerNumericProducer =
                new DBCellValueProducerFactory<>(JDBCType.NUMERIC, Integer.class, (rs, columnIndex) -> {
                    final int value = rs.getInt(columnIndex);
                    return rs.wasNull() ? null : value;
                });

        // Register the specific producers
        final ProducerRegistry<SQLType, OracleSource> producerRegistry =
                MappingFramework.forSourceType(OracleSource.class);

        producerRegistry.setParent(DBSource.class);

        producerRegistry.unregisterAllProducers().register(integerNumericProducer).register(longNumericProducer)
            .register(doubleNumericProducer);
    }

    /**
     * Registers the mappings from Java types to database types.
     */
    private static void registerTypeMappings() {
        registerConsumers();
        registerProducers();
    }

    /**
     * Registers the operators for database Row Filter component.
     */
    private static void registerRowFilterOperators() {
        // Functions
        final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(Oracle.DB_TYPE);

        final DBOperatorFunction unaryFunction = new OracleDBOperatorUnaryFunction();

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
            OperatorValue.<DBOperatorFunction> builder(new OracleDBOperatorFunctionBetween()).build());

        /* TODO: AP-10402: Support "IN" operation in DB Row Filter node
        // IN
        operatorRegistry.addDateTimeOperator(DBOperators.IN,
            OperatorValue.<DBOperatorFunction> builder(new OracleDBOperatorFunctionIn()).build());*/
    }

    private static void setInstance(final OraclePlugin instance) {
        plugin = instance;
    }

    /**
     * Constructs a {@link OraclePlugin} object.
     */
    public OraclePlugin() {
        setInstance(this);
    }

    @Override
    public void start(final BundleContext context) throws Exception {
        registerTypeMappings();
//        registerRowFilterOperators();
    }

    @Override
    public void stop(final BundleContext context) throws Exception {
        plugin = null;
        // This plug-in does not extend AbstractUIPlugin, thus the preferences need to be explicitly saved.
        try {
            InstanceScope.INSTANCE.getNode(getBundle().getSymbolicName()).flush();
        } catch (final BackingStoreException exception) {
            // The message is inspired by the built-in Eclipse message.
            LOGGER.error("Problems saving the Oracle plug-in preferences.", exception);
        } finally {
            super.stop(context);
        }
    }
}
