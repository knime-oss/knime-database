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
 *   Feb 12, 2018 (Noemi_Balassa): created
 */
package org.knime.database.attribute;

import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.knime.database.util.DerivableProperties;
import org.knime.database.util.Predicates;

/**
 * A collection of {@link Attribute} definitions.
 *
 * @author Noemi Balassa
 */
public class AttributeCollection implements Serializable {
    /**
     * Accessibility levels at which to add {@link Attribute} objects to a {@link Builder}.
     *
     * @author Noemi Balassa
     */
    public enum Accessibility {
            /**
             * The attribute can be edited by the user.
             */
            EDITABLE,
            /**
             * The attribute is not presented to the user but may have a non-default value assigned during session
             * creation.
             */
            HIDDEN,
            /**
             * The attribute cannot be edited but is presented to the user.
             */
            READ_ONLY;
    }

    /**
     * Builder for constructing {@link AttributeCollection} objects.
     *
     * @author Noemi Balassa
     */
    public static class Builder {
        private Map<Accessibility, Map<String, ReadOnlyAttribute<?, ?>>> m_attributesByAccessibility;

        private AttributeGroup m_group = AttributeGroup.getNoGroup();

        /**
         * Constructs an {@link AttributeCollection.Builder}.
         *
         * @param attributes the attribute definitions to add to the constructed builder.
         */
        Builder(final AttributeCollection attributes) {
            if (attributes != null) {
                final Map<Accessibility, Map<String, ReadOnlyAttribute<?, ?>>> attributesByAccessibility =
                    attributes.getAttributesByAccessibility();
                if (attributesByAccessibility != null) {
                    m_attributesByAccessibility = new EnumMap<>(Accessibility.class);
                    for (final Entry<Accessibility, Map<String, ReadOnlyAttribute<?, ?>>> entry
                            : attributesByAccessibility.entrySet()) {
                        m_attributesByAccessibility.put(entry.getKey(), new HashMap<>(entry.getValue()));
                    }
                }
            }
        }

        /**
         * Adds a read-only {@link Boolean} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility} or {@code id} is {@code null}.
         */
        public Attribute<Boolean> add(final Accessibility accessibility, final String id, final boolean defaultValue,
            final String label, final String description) {
            return add(accessibility,
                new ReadOnlyBooleanAttribute(m_group, id, defaultValue, label, description, Predicates.alwaysTrue()));
        }

        /**
         * Adds a read-only {@link Boolean} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character,</li>
         *             <li>or {@code defaultValue} does not fulfill the requirements of
         *             {@code validationPredicate}.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility}, {@code id}, or {@code validationPredicate} is
         *             {@code null}.
         */
        public Attribute<Boolean> add(final Accessibility accessibility, final String id, final boolean defaultValue,
            final String label, final String description, final Predicate<Boolean> validationPredicate) {
            return add(accessibility,
                new ReadOnlyBooleanAttribute(m_group, id, defaultValue, label, description, validationPredicate));
        }

        /**
         * Adds a read-only {@link Integer} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility} or {@code id} is {@code null}.
         */
        public Attribute<Integer> add(final Accessibility accessibility, final String id, final int defaultValue,
            final String label, final String description) {
            return add(accessibility,
                new ReadOnlyIntegerAttribute(m_group, id, defaultValue, label, description, Predicates.alwaysTrue()));
        }

        /**
         * Adds a read-only {@link Integer} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character,</li>
         *             <li>or {@code defaultValue} does not fulfill the requirements of
         *             {@code validationPredicate}.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility}, {@code id}, or {@code validationPredicate} is
         *             {@code null}.
         */
        public Attribute<Integer> add(final Accessibility accessibility, final String id, final int defaultValue,
            final String label, final String description, final Predicate<Integer> validationPredicate) {
            return add(accessibility,
                new ReadOnlyIntegerAttribute(m_group, id, defaultValue, label, description, validationPredicate));
        }

        /**
         * Adds a read-only {@link DerivableProperties} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility}, {@code id}, or {@code defaultValue} is {@code null}.
         */
        public Attribute<DerivableProperties> add(final Accessibility accessibility, final String id,
            final DerivableProperties defaultValue, final String label, final String description) {
            return add(accessibility, new ReadOnlyDerivablePropertiesAttribute(m_group, id, defaultValue, label,
                description, Predicates.alwaysTrue()));
        }

