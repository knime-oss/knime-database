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
 *   Jul 17, 2018 (Noemi_Balassa): created
 */
package org.knime.datatype.mapping;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.knime.core.data.DataType;
import org.knime.core.data.convert.ConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.Destination;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.convert.map.Source;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;

/**
 * Abstract data type mapping registry.
 * <p>
 * Concrete subclasses are encouraged to follow this pattern:
 * </p>
 *
 * <pre>
 * public final class MyDataTypeMappingRegistry extends DataTypeMappingRegistry&lt;MyType, MySource, MyDestination&gt; {
 *     private static final MyDataTypeMappingRegistry INSTANCE = new MyDataTypeMappingRegistry();
 *
 *     public static MyDataTypeMappingRegistry getInstance() {
 *         return INSTANCE;
 *     }
 *
 *     private MyDataTypeMappingRegistry() {...}
 * }
 * </pre>
 *
 * @param <X> the type whose instances describe the external data types.
 * @param <S> the type that represents the external source.
 * @param <D> the type that represents the external destination.
 * @author Noemi Balassa
 */
public abstract class DataTypeMappingRegistry<X, S extends Source<X>, D extends Destination<X>> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DataTypeMappingRegistry.class);

    private ConsumerRegistry<X, D> m_consumerRegistry;

    private ProducerRegistry<X, S> m_producerRegistry;

    private Collection<CellValueConsumerFactory<D, ?, X, ?>> m_consumerFactories;

    /**
     * Sets the consumer registry.
     *
     * @param consumerRegistry the consumerRegistry to set
     */
    protected void setConsumerRegistry(final ConsumerRegistry<X, D> consumerRegistry) {
        m_consumerRegistry = consumerRegistry;
    }

    /**
     * Sets the producer registry.
     *
     * @param producerRegistry the producerRegistry to set
     */
    protected void setProducerRegistry(final ProducerRegistry<X, S> producerRegistry) {
        m_producerRegistry = producerRegistry;
    }

    /**
     * Sets the consumer factories.
     *
     * @param consumerFactories the consumerFactories to set
     */
    protected void setConsumerFactories(final Collection<CellValueConsumerFactory<D, ?, X, ?>> consumerFactories) {
        m_consumerFactories = consumerFactories;
    }

    /**
     * Sets the converter Factories.
     *
     * @param converterFactories the converterFactories to set
     */
    protected void setConverterFactories(final Collection<JavaToDataCellConverterFactory<?>> converterFactories) {
        m_converterFactories = converterFactories;
    }

    /**
     * Sets the default consumptions paths.
     *
     * @param defaultConsumptionPaths the defaultConsumptionPaths to set
     */
    protected void setDefaultConsumptionPaths(final Map<Pair<DataType, X>, ConsumptionPath> defaultConsumptionPaths) {
        m_defaultConsumptionPaths = defaultConsumptionPaths;
    }

    /**
     * Sets the default production Paths.
     *
     * @param defaultProductionPaths the defaultProductionPaths to set
     */
    protected void setDefaultProductionPaths(final Map<Pair<X, DataType>, ProductionPath> defaultProductionPaths) {
        m_defaultProductionPaths = defaultProductionPaths;
    }

    /**
     * Sets the external source types.
     *
     * @param externalSourceTypes the externalSourceTypes to set
     */
    protected void setExternalSourceTypes(final Collection<X> externalSourceTypes) {
        m_externalSourceTypes = externalSourceTypes;
    }

    /**
     * Sets the KNIME destination types.
     *
     * @param knimeDestinationTypes the knimeDestinationTypes to set
     */
    protected void setKnimeDestinationTypes(final Collection<DataType> knimeDestinationTypes) {
        m_knimeDestinationTypes = knimeDestinationTypes;
    }

    private Collection<JavaToDataCellConverterFactory<?>> m_converterFactories;

    private Map<Pair<DataType, X>, ConsumptionPath> m_defaultConsumptionPaths;

    private Map<Pair<X, DataType>, ProductionPath> m_defaultProductionPaths;

    private Collection<X> m_externalSourceTypes;

    private volatile Collection<DataType> m_knimeDestinationTypes;

    /**
     * Creates a new, empty {@link DataTypeMappingConfiguration}.
     *
     * @param direction the direction of the data type mapping.
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<X> createMappingConfiguration(final DataTypeMappingDirection direction) {
        return new DataTypeMappingConfiguration<>(this, direction);
    }

    /**
     * Gets the consumer registry of the external destination type from the mapping framework.
     *
     * @return a {@link ConsumerRegistry} object.
     */
    public ConsumerRegistry<X, D> getConsumerRegistry() {
        return m_consumerRegistry;
    }

    /**
     * Gets the available KNIME to external type consumption paths for a KNIME type.
     *
     * @param knimeType the KNIME type to get the available consumption paths for.
     * @return the available consumption paths.
     */
    public Collection<ConsumptionPath> getConsumptionPathsFor(final DataType knimeType) {
        final List<ConsumptionPath> consumptionPaths = m_consumerRegistry.getAvailableConsumptionPaths(knimeType);
        final Set<Pair<Class<?>, Object>> pairs = new HashSet<>();
        final Set<ConsumptionPath> uniqueConsumptionPaths =  consumptionPaths.stream().filter(p -> {
                final Pair<Class<?>, Object> pair = new Pair<>(p.getConverterFactory().getDestinationType(),
                    p.getConsumerFactory().getDestinationType());
                return !pairs.add(pair);
            }).collect(Collectors.toSet());
        return Collections.unmodifiableCollection(uniqueConsumptionPaths);
    }

    /**
     * Gets the available external type mappings for table columns with unknown type.
     *
     * @return the available external type mappings.
     */
    public Collection<ConverterFactory<Class<?>, X>> getExternalMappings() {
        return Collections.unmodifiableCollection(m_consumerFactories);
    }

    /**
     * Gets the available external types to map from.
     *
     * @return the source external types.
     */
    public Collection<X> getExternalSourceTypes() {
        return Collections.unmodifiableCollection(m_externalSourceTypes);
    }

    /**
     * Gets the available KNIME type mappings for table columns with unknown type.
     *
     * @return the available KNIME type mappings.
     */
    public Collection<ConverterFactory<Class<?>, DataType>> getKnimeMappings() {
        return Collections.unmodifiableCollection(m_converterFactories);
    }

    /**
     * Gets the available KNIME types to map from.
     *
     * @return the source KNIME types.
     */
    public Collection<DataType> getKnimeSourceTypes() {
        Collection<DataType> knimeDestinationTypes = m_knimeDestinationTypes;
        if (knimeDestinationTypes == null) {
            synchronized (this) {
                knimeDestinationTypes = m_knimeDestinationTypes;
                if (knimeDestinationTypes == null) {
                    final Set<DataType> uniqueKnimeDestinationTypes = new HashSet<>();
                    m_externalSourceTypes.stream().map(this::getProductionPathsFor).flatMap(Collection::stream)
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

    /**
     * Gets the producer registry of the external source from the type mapping framework.
     *
     * @return a {@link ProducerRegistry} object.
     */
    public ProducerRegistry<X, S> getProducerRegistry() {
        return m_producerRegistry;
    }

    /**
     * Gets the available external to KNIME type production paths for an external type.
     *
     * @param externalType the external type to get the available production paths for.
     * @return the available production paths.
     */
    public Collection<ProductionPath> getProductionPathsFor(final X externalType) {
        final List<ProductionPath> productionPaths = m_producerRegistry.getAvailableProductionPaths(externalType);
        final Set<Pair<Class<?>, Object>> pairs = new HashSet<>();
        final Set<ProductionPath> uniqueProductionPaths =  productionPaths.stream().filter(p -> {
                final Pair<Class<?>, Object> pair = new Pair<>(p.getConverterFactory().getSourceType(),
                    p.getProducerFactory().getSourceType());
                return !pairs.add(pair);
            }).collect(Collectors.toSet());
        return Collections.unmodifiableCollection(uniqueProductionPaths);
    }

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the default mappings between the external and KNIME types.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<X> newDefaultExternalToKnimeMappingConfiguration() {
        final DataTypeMappingConfiguration<X> configuration =
            createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        m_defaultProductionPaths.values().forEach(configuration::addRule);
        return configuration;
    }

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the default mappings between the KNIME and external types.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<X> newDefaultKnimeToExternalMappingConfiguration() {
        final DataTypeMappingConfiguration<X> configuration = createMappingConfiguration(

            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        for (final Map.Entry<Pair<DataType, X>, ConsumptionPath> entry : m_defaultConsumptionPaths.entrySet()) {
            configuration.addRule(entry.getKey().getFirst(), entry.getValue());
        }
        return configuration;
    }

    /**
     * Finds a consumption path in a registry from a KNIME type to an external type.
     *
     * @param consumerRegistry the registry to find the consumption path in.
     * @param knimeType the KNIME data type the found path is to consume.
     * @param externalType the external type the found is to write.
     * @return the found consumption path or {@linkplain Optional#empty() empty}.
     */
    protected Optional<ConsumptionPath> findPath(final ConsumerRegistry<X, ?> consumerRegistry,
        final DataType knimeType, final X externalType) {
        final Collection<ConsumptionPath> consumptionPaths = consumerRegistry.getAvailableConsumptionPaths(knimeType);
        if (consumptionPaths.isEmpty()) {
            return Optional.empty();
        } else {
            for (final ConsumptionPath consumptionPath : consumptionPaths) {
                if (consumptionPath.m_consumerFactory.getDestinationType().equals(externalType)) {
                    return Optional.of(consumptionPath);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Finds a production path in a registry from an external type to a KNIME type.
     *
     * @param producerRegistry the registry to find the production path in.
     * @param externalType the external type the found is to read.
     * @param knimeType the KNIME data type the found path is to produce.
     * @return the found production path or {@linkplain Optional#empty() empty}.
     */
    protected Optional<ProductionPath> findPath(final ProducerRegistry<X, ?> producerRegistry, final X externalType,
        final DataType knimeType) {
        final Collection<ProductionPath> productionPaths = producerRegistry.getAvailableProductionPaths(externalType);
        if (productionPaths.isEmpty()) {
            return Optional.empty();
        } else {
            for (final ProductionPath productionPath : productionPaths) {
                if (productionPath.m_converterFactory.getDestinationType().equals(knimeType)) {
                    return Optional.of(productionPath);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Tries to find a consumption path for the KNIME type and the external type and adds the path to the given map.
     *
     * @param consumerRegistry the consumerRegistry
     * @param defaultConsumptionPaths the map to add the path to
     * @param knimeType the KNIME type to search for
     * @param externalType the external type to search for
     */
    protected void addConsumptionPath(final ConsumerRegistry<X, D> consumerRegistry,
        final Map<Pair<DataType, X>, ConsumptionPath> defaultConsumptionPaths, final DataType knimeType,
        final X externalType) {
        final Optional<ConsumptionPath> path = findPath(consumerRegistry, knimeType, externalType);
        if (path.isPresent()) {
            defaultConsumptionPaths.put(new Pair<>(knimeType, externalType), path.get());
        } else {
            LOGGER.error("Default consumption path is not available: " + knimeType + " -> " + externalType);
        }
    }

    /**
     * Tries to find a production path for the KNIME type and the external type and adds the path to the given map.
     *
     * @param producerRegistry the producerRegistry
     * @param defaultProductionPaths the map to add the path to
     * @param knimeType the KNIME type to search for
     * @param externalType the external type to search for
     */
    protected void addProductionPath(final ProducerRegistry<X, S> producerRegistry,
        final Map<Pair<X, DataType>, ProductionPath> defaultProductionPaths, final X externalType,
        final DataType knimeType) {
        final Optional<ProductionPath> path = findPath(producerRegistry, externalType, knimeType);
        if (path.isPresent()) {
            defaultProductionPaths.put(new Pair<>(externalType, knimeType), path.get());
        } else {
            LOGGER.error("Default production path is not available: " + externalType + " -> " + knimeType);
        }
    }
}
