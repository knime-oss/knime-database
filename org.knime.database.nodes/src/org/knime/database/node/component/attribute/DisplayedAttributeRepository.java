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
 *   Feb 20, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.component.attribute;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeValueRepository;

/**
 * Repository for displayed {@link Attribute} objects.
 *
 * @author Noemi Balassa
 */
public class DisplayedAttributeRepository implements Serializable {
    private static final long serialVersionUID = 3680677943371424790L;

    /**
     * The binding between a source value and the {@linkplain AttributeCollection} that can be derived from the value.
     * The underlying value is referenced by the binding, therefore stateful and/or short-lived objects aren't suitable.
     *
     * @author Noemi Balassa
     * @param <K> the type of the bound key value {@link AttributeCollection} objects are derived from.
     */
    public static class AttributeCollectionBinding<K> {
        private volatile Collection<Attribute<?>> m_attributes = Collections.emptySet();

        private transient volatile K m_keyValue;

        private final Supplier<K> m_keySupplier;

        private final Function<? super K, AttributeCollection> m_keyToAttributeCollectionFunction;

        private final List<BiConsumer<AttributeCollectionBinding<K>, Collection<Attribute<?>>>> m_changeObservers =
            new ArrayList<>();

        private final List<Consumer<AttributeCollectionBinding<K>>> m_invalidationObservers = new ArrayList<>();

        private volatile boolean m_inNotificationLoop;

        AttributeCollectionBinding(final Supplier<K> keySupplier,
            final Function<? super K, AttributeCollection> keyToAttributeCollectionFunction) {
            m_keySupplier = Objects.requireNonNull(keySupplier, "keySupplier");
            m_keyToAttributeCollectionFunction = Objects.requireNonNull(keyToAttributeCollectionFunction,
                "keyToAttributeCollectionFunction");
        }

        void addChangeObserver(
            final BiConsumer<AttributeCollectionBinding<K>, Collection<Attribute<?>>> changeObserver) {
            if (changeObserver != null) {
                m_changeObservers.add(changeObserver);
            }
        }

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

        synchronized void update(final boolean ignoreKeyValue) {
            // This method must not be called during observer notification.
            if (!m_inNotificationLoop) {
                m_inNotificationLoop = true;
                try {
                    final K keyValue = m_keySupplier.get();
                    if (ignoreKeyValue || keyValue != m_keyValue) {
                        final AttributeCollection attributeCollection = m_keyToAttributeCollectionFunction.apply(
                            keyValue);
                        final Collection<Attribute<?>> oldAttributes = m_attributes;
                        m_attributes = attributeCollection == null ? Collections.emptySet() : attributeCollection
                            .getReadOnlyAndEditableAttributes();
                        m_keyValue = keyValue;
                        for (final BiConsumer<AttributeCollectionBinding<K>, Collection<Attribute<?>>> changeObserver
                                : m_changeObservers) {
                            changeObserver.accept(this, oldAttributes);
                        }
                        for (final Consumer<AttributeCollectionBinding<K>> invalidationObserver
                                : m_invalidationObservers) {
                            invalidationObserver.accept(this);
                        }
                    }
                } finally {
                    m_inNotificationLoop = false;
                }
            }
        }
    }

    private volatile Collection<Attribute<?>> m_allAttributes;

    private final Lock m_allAttributesLock = new ReentrantLock();

    private transient Collection<AttributeCollectionBinding<?>> m_bindings = new ArrayList<>();

    /**
     * Creates a {@linkplain AttributeCollectionBinding binding} between this {@link AttributeValueRepository} and a
     * supplied value.
     *
     * @param valueSupplier the function that {@linkplain Supplier#get() supplies} the binding's source value.
     * @param attributeCollectionFunction the function for {@linkplain Function#apply(Object) deriving} the
     *            {@link AttributeCollection} from the supplied value.
     * @return the created {@link AttributeCollectionBinding} object.
     */
    public <T> AttributeCollectionBinding<T> bind(final Supplier<T> valueSupplier,
        final Function<? super T, AttributeCollection> attributeCollectionFunction) {
        m_allAttributesLock.lock();
        try {
            final AttributeCollectionBinding<T> binding = new AttributeCollectionBinding<>(valueSupplier,
                attributeCollectionFunction);
            binding.addInvalidationObserver(this::invalidateAttributes);
            binding.update();
            m_bindings.add(binding);
            return binding;
        } finally {
            m_allAttributesLock.unlock();
        }
    }

    /**
     * Gets all {@link Attribute} objects in this {@link AttributeValueRepository}.
     *
     * @return a {@link Collection} of {@link Attribute} objects.
     */
    public Collection<Attribute<?>> getAllAttributes() {
        Collection<Attribute<?>> allAttributes = m_allAttributes;
        if (allAttributes == null) {
            m_allAttributesLock.lock();
            try {
                allAttributes = m_allAttributes;
                if (allAttributes == null) {
                    allAttributes = Collections.unmodifiableCollection(m_bindings.stream().map(
                        AttributeCollectionBinding::getAttributes).flatMap(Collection::stream).collect(Collectors
                            .toSet()));
                    m_allAttributes = allAttributes;
                }
            } finally {
                m_allAttributesLock.unlock();
            }
        }
        return allAttributes;
    }

    /**
     * Refreshes every {@link AttributeCollectionBinding} of this {@link AttributeValueRepository}. The
     * {@link AttributeCollectionBinding bindings} reload their attributes even if their bound values have not changed
     * since the last update.
     */
    public void refreshBindings() {
        m_allAttributesLock.lock();
        try {
            for (AttributeCollectionBinding<?> binding : m_bindings) {
                binding.update(true);
            }
        } finally {
            m_allAttributesLock.unlock();
        }
    }

    /**
     * {@linkplain AttributeCollectionBinding#update() Updates} every {@link AttributeCollectionBinding} of this
     * {@link AttributeValueRepository}.
     */
    public void updateBindings() {
        m_allAttributesLock.lock();
        try {
            m_bindings.forEach(AttributeCollectionBinding::update);
        } finally {
            m_allAttributesLock.unlock();
        }
    }

    private void invalidateAttributes(final AttributeCollectionBinding<?> binding) {
        m_allAttributes = null;
    }

    private void readObject(final ObjectInputStream stream) throws IOException, ClassNotFoundException {
        stream.defaultReadObject();
        m_bindings = new ArrayList<>();
    }
}