        /**
         * Adds a read-only {@link DerivableProperties} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character,</li>
         *             <li>or {@code defaultValue} does not fulfill the requirements of
         *             {@code validationPredicate}.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility}, {@code id}, {@code defaultValue}, or
         *             {@code validationPredicate} is {@code null}.
         */
        public Attribute<DerivableProperties> add(final Accessibility accessibility, final String id,
            final DerivableProperties defaultValue, final String label, final String description,
            final Predicate<DerivableProperties> validationPredicate) {
            return add(accessibility, new ReadOnlyDerivablePropertiesAttribute(m_group, id, defaultValue, label,
                description, validationPredicate));
        }

        /**
         * Adds a read-only {@link Properties} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility}, {@code id}, or {@code defaultValue} is {@code null}.
         */
        public Attribute<Properties> add(final Accessibility accessibility, final String id,
            final Properties defaultValue, final String label, final String description) {
            return add(accessibility, new ReadOnlyPropertiesAttribute(m_group, id, defaultValue, label, description,
                Predicates.alwaysTrue()));
        }

        /**
         * Adds a read-only {@link Properties} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character,</li>
         *             <li>or {@code defaultValue} does not fulfill the requirements of
         *             {@code validationPredicate}.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility}, {@code id}, {@code defaultValue}, or
         *             {@code validationPredicate} is {@code null}.
         */
        public Attribute<Properties> add(final Accessibility accessibility, final String id,
            final Properties defaultValue, final String label, final String description,
            final Predicate<Properties> validationPredicate) {
            return add(accessibility,
                new ReadOnlyPropertiesAttribute(m_group, id, defaultValue, label, description, validationPredicate));
        }

        /**
         * Adds a read-only {@link String} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility}, {@code id}, or {@code defaultValue} is {@code null}.
         */
        public Attribute<String> add(final Accessibility accessibility, final String id, final String defaultValue,
            final String label, final String description) {
            return add(accessibility,
                new ReadOnlyStringAttribute(m_group, id, defaultValue, label, description, Predicates.alwaysTrue()));
        }

        /**
         * Adds a read-only {@link String} attribute to this builder.
         *
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param id the unique ID of the {@link Attribute}.
         * @param defaultValue the default value of the {@link Attribute}.
         * @param label the label of the {@link Attribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link Attribute}. It must be valid HTML syntax that can be
         *            inserted into {@code <body>} elements. Optional, may be {@code null}.
         * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
         * @return the read-only {@link Attribute}.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character,</li>
         *             <li>or {@code defaultValue} does not fulfill the requirements of
         *             {@code validationPredicate}.</li>
         *             </ul>
         * @throws NullPointerException if {@code accessibility}, {@code id}, {@code defaultValue}, or
         *             {@code validationPredicate} is {@code null}.
         */
        public Attribute<String> add(final Accessibility accessibility, final String id, final String defaultValue,
            final String label, final String description, final Predicate<String> validationPredicate) {
            return add(accessibility,
                new ReadOnlyStringAttribute(m_group, id, defaultValue, label, description, validationPredicate));
        }

        /**
         * Adds a copy of a read-only attribute with a different {@linkplain Attribute#getDefaultValue() default value}
         * to this builder.
         *
         * @param <T> the type of both the default and possibly editable value of {@code attribute}.
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param attribute the {@linkplain ReadOnlyAttribute read-only attribute} to copy.
         * @param defaultValue the default value of the {@link Attribute}.
         * @return the {@code attribute}.
         * @throws IllegalArgumentException if {@code defaultValue} does not fulfill the requirements of the
         *             {@link Attribute#getValidationPredicate() validation predicate} of {@code attribute}.
         * @throws NullPointerException if {@code accessibility}, {@code attribute}, or {@code defaultValue} is
         *             {@code null}.
         */
        @SuppressWarnings("unchecked")
        public <T extends Serializable> Attribute<T> add(final Accessibility accessibility,
            final Attribute<T> attribute, final T defaultValue) {
            return add(accessibility, ((ReadOnlyAttribute<T, ?>)attribute).copy(attribute.getGroup(), defaultValue,
                attribute.getLabel(), attribute.getDescription().orElse(null), attribute.getValidationPredicate()));
        }

