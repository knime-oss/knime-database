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
 *   Feb 14, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.attribute;

import java.awt.BorderLayout;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeGroup;
import org.knime.database.node.attribute.DisplayedAttributeRepository.AttributeCollectionBinding;

/**
 * Panel for displaying a varying number of tables that contain {@link Attribute} data.
 *
 * @author Noemi Balassa
 */
public class AttributeTablePanel extends JPanel {
    private static final long serialVersionUID = 4495136933131658325L;

    private Map<AttributeGroup, Collection<Attribute<?>>> groupAndSortAttributes(
        final Collection<Attribute<?>> attributes) {
        return attributes.stream().collect(Collectors.groupingBy(Attribute::getGroup, () -> new TreeMap<>(Comparator
            .comparing(AttributeGroup::getTitle, Comparator.nullsLast(Comparator.naturalOrder()))), Collectors.mapping(
                Function.identity(), Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(
                    Attribute::getLabel))))));
    }

    private final Map<AttributeCollectionBinding<?>, Collection<Attribute<?>>> m_boundAttributes = new HashMap<>();

    private volatile Collection<Attribute<?>> m_attributes;

    private final AtomicInteger m_changeCounter = new AtomicInteger();

    private final Lock m_structureLock = new ReentrantLock();

    private volatile AttributeTable m_table;

    /**
     * Constructs an {@link AttributeTablePanel}.
     *
     * @param bindings the {@linkplain AttributeCollectionBinding bindings to the attribute collections} whose data to
     *            display on the panel.
     */
    public AttributeTablePanel(final AttributeCollectionBinding<?>... bindings) {
        super(new BorderLayout(), true);
        final Map<AttributeCollectionBinding<?>, Collection<Attribute<?>>> boundAttributes = m_boundAttributes;
        for (final AttributeCollectionBinding<?> binding : bindings) {
            boundAttributes.put(binding, binding.getAttributes());
            binding.addInvalidationObserver(this::updateBoundAttributes);
        }
        markAsDirty();
    }

    /**
     * Gets the {@linkplain Attribute attributes} whose data to display on the panel.
     *
     * @return the attributes a {@link Collection} of {@link Attribute} objects.
     */
    Collection<Attribute<?>> getAttributes() {
        return m_attributes;
    }

    private void markAsDirty() {
        final int changeCount = m_changeCounter.incrementAndGet();
        SwingUtilities.invokeLater(() -> {
            // If there was a later update, then do nothing.
            if (changeCount == m_changeCounter.get()) {
                // Perform the model re-building in the background.
                new SwingWorkerWithContext<Void, Void>() {
                    @Override
                    protected Void doInBackgroundWithContext() throws Exception {
                        final Lock structureLock = m_structureLock;
                        structureLock.lock();
                        try {
                            // Don't do anything and release the lock if no longer current.
                            if (changeCount == m_changeCounter.get()) {
                                Collection<Attribute<?>> attributes = m_boundAttributes.values().stream().flatMap(
                                    Collection::stream).collect(Collectors.toSet());
                                final Map<AttributeGroup, Collection<Attribute<?>>> groupedAttributes =
                                    groupAndSortAttributes(attributes);
                                attributes = groupedAttributes.values().stream().flatMap(Collection::stream).collect(
                                    Collectors.toList());
                                m_attributes = attributes;
                                final AttributeTable table = new AttributeTable(attributes);
                                m_table = table;
                                // Change the panel contents on the EDT.
                                SwingUtilities.invokeLater(() -> {
                                    // Skip if a newer model is being built already.
                                    if (m_changeCounter.compareAndSet(changeCount, 0)) {
                                        // No locking.
                                        removeAll();
                                        add(new JScrollPane(table));
                                    }
                                });
                            }
                        } finally {
                            structureLock.unlock();
                        }
                        return null;
                    }
                }.execute();
            }
        });
    }

    private void updateBoundAttributes(final AttributeCollectionBinding<?> binding) {
        final Collection<Attribute<?>> oldAttributes = m_boundAttributes.put(binding, binding.getAttributes());
        assert oldAttributes != null;
        markAsDirty();
    }

    /**
     * Stops all table cell editors on the panel. If validation prevents stopping an editor then {@code false} is
     * returned.
     *
     * @return {@code true} iff editing was stopped.
     */
    public boolean stopTableCellEditing() {
        return !m_table.isEditing() || m_table.getCellEditor().stopCellEditing();
    }
}
