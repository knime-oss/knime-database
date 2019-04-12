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

package org.knime.datatype.mapping;

import static java.util.Objects.requireNonNull;

import java.util.Collection;

import org.knime.core.data.DataType;
import org.knime.core.data.convert.ConverterFactory;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.Destination;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.convert.map.Source;

/**
 * Data type mapping service interface.
 *
 * @param <X> the type whose instances describe the external data types.
 * @param <S> the type that represents the external source.
 * @param <D> the type that represents the external destination.
 * @author Noemi Balassa
 */
public interface DataTypeMappingService<X, S extends Source<X>, D extends Destination<X>> {

    /**
     * Converts an instance of the type whose instances describe the external data types into a string that can be
     * converted back by {@link #convertStringToExternalType(String)}.
     *
     * @param externalType the object to convert to a string.
     * @return a string.
     */
    String convertExternalTypeToString(X externalType);

    /**
     * Converts the argument string into an instance of the type whose instances describe the external data types.
     *
     * @param string the string to convert into an object.
     * @return an object that describes an external data type.
     */
    X convertStringToExternalType(String string);

    /**
     * Creates a new {@link DataTypeMappingConfiguration} with the default mappings of the database.
     *
     * @param direction the direction of the data type mapping.
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    default DataTypeMappingConfiguration<X>
        createDefaultMappingConfiguration(final DataTypeMappingDirection direction) {
        requireNonNull(direction, "direction");
        final DataTypeMappingConfiguration<X> configuration;
        switch (direction) {
            case EXTERNAL_TO_KNIME:
                configuration = newDefaultExternalToKnimeMappingConfiguration();
                break;
            case KNIME_TO_EXTERNAL:
                configuration = newDefaultKnimeToExternalMappingConfiguration();
                break;
            default:
                throw new IllegalArgumentException("Unknown direction: " + direction.name());
        }
        return configuration;
    }

    /**
     * Creates a new, empty {@link DataTypeMappingConfiguration}.
     *
     * @param direction the direction of the data type mapping.
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    DataTypeMappingConfiguration<X> createMappingConfiguration(DataTypeMappingDirection direction);

    /**
     * Gets the consumer registry of the external destination type from the mapping framework.
     *
     * @return a {@link ConsumerRegistry} object.
     */
    ConsumerRegistry<X, D> getConsumerRegistry();

    /**
     * Gets the available KNIME to external type consumption paths for a KNIME type.
     *
     * @param knimeType the KNIME type to get the available consumption paths for.
     * @return the available consumption paths.
     */
    Collection<ConsumptionPath> getConsumptionPathsFor(DataType knimeType);

    /**
     * Gets the available external type mappings for table columns with unknown type.
     *
     * @return the available external type mappings.
     */
    Collection<ConverterFactory<Class<?>, X>> getExternalMappings();

    /**
     * Gets the available external types to map from.
     *
     * @return the source external types.
     */
    Collection<X> getExternalSourceTypes();

    /**
     * Gets the available KNIME type mappings for table columns with unknown type.
     *
     * @return the available KNIME type mappings.
     */
    Collection<ConverterFactory<Class<?>, DataType>> getKnimeMappings();

    /**
     * Gets the available KNIME types to map from.
     *
     * @return the source KNIME types.
     */
    Collection<DataType> getKnimeSourceTypes();

    /**
     * Gets the producer registry of the external source from the type mapping framework.
     *
     * @return a {@link ProducerRegistry} object.
     */
    ProducerRegistry<X, S> getProducerRegistry();

    /**
     * Gets the available external to KNIME type production paths for an external type.
     *
     * @param externalType the external type to get the available production paths for.
     * @return the available production paths.
     */
    Collection<ProductionPath> getProductionPathsFor(X externalType);

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the default mappings between the external and KNIME types.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    DataTypeMappingConfiguration<X> newDefaultExternalToKnimeMappingConfiguration();

    /**
     * Creates a {@link DataTypeMappingConfiguration} with the default mappings between the KNIME and external types.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    DataTypeMappingConfiguration<X> newDefaultKnimeToExternalMappingConfiguration();

}
