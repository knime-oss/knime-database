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

package org.knime.database.attribute;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.stream.Collectors;

import org.knime.database.util.DerivableProperties;

/**
 * Storage for overridden {@link Attribute} values.
 *
 * @author Noemi Balassa
 */
public class AttributeValueRepository implements Serializable {
    /**
     * Builder for constructing {@link AttributeValueRepository} objects.
     *
     * @author Noemi Balassa
     */
    public static class Builder {
        private final List<AttributeCollection> m_attributeCollections = new ArrayList<>();

        private final List<Map<String, ? extends Serializable>> m_mappings = new ArrayList<>();

        /**
         * Constructs a {@link Builder}.
         */
        Builder() {
            // Controls visibility.
        }

        /**
         * Builds an {@link AttributeValueRepository}.
         *
         * @return an {@link AttributeValueRepository} with the contents of this builder.
         */
        public AttributeValueRepository build() {
            return new AttributeValueRepository(this);
        }

        /**
         * Adds a {@linkplain AttributeCollection collection of attribute definitions} to this
         * {@link AttributeValueRepository.Builder}. Values for {@link Attribute} objects with
         * {@linkplain Attribute#getId() IDs} not in any of the added collections will not be retrievable.
         *
         * @param attributeCollection the {@linkplain AttributeCollection collection of attribute definitions} to add.
         * @return this object.
         */
        public Builder withAttributeCollection(final AttributeCollection attributeCollection) {
            if (attributeCollection != null) {
                m_attributeCollections.add(attributeCollection);
            }
            return this;
        }

        /**
         * Adds at least two {@linkplain AttributeCollection collections of attribute definitions} to this
         * {@link AttributeValueRepository.Builder}. Values for {@link Attribute} objects with
         * {@linkplain Attribute#getId() IDs} not in any of the added collections will not be retrievable.
         *
         * @param firstAttributeCollection the 1<sup>st</sup> {@linkplain AttributeCollection collections of attribute
         *            definitions} to add.
         * @param secondAttributeCollection the 2<sup>nd</sup> {@linkplain AttributeCollection collections of attribute
         *            definitions} to add.
         * @param attributeCollections additional {@linkplain AttributeCollection collections of attribute definitions}
         *            to add.
         * @return this object.
         */
        public Builder withAttributeCollections(final AttributeCollection firstAttributeCollection,
            final AttributeCollection secondAttributeCollection, final AttributeCollection... attributeCollections) {
            withAttributeCollection(firstAttributeCollection);
            withAttributeCollection(secondAttributeCollection);
            for (final AttributeCollection attributeCollection : attributeCollections) {
                withAttributeCollection(attributeCollection);
            }
            return this;
        }

        /**
         * Adds mappings to this {@link AttributeValueRepository.Builder}.
         *
         * @param mappings all the attribute value mappings to work with. If multiple mappings contain the same key then
         *            the last encountered value will be ultimately assigned.
         * @return this object.
         */
        @SafeVarargs
        public final Builder withMappings(final Map<String, ? extends Serializable>... mappings) {
            for (final Map<String, ? extends Serializable> mapping : mappings) {
                if (mapping != null && !mapping.isEmpty()) {
                    m_mappings.add(mapping);
                }
            }
            return this;
        }

        /**
         * Gets the collections of {@linkplain AttributeCollection attribute definitions} this {@link Builder} currently
         * contains.
         *
         * @return a {@link List} of {@link AttributeCollection} objects.
         */
        List<AttributeCollection> getAttributeCollections() {
            return m_attributeCollections;
        }

        /**
         * Gets the <em>raw</em> attribute value mapping of this {@link Builder}.
         *
         * @return a {@link Map} that contains the values assigned to {@link String} IDs.
         */
        List<Map<String, ? extends Serializable>> getMappings() {
            return m_mappings;
        }
    }

    private static final long serialVersionUID = 9184588356251212681L;

    private static final int EXPECTED_AVERAGE_MAPPING_SIZE = 4;

    /**
     * Gets a {@linkplain Builder builder} object.
     *
     * @return a {@link Builder} instance.
     */
    public static Builder builder() {
        return new Builder();
    }

    private static Serializable mergeValues(final Serializable oldValue, final Serializable newValue) {
        if (newValue instanceof DerivableProperties) {
            final DerivableProperties oldProperties;
            if (oldValue instanceof DerivableProperties) {
                oldProperties = (DerivableProperties)oldValue;
            } else if (oldValue instanceof Properties) {
                oldProperties = new DerivableProperties((Properties)oldValue);
            } else {
                oldProperties = null;
            }
            if (oldProperties != null) {
                return ((DerivableProperties)newValue).copy(oldProperties);
            }
        }
        return newValue;
    }