        /**
         * Adds a read-only attribute to this builder.
         *
         * @param <T> the type of the attribute value.
         * @param <A> the attribute type.
         * @param accessibility the {@link Accessibility} setting for the {@link Attribute} within the collection being
         *            built.
         * @param attribute the {@linkplain ReadOnlyAttribute read-only attribute} to add or whose visibility to modify.
         * @return the {@code attribute}.
         * @throws NullPointerException if {@code accessibility} or {@code attribute} is {@code null}.
         */
        @SuppressWarnings("unchecked")
        public <T extends Serializable, A extends ReadOnlyAttribute<T, A>> Attribute<T>
            add(final Accessibility accessibility, final Attribute<T> attribute) {
            Objects.requireNonNull(accessibility, "accessibility");
            Objects.requireNonNull(attribute, "attribute");
            if (m_attributesByAccessibility == null) {
                m_attributesByAccessibility = new EnumMap<>(Accessibility.class);
            }
            final String attributeId = attribute.getId();
            for (final Entry<Accessibility, Map<String, ReadOnlyAttribute<?, ?>>> entry : m_attributesByAccessibility
                .entrySet()) {
                if (entry.getKey() != accessibility) {
                    entry.getValue().remove(attributeId);
                }
            }
            final Map<String, ReadOnlyAttribute<?, ?>> attributes =
                m_attributesByAccessibility.computeIfAbsent(accessibility, key -> new HashMap<>());
            attributes.put(attributeId, (ReadOnlyAttribute<T, ?>)attribute);
            return attribute;
        }

        /**
         * Sets the {@link AttributeGroup} to add {@linkplain Attribute attributes} to.
         *
         * @param id the descriptive but short title of the group.
         * @param title the (as unique as possible) ID of the group.
         * @return the {@link AttributeGroup}.
         * @throws IllegalArgumentException if {@code id} or {@code title} is empty or whitespace only.
         * @throws NullPointerException if {@code id} or {@code title} is {@code null}.
         */
        public AttributeGroup setGroup(final String id, final String title) {
            final AttributeGroup group = new AttributeGroup(id, title);
            m_group = group;
            return group;
        }

        /**
         * Sets the {@link AttributeGroup} to add {@linkplain Attribute attributes} to.
         *
         * @param group the {@link AttributeGroup} to add {@linkplain Attribute attributes} to, or {@code null} not to
         *            add them to any group.
         * @return this builder.
         */
        public Builder setGroup(final AttributeGroup group) {
            m_group = group == null ? AttributeGroup.getNoGroup() : group;
            return this;
        }

        /**
         * Builds a {@link Collection} of the {@link Attribute} objects within this builder.
         *
         * @return a {@link Collection} that contains the {@linkplain Attribute attributes} in this builder.
         */
        public AttributeCollection build() {
            final AttributeCollection attributeCollection = new AttributeCollection(this);
            m_attributesByAccessibility = null;
            return attributeCollection;
        }

        /**
         * Gets all attributes of this {@link Builder} partitioned by their {@linkplain Accessibility accessibility}.
         *
         * @return all attributes of this {@link Builder} partitioned by their {@linkplain Accessibility accessibility},
         *         as a {@link Map}.
         */
        Map<Accessibility, Map<String, ReadOnlyAttribute<?, ?>>> getAttributesByAccessibility() {
            return m_attributesByAccessibility;
        }
    }

    private static final long serialVersionUID = -630341313227048794L;

    private static final AttributeCollection EMPTY = builder().build();

    /**
     * Gets a {@linkplain Builder builder} object.
     *
     * @return a {@link Builder} instance.
     */
    public static Builder builder() {
        return new Builder(null);
    }

    /**
     * Gets a {@linkplain Builder builder} object.
     *
     * @param attributes the {@linkplain AttributeCollection collection of attributes} to initialize the builder with.
     * @return a {@link Builder} instance.
     * @throws NullPointerException if {@code attributes} is {@code null}.
     */
    public static Builder builder(final AttributeCollection attributes) {
        return new Builder(Objects.requireNonNull(attributes, "attributes"));
    }

