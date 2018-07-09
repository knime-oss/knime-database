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
package org.knime.database.datatype.mapping;

import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.Destination;
import org.knime.core.data.convert.map.ProducerRegistry;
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

    // TODO (AP-9742): These getters have no fields to allow returning different values.
    // The need for that will be determined by the extension point implementation.
    // A parameter may also be needed for choosing the result.

    /**
     * Gets the consumer registry of the database destination type from the mapping framework.
     *
     * @return a {@link ConsumerRegistry} object.
     */
    public abstract ConsumerRegistry<X, D> getConsumerRegistry();

    /**
     * Gets the producer registry of the database source from the type mapping framework.
     *
     * @return a {@link ProducerRegistry} object.
     */
    public abstract ProducerRegistry<X, S> getProducerRegistry();
}
