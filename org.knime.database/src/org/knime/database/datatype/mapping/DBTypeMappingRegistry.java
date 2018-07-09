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
 *   Jun 12, 2018 (Noemi_Balassa): created
 */
package org.knime.database.datatype.mapping;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.knime.core.data.DataType;
import org.knime.core.data.convert.ConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterRegistry;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.data.convert.map.CellValueProducerFactory;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;

/**
 * Database type mapping registry.
 *
 * @author Noemi Balassa
 */
public final class DBTypeMappingRegistry extends DataTypeMappingRegistry<SQLType, DBSource, DBDestination> {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBTypeMappingRegistry.class);

    private static final DBTypeMappingRegistry INSTANCE = new DBTypeMappingRegistry();

    /**
     * Gets the singleton {@link DBTypeMappingRegistry} instance.
     *
     * @return the only {@link DBTypeMappingRegistry} instance.
     */
    public static DBTypeMappingRegistry getInstance() {
        return INSTANCE;
    }

    private static void addConsumptionPath(final ConsumerRegistry<SQLType, DBDestination> consumerRegistry,
        final Map<Pair<DataType, SQLType>, ConsumptionPath> defaultConsumptionPaths, final DataType knimeType,
        final JDBCType jdbcType) {
        selectPath(consumerRegistry, knimeType, jdbcType).ifPresent(
            consumptionPath -> defaultConsumptionPaths.put(new Pair<>(knimeType, jdbcType), consumptionPath));
    }

    private static void addProductionPath(final ProducerRegistry<SQLType, DBSource> producerRegistry,
        final Map<Pair<SQLType, DataType>, ProductionPath> defaultProductionPaths, final JDBCType jdbcType,
        final DataType knimeType) {
        selectPath(producerRegistry, jdbcType, knimeType)
            .ifPresent(productionPath -> defaultProductionPaths.put(new Pair<>(jdbcType, knimeType), productionPath));
    }

    private static <X> Optional<ConsumptionPath> selectPath(final ConsumerRegistry<X, ?> consumerRegistry,
        final DataType knimeType, final X externalType) {
        final Collection<ConsumptionPath> consumptionPaths = consumerRegistry.getAvailableConsumptionPaths(knimeType);
        if (consumptionPaths.isEmpty()) {
            LOGGER.error("No consumption path is available for external type: " + knimeType);
        } else {
            for (final ConsumptionPath consumptionPath : consumptionPaths) {
                if (consumptionPath.m_consumerFactory.getDestinationType().equals(externalType)) {
                    return Optional.of(consumptionPath);
                }
            }
        }
        LOGGER.error("Default consumption path is not available: " + knimeType + " -> " + externalType);
        return Optional.empty();
    }

    private static <X> Optional<ProductionPath> selectPath(final ProducerRegistry<X, ?> producerRegistry,
        final X externalType, final DataType knimeType) {
        final Collection<ProductionPath> productionPaths = producerRegistry.getAvailableProductionPaths(externalType);
        if (productionPaths.isEmpty()) {
            LOGGER.error("No production path is available for external type: " + externalType);
        } else {
            for (final ProductionPath productionPath : productionPaths) {
                if (productionPath.m_converterFactory.getDestinationType().equals(knimeType)) {
                    return Optional.of(productionPath);
                }
            }
        }
        LOGGER.error("Default production path is not available: " + externalType + " -> " + knimeType);
        return Optional.empty();
    }

    private final Collection<CellValueConsumerFactory<DBDestination, ?, SQLType, ?>> m_consumerFactories;

    private final ConsumerRegistry<SQLType, DBDestination> m_consumerRegistry;

    private final Collection<JavaToDataCellConverterFactory<?>> m_converterFactories;

    private final Map<Pair<DataType, SQLType>, ConsumptionPath> m_defaultConsumptionPaths;

    private final Map<Pair<SQLType, DataType>, ProductionPath> m_defaultProductionPaths;

    private final Collection<SQLType> m_externalSourceTypes;

    private final ProducerRegistry<SQLType, DBSource> m_producerRegistry;

    private volatile Collection<DataType> m_knimeDestinationTypes;

    private final DataTypeMappingConfiguration<SQLType> m_extendedDefaultExternalToKnimeMappingConfiguration;

    private DBTypeMappingRegistry() {
        final ConsumerRegistry<SQLType, DBDestination> consumerRegistry =
            MappingFramework.forDestinationType(DBDestination.class);
        m_consumerRegistry = consumerRegistry;
        final ProducerRegistry<SQLType, DBSource> producerRegistry = MappingFramework.forSourceType(DBSource.class);
        m_producerRegistry = producerRegistry;
        // External source types
        m_externalSourceTypes = producerRegistry.getAllSourceTypes();
        // KNIME source types are lazily prepared. See getKnimeSourceTypes()
        // External destination type consumer factories
        m_consumerFactories = Collections.unmodifiableCollection(consumerRegistry.getAllConverterFactories());
        // KNIME destination type converter factories
        final JavaToDataCellConverterRegistry javaToKnimeTypeConverterRegistry =
            JavaToDataCellConverterRegistry.getInstance();
        m_converterFactories = Collections.unmodifiableCollection(
            producerRegistry.getAllConverterFactories().stream().map(CellValueProducerFactory::getDestinationType)
                .map(javaToKnimeTypeConverterRegistry::getFactoriesForSourceType).flatMap(Collection::stream)
                .collect(Collectors.toCollection(LinkedHashSet::new)));

        // Default consumption paths
        final Map<Pair<DataType, SQLType>, ConsumptionPath> defaultConsumptionPaths = new LinkedHashMap<>();
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, StringCell.TYPE, JDBCType.VARCHAR);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, BooleanCell.TYPE, JDBCType.BOOLEAN);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, IntCell.TYPE, JDBCType.INTEGER);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, LongCell.TYPE, JDBCType.BIGINT);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, DoubleCell.TYPE, JDBCType.DOUBLE);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, LocalDateCellFactory.TYPE, JDBCType.DATE);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, LocalTimeCellFactory.TYPE, JDBCType.TIME);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, LocalDateTimeCellFactory.TYPE,
            JDBCType.TIMESTAMP);
        m_defaultConsumptionPaths = Collections.unmodifiableMap(defaultConsumptionPaths);

        // Default production paths
        final Map<Pair<SQLType, DataType>, ProductionPath> defaultProductionPaths = new LinkedHashMap<>();
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.VARCHAR, StringCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.BOOLEAN, BooleanCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.BIT, BooleanCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.INTEGER, IntCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.DOUBLE, DoubleCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.NUMERIC, DoubleCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.BIGINT, LongCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.DECIMAL, DoubleCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.DATE, LocalDateCellFactory.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.TIME, LocalTimeCellFactory.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.TIMESTAMP, LocalDateTimeCellFactory.TYPE);
        m_defaultProductionPaths = Collections.unmodifiableMap(defaultProductionPaths);

        // Extended default external-to-KNIME mapping configuration
        final DataTypeMappingConfiguration<SQLType> configuration =
            createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        m_defaultProductionPaths.values().forEach(configuration::addRule);
        final DataType stringDataType = StringCell.TYPE;
        for (final SQLType sqlType : JDBCType.values()) {
            selectPath(producerRegistry, sqlType, stringDataType).ifPresent(configuration::addRule);
        }
        m_extendedDefaultExternalToKnimeMappingConfiguration = configuration;
    }

    @Override
    public ConsumerRegistry<SQLType, DBDestination> getConsumerRegistry() {
        return m_consumerRegistry;
    }

    /**
     * Gets the available KNIME to external type consumption paths for a KNIME type.
     *
     * @param knimeType the KNIME type to get the available consumption paths for.
     * @return the available consumption paths.
     */
    public Collection<ConsumptionPath> getAvailableConsumptionPathsFor(final DataType knimeType) {
        final List<ConsumptionPath> consumptionPaths = m_consumerRegistry.getAvailableConsumptionPaths(knimeType);
        final Set<ConsumptionPath> uniqueConsumptionPaths = new LinkedHashSet<>(consumptionPaths);
        return Collections.unmodifiableCollection(uniqueConsumptionPaths);
    }

    /**
     * Gets the available external to KNIME type production paths for an SQL type.
     *
     * @param externalType the SQL type to get the available production paths for.
     * @return the available production paths.
     */
    public Collection<ProductionPath> getAvailableProductionPathsFor(final SQLType externalType) {
        final List<ProductionPath> productionPaths = m_producerRegistry.getAvailableProductionPaths(externalType);
        final Set<ProductionPath> uniqueProductionPaths = new LinkedHashSet<>(productionPaths);
        return Collections.unmodifiableCollection(uniqueProductionPaths);
    }

    /**
     * Gets the available external type mappings for unknown table columns.
     *
     * @return the available external type mappings.
     */
    public Collection<? extends ConverterFactory<Class<?>, SQLType>> getAvailableExternalMappings() {
        return m_consumerFactories;
    }

    /**
     * Gets the available KNIME type mappings for unknown table columns.
     *
     * @return the available KNIME type mappings.
     */
    public Collection<? extends ConverterFactory<Class<?>, DataType>> getAvailableKnimeMappings() {
        return m_converterFactories;
    }

    /**
     * Gets the default consumption paths.
     *
     * @return a collection of the default consumption paths.
     */
    public Map<Pair<DataType, SQLType>, ConsumptionPath> getDefaultConsumptionPaths() {
        return m_defaultConsumptionPaths;
    }

    /**
     * Gets the default production paths.
     *
     * @return a collection of the default production paths.
     */
    public Map<Pair<SQLType, DataType>, ProductionPath> getDefaultProductionPaths() {
        return m_defaultProductionPaths;
    }

    /**
     * Gets a {@link DataTypeMappingConfiguration} with the default, the external-*-string mappings between database and
     * KNIME types.
     * <p>
     * The returned configuration is not to be changed.
     * </p>
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<SQLType> getExtendedDefaultExternalToKnimeMappingConfiguration() {
        return m_extendedDefaultExternalToKnimeMappingConfiguration;
    }

    /**
     * Gets the available external types to map from.
     *
     * @return the source external types.
     */
    public Collection<SQLType> getExternalSourceTypes() {
        return m_externalSourceTypes;
    }

    /**
     * Gets the available KNIME types to map from.
     *
     * @return the source KNIME types.
     */
    public Collection<DataType> getKnimeSourceTypes() {
        // m_consumerRegistry.getAllSourceTypes() returns Collection<Class<?>>
        // Lazily initialize the collection of the production destination types
        // and return that in the hopes the mappings are symmetrical.
        Collection<DataType> knimeDestinationTypes = m_knimeDestinationTypes;
        if (knimeDestinationTypes == null) {
            synchronized (this) {
                knimeDestinationTypes = m_knimeDestinationTypes;
                if (knimeDestinationTypes == null) {
                    final Set<DataType> uniqueKnimeDestinationTypes = new HashSet<>();
                    m_externalSourceTypes.stream().map(this::getAvailableProductionPathsFor).flatMap(Collection::stream)
                        .map(productionPath -> productionPath.m_converterFactory)
                        .map(ConverterFactory::getDestinationType).forEach(uniqueKnimeDestinationTypes::add);
                    final List<DataType> destinationTypes = new ArrayList<>(uniqueKnimeDestinationTypes);
                    Collections.sort(destinationTypes, Comparator.comparing(DataType::getName));
                    knimeDestinationTypes = Collections.unmodifiableCollection(destinationTypes);
                    m_knimeDestinationTypes = knimeDestinationTypes;
                }
            }
        }
        return knimeDestinationTypes;
    }

    @Override
    public ProducerRegistry<SQLType, DBSource> getProducerRegistry() {
        return m_producerRegistry;
    }

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the default mappings between database and KNIME types.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<SQLType> newDefaultExternalToKnimeMappingConfiguration() {
        final DataTypeMappingConfiguration<SQLType> configuration =
            createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        m_defaultProductionPaths.values().forEach(configuration::addRule);
        return configuration;
    }

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the default mappings between KNIME and database types.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<SQLType> newDefaultKnimeToExternalMappingConfiguration() {
        final DataTypeMappingConfiguration<SQLType> configuration =
            createMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        for (final Map.Entry<Pair<DataType, SQLType>, ConsumptionPath> entry : m_defaultConsumptionPaths.entrySet()) {
            configuration.addRule(entry.getKey().getFirst(), entry.getValue());
        }
        return configuration;
    }

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the specified mappings between database and KNIME types.
     *
     * @param mappings the external to KNIME type mappings to add to the configuration.
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    @SafeVarargs
    public final DataTypeMappingConfiguration<SQLType>
        newExternalToKnimeMappingConfiguration(final Pair<SQLType, DataType>... mappings) {
        final ProducerRegistry<SQLType, DBSource> producerRegistry = m_producerRegistry;
        final DataTypeMappingConfiguration<SQLType> configuration =
            createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        for (final Pair<SQLType, DataType> mapping : mappings) {
            final SQLType externalType = mapping.getFirst();
            final DataType knimeType = mapping.getSecond();
            selectPath(producerRegistry, externalType, knimeType).ifPresent(configuration::addRule);
        }
        return configuration;
    }
}