    /**
     * Returns an empty {@link AttributeCollection}.
     *
     * @return an empty {@link AttributeCollection}.
     */
    public static AttributeCollection empty() {
        return EMPTY;
    }

    private final Map<Accessibility, Map<String, ReadOnlyAttribute<?, ?>>> m_attributesByAccessibility;

    // Lazy.
    private volatile Set<Attribute<?>> m_allAttributes;

    /**
     * Constructs an {@link AttributeCollection}.
     *
     * @param builder the builder containing the definitions to construct the new instance with.
     */
    AttributeCollection(final Builder builder) {
        final Map<Accessibility, Map<String, ReadOnlyAttribute<?, ?>>> attributesByAccessibility =
            builder.getAttributesByAccessibility();
        final boolean empty = attributesByAccessibility == null || attributesByAccessibility.isEmpty();
        this.m_attributesByAccessibility = empty ? Collections.emptyMap() : attributesByAccessibility;
        if (empty) {
            m_allAttributes = Collections.emptySet();
        }
    }

    /**
     * Gets an unmodifiable {@link Set} of the editable {@linkplain Attribute attributes} of this
     * {@linkplain AttributeCollection attribute collection}.
     *
     * @return a {@link Set} of {@link Attribute} objects.
     */
    public Set<Attribute<?>> getEditableAttributes() {
        final Map<String, ReadOnlyAttribute<?, ?>> editableAttributes =
            m_attributesByAccessibility.getOrDefault(Accessibility.EDITABLE, Collections.emptyMap());
        final int size = editableAttributes.size();
        if (size == 0) {
            return Collections.emptySet();
        }
        final Set<Attribute<?>> result = new HashSet<>(size);
        for (ReadOnlyAttribute<?, ?> readOnlyAttribute : editableAttributes.values()) {
            result.add(new EditableAttribute<>(readOnlyAttribute));
        }
        return Collections.unmodifiableSet(result);
    }

    /**
     * Gets an unmodifiable {@link Set} of the read-only and editable {@linkplain Attribute attributes} of this
     * {@linkplain AttributeCollection attribute collection}.
     *
     * @return a {@link Set} of {@link Attribute} objects.
     */
    public Set<Attribute<?>> getReadOnlyAndEditableAttributes() {
        final Map<String, ReadOnlyAttribute<?, ?>> editableAttributes =
            m_attributesByAccessibility.getOrDefault(Accessibility.EDITABLE, Collections.emptyMap());
        final Map<String, ReadOnlyAttribute<?, ?>> readOnlyAttributes =
            m_attributesByAccessibility.getOrDefault(Accessibility.READ_ONLY, Collections.emptyMap());
        final int size = editableAttributes.size() + readOnlyAttributes.size();
        if (size == 0) {
            return Collections.emptySet();
        }
        final Set<Attribute<?>> result = new HashSet<>(size);
        result.addAll(readOnlyAttributes.values());
        for (ReadOnlyAttribute<?, ?> readOnlyAttribute : editableAttributes.values()) {
            result.add(new EditableAttribute<>(readOnlyAttribute));
        }
        return Collections.unmodifiableSet(result);
    }

    /**
     * Gets all the attributes of this {@link AttributeCollection}.
     *
     * @return all attributes of this {@link AttributeCollection} as a {@link Set}.
     */
    Set<Attribute<?>> getAllAttributes() {
        Set<Attribute<?>> allAttributes = m_allAttributes;
        if (allAttributes == null) {
            synchronized (this) {
                allAttributes = m_allAttributes;
                if (allAttributes == null) {
                    allAttributes = Collections.unmodifiableSet(m_attributesByAccessibility.values().stream()
                        .flatMap(map -> map.values().stream()).collect(Collectors.toSet()));
                    m_allAttributes = allAttributes;
                }
            }
        }
        return allAttributes;
    }

    /**
     * Gets all attributes of this {@link AttributeCollection} partitioned by their {@linkplain Accessibility
     * accessibility}.
     *
     * @return all attributes of this {@link AttributeCollection} partitioned by their {@linkplain Accessibility
     *         accessibility}, as a {@link Map}.
     */
    Map<Accessibility, Map<String, ReadOnlyAttribute<?, ?>>> getAttributesByAccessibility() {
        return m_attributesByAccessibility;
    }
}
