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

import java.util.Collection;
import java.util.Optional;

import org.knime.core.data.DataType;
import org.knime.core.data.convert.ConverterFactory;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.Destination;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.convert.map.Source;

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
    /**
     * Creates a new, empty {@link DataTypeMappingConfiguration}.
     *
     * @param direction the direction of the data type mapping.
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<X> createMappingConfiguration(final DataTypeMappingDirection direction) {
        return new DataTypeMappingConfiguration<>(this, direction);
    }

    // TODO (AP-10101): These getters have no fields to allow returning different values.
    // The need for that will be determined by the extension point implementation.
    // A parameter may also be needed for choosing the result.

    /**
     * Gets the consumer registry of the external destination type from the mapping framework.
     *
     * @return a {@link ConsumerRegistry} object.
     */
    public abstract ConsumerRegistry<X, D> getConsumerRegistry();

    /**
     * Gets the available KNIME to external type consumption paths for a KNIME type.
     *
     * @param knimeType the KNIME type to get the available consumption paths for.
     * @return the available consumption paths.
     */
    public abstract Collection<ConsumptionPath> getConsumptionPathsFor(DataType knimeType);

    /**
     * Gets the available external type mappings for table columns with unknown type.
     *
     * @return the available external type mappings.
     */
    public abstract Collection<? extends ConverterFactory<Class<?>, X>> getExternalMappings();

    /**
     * Gets the available external types to map from.
     *
     * @return the source external types.
     */
    public abstract Collection<X> getExternalSourceTypes();

    /**
     * Gets the available KNIME type mappings for table columns with unknown type.
     *
     * @return the available KNIME type mappings.
     */
    public abstract Collection<? extends ConverterFactory<Class<?>, DataType>> getKnimeMappings();

    /**
     * Gets the available KNIME types to map from.
     *
     * @return the source KNIME types.
     */
    public abstract Collection<DataType> getKnimeSourceTypes();

    /**
     * Gets the producer registry of the external source from the type mapping framework.
     *
     * @return a {@link ProducerRegistry} object.
     */
    public abstract ProducerRegistry<X, S> getProducerRegistry();

    /**
     * Gets the available external to KNIME type production paths for an external type.
     *
     * @param externalType the external type to get the available production paths for.
     * @return the available production paths.
     */
    public abstract Collection<ProductionPath> getProductionPathsFor(X externalType);

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the default mappings between the external and KNIME types.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public abstract DataTypeMappingConfiguration<X> newDefaultExternalToKnimeMappingConfiguration();

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the default mappings between the KNIME and external types.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public abstract DataTypeMappingConfiguration<X> newDefaultKnimeToExternalMappingConfiguration();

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
    protected Optional<ProductionPath> findPath(final ProducerRegistry<X, ?> producerRegistry,
        final X externalType, final DataType knimeType) {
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

}
