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
 *   May 02, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.component.attribute;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;

/**
 * The binding between a source value and the {@linkplain AttributeCollection} that can be derived from the value. The
 * underlying value is referenced by the binding, therefore stateful and/or short-lived objects aren't suitable.
 *
 * @author Noemi Balassa
 * @param <K> the type of the bound key value {@link AttributeCollection} objects are derived from.
 */
public class AttributeCollectionBinding<K> {
    private volatile Collection<Attribute<?>> m_attributes = Collections.emptySet();

    private transient volatile K m_keyValue;

    private final Supplier<K> m_keyValueSupplier;

    private final Function<? super K, Collection<AttributeCollection>> m_keyToAttributeCollectionsFunction;

    private final List<BiConsumer<AttributeCollectionBinding<K>, Collection<Attribute<?>>>> m_changeObservers =
        new ArrayList<>();

    private final List<Consumer<AttributeCollectionBinding<K>>> m_invalidationObservers = new ArrayList<>();

    private volatile boolean m_inNotificationLoop;

    /**
     * Constructs an {@link AttributeCollectionBinding} object.
     *
     * @param keyValueSupplier the function that {@linkplain Supplier#get() supplies} the binding's source value.
     * @param keyToAttributeCollectionsFunction the function for {@linkplain Function#apply(Object) deriving} the
     *            {@link AttributeCollection attribute definition collections} from the supplied value.
     */
    AttributeCollectionBinding(final Supplier<K> keyValueSupplier,
        final Function<? super K, Collection<AttributeCollection>> keyToAttributeCollectionsFunction) {
        m_keyValueSupplier = Objects.requireNonNull(keyValueSupplier, "keyValueSupplier");
        m_keyToAttributeCollectionsFunction =
            Objects.requireNonNull(keyToAttributeCollectionsFunction, "keyToAttributeCollectionsFunction");
    }

    /**
     * Adds an observer to be notified when this attribute definition collection binding changes.
     *
     * @param changeObserver a consumer function that will accept this binding with the current attribute definitions
     *            and the previous collection of the definitions.
     */
    void addChangeObserver(final BiConsumer<AttributeCollectionBinding<K>, Collection<Attribute<?>>> changeObserver) {
        if (changeObserver != null) {
            m_changeObservers.add(changeObserver);
        }
    }

    /**
     * Adds an observer to be notified when this attribute definition collection binding gets invalidated.
     *
     * @param invalidationObserver a consumer function that will accept this binding.
     */
    void addInvalidationObserver(final Consumer<AttributeCollectionBinding<K>> invalidationObserver) {
        if (invalidationObserver != null) {
            m_invalidationObservers.add(invalidationObserver);
        }
    }

    /**
     * Gets the {@link Attribute} objects derived through this binding.
     *
     * @return a {@link Collection} of {@link Attribute} objects.
     */
    public Collection<Attribute<?>> getAttributes() {
        return m_attributes;
    }

    /**
     * Notifies this binding of that the bound key value may have changed. This method compares the new value to the
     * previously known and no update is performed if they are the same.
     */
    public synchronized void update() {
        update(false);
    }

    /**
     * Updates the {@linkplain #getAttributes() derived attributes} of this binding.
     *
     * @param ignoreKeyValue {@code boolean} flag that if {@code true} makes the update be performed regardless of
     *            whether this binding's source value has changed or not.
     */
    synchronized void update(final boolean ignoreKeyValue) {
        // This method must not be called during observer notification.
        if (!m_inNotificationLoop) {
            m_inNotificationLoop = true;
            try {
                final K keyValue = m_keyValueSupplier.get();
                if (ignoreKeyValue || !Objects.deepEquals(keyValue, m_keyValue)) {
                    final Collection<AttributeCollection> attributeCollections =
                        m_keyToAttributeCollectionsFunction.apply(keyValue);
                    final Collection<Attribute<?>> oldAttributes = m_attributes;
                    if (attributeCollections == null) {
                        m_attributes = Collections.emptySet();
                    } else if (attributeCollections.size() == 1) {
                        final AttributeCollection attributeCollection = attributeCollections.iterator().next();
                        m_attributes = attributeCollection == null ? Collections.emptySet()
                            : attributeCollection.getEditableAttributes();
                    } else {
                        final Collection<Attribute<?>> attributes = new HashSet<>();
                        for (final AttributeCollection attributeCollection : attributeCollections) {
                            if (attributeCollection != null) {
                                attributes.addAll(attributeCollection.getEditableAttributes());
                            }
                        }
                        m_attributes = attributes.isEmpty() ? Collections.emptySet()
                            : Collections.unmodifiableCollection(attributes);
                    }
                    m_keyValue = keyValue;
                    for (final BiConsumer<AttributeCollectionBinding<K>, Collection<Attribute<?>>> changeObserver
                            : m_changeObservers) {
                        changeObserver.accept(this, oldAttributes);
                    }
                    for (final Consumer<AttributeCollectionBinding<K>> invalidationObserver : m_invalidationObservers) {
                        invalidationObserver.accept(this);
                    }
                }
            } finally {
                m_inNotificationLoop = false;
            }
        }
    }
}