    private final Map<String, Attribute<?>> m_attributes;

    private final Map<String, Serializable> m_values;

    private final Map<String, Serializable> m_convertedValues;

    /**
     * Constructs an {@link AttributeValueRepository}.
     *
     * @param builder the builder that contains the definitions and values to construct the new instance with.
     */
    AttributeValueRepository(final Builder builder) {
        final List<AttributeCollection> attributeCollections = builder.getAttributeCollections();
        final List<Map<String, ? extends Serializable>> mappings = builder.getMappings();
        if (attributeCollections.isEmpty()) {
            m_attributes = Collections.emptyMap();
        } else {
            m_attributes = attributeCollections.stream()
                .flatMap(attributeCollection -> attributeCollection.getAllAttributes().stream())
                .collect(Collectors.toMap(attribute -> attribute.getId(), attribute -> attribute,
                    (oldAttribute, newAttribute) -> newAttribute));
        }
        if (attributeCollections.isEmpty() || mappings.isEmpty()) {
            m_values = Collections.emptyMap();
            m_convertedValues = Collections.emptyMap();
        } else {
            final Map<String, Serializable> values = new HashMap<>(mappings.size() * EXPECTED_AVERAGE_MAPPING_SIZE);
            m_values = values;
            for (final Map<String, ? extends Serializable> mapping : mappings) {
                mapping.forEach((key, value) -> values.merge(key, value, AttributeValueRepository::mergeValues));
            }
            m_convertedValues = new HashMap<>(0);
        }
    }

    /**
     * Gets either the overridden value of a {@link Attribute} or its {@linkplain Attribute#getDefaultValue() default}
     * value.
     *
     * @param <T> the type of of the attribute value.
     * @param attribute the {@link Attribute} whose overridden or {@linkplain Attribute#getDefaultValue() default} value
     *            to get.
     * @return the overridden or {@linkplain Attribute#getDefaultValue() default} value of {@code attribute}.
     * @throws IllegalArgumentException if this repository has not been created with a definition of the attribute to
     *             get, or the already known definition's type is not compatible with the argument's.
     * @throws IllegalStateException if the corresponding value cannot be converted to the attribute's defined type.
     * @throws NullPointerException if {@code attribute} is {@code null}.
     */
    public <T extends Serializable> T get(final Attribute<T> attribute) {
        final String attributeId = Objects.requireNonNull(attribute, "attribute").getId();
        final Class<T> valueType = attribute.getValueType();
        final Attribute<? extends T> knownAttribute = getKnownAttribute(attribute);
        Object value = m_convertedValues.get(attributeId);
        if (value != null || m_convertedValues.containsKey(attributeId)) {
            return valueType.cast(value);
        }
        value = m_values.getOrDefault(attributeId, knownAttribute.getDefaultValue());
        if (value == null || valueType.isInstance(value)) {
            return valueType.cast(value);
        }
        if (!(value instanceof String)) {
            throw new IllegalStateException("The value for ID " + attributeId + " must be either "
                + valueType.getTypeName() + " or " + String.class.getTypeName() + '.');
        }
        final T convertedValue = knownAttribute.convertFromString((String)value);
        m_convertedValues.put(attributeId, convertedValue);
        return convertedValue;
    }

    @Override
    public String toString() {
        return "AttributeValueRepository(attributes=" + m_attributes + ",\nnone default values=" + m_values + ')';
    }

    @SuppressWarnings("unchecked") // It is checked.
    private <T extends Serializable> Attribute<? extends T> getKnownAttribute(final Attribute<T> attribute) {
        final Attribute<?> foundAttribute = m_attributes.get(attribute.getId());
        if (foundAttribute == null) {
            // It would be less safe, but this could be a warning only and the received could be returned.
            throw new IllegalArgumentException("attribute is not known to this value repository.");
        }
        if (!attribute.getValueType().isAssignableFrom(foundAttribute.getValueType())) {
            throw new IllegalArgumentException("The value type of attribute (" + attribute.getValueType().getTypeName()
                + ") is not assignment compatible with that of the attribute known to this repository ("
                + foundAttribute.getValueType().getTypeName() + ").");
        }
        return (Attribute<? extends T>)foundAttribute;
    }
}
