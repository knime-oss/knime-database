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

package org.knime.database.node.component.attribute;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;

import org.knime.core.node.InvalidSettingsException;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeGroup;
import org.knime.database.node.component.PreferredHeightPanel;
import org.knime.database.node.component.PropertiesTablePanel.Layout;
import org.knime.database.util.DerivableProperties;

/**
 * Panel for displaying a varying number of tables that contain {@link Attribute} data.
 *
 * @author Noemi Balassa
 */
public class AttributeTablePanel extends JPanel {
    // Inner class that mostly uses fields from AttributeTablePanel.
    private class ModelAndContentBuildingWorker extends SwingWorker<Void, Void> {
        private final int m_changeCount;

        /**
         * The panel being built. Used between methods instead of a parameter.
         */
        private JPanel m_panel;

        ModelAndContentBuildingWorker(final int changeCount) {
            m_changeCount = changeCount;
        }

        @Override
        protected Void doInBackground() throws Exception {
            final Lock structureLock = m_structureLock;
            structureLock.lock();
            try {
                // Don't do anything if no longer current.
                if (m_changeCount == m_changeCounter.get()) {
                    final Component component = buildMainComponent(m_variableContext);
                    // Change the panel contents on the EDT.
                    SwingUtilities.invokeLater(() -> {
                        // Skip if a newer model is being built already.
                        if (m_changeCounter.compareAndSet(m_changeCount, 0)) {
                            // No locking.
                            removeAll();
                            add(component);
                        }
                    });
                }
            } finally {
                structureLock.unlock();
            }
            return null;
        }

        private void buildGroupTablePanels(final AttributeGroup group, final Collection<Attribute<?>> attributes) {
            final boolean namedGroup = group != AttributeGroup.getNoGroup();
            final JPanel panel;
            final Border border;
            if (namedGroup) {
                panel = createGroupPanel(group);
                m_panel.add(panel);
                border = BORDER_ETCHED;
            } else {
                panel = m_panel;
                border = BORDER_TABLE_INSETS;
            }
            final Map<Boolean, List<Attribute<?>>> partitionedAttributes =
                attributes.stream().collect(Collectors.partitioningBy(attribute -> {
                    final Class<?> valueType = attribute.getValueType();
                    return Properties.class.isAssignableFrom(valueType)
                        || DerivableProperties.class.isAssignableFrom(valueType);
                }));
            final Collection<Attribute<?>> nonPropertiesAttributes = partitionedAttributes.get(false);
            if (!nonPropertiesAttributes.isEmpty()) {
                panel.add(buildTablePanel(nonPropertiesAttributes, border));
            }
            final VariableContext variableContext = m_variableContext;
            for (final Attribute<?> attribute : partitionedAttributes.get(true)) {
                panel.add(buildPropertiesTablePanel(attribute, border, variableContext));
            }
        }

        private Component buildMainComponent(final VariableContext variableContext) {
            final Collection<Attribute<?>> attributes = m_boundAttributes.values().stream().flatMap(Collection::stream)
                .filter(m_attributePredicate).collect(Collectors.toSet());
            m_attributeTables.clear();
            m_propertiesTablePanels.clear();
            if (attributes.size() == 1) {
                final Attribute<?> attribute = attributes.iterator().next();
                final Class<?> valueType = attribute.getValueType();
                if (Properties.class.isAssignableFrom(valueType)
                    || DerivableProperties.class.isAssignableFrom(valueType)) {
                    final PropertiesAttributeTablePanel panel = new PropertiesAttributeTablePanel(attribute,
                        Layout.STANDALONE, getKeyErrorMessageFunction(attribute), variableContext);
                    m_propertiesTablePanels.add(panel);
                    return panel;
                }
            }
            return buildTablePanels(attributes);
        }

        private Component buildPropertiesTablePanel(final Attribute<?> attribute, final Border border,
            final VariableContext variableContext) {
            final PropertiesAttributeTablePanel panel =
                new PropertiesAttributeTablePanel(attribute, getKeyErrorMessageFunction(attribute), variableContext);
            panel.setBorder(border);
            m_propertiesTablePanels.add(panel);
            return panel;
        }

        private Component buildTablePanel(final Collection<Attribute<?>> attributes, final Border border) {
            final AttributeTable table = new AttributeTable(attributes);
            m_attributeTables.add(table);
            final JPanel panel = new PreferredHeightPanel(new BorderLayout());
            panel.setBorder(border);
            final JTableHeader header = table.getTableHeader();
            header.setReorderingAllowed(false);
            panel.add(header, BorderLayout.NORTH);
            panel.add(table, BorderLayout.CENTER);
            return panel;
        }

        private Component buildTablePanels(final Collection<Attribute<?>> attributes) {
            final Map<AttributeGroup, Collection<Attribute<?>>> groupedAttributes = groupAndSortAttributes(attributes);
            final JPanel panel = new JPanel();
            m_panel = panel;
            panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
            groupedAttributes.forEach(this::buildGroupTablePanels);

            // TODO: FHEXT-229: workaround for the bug
            // in JDK https://bugs.openjdk.java.net/browse/JDK-8202702
            // which had been introduced in Java 9 and later fixed in Java 12.
            final JScrollPane scrollPane = new JScrollPane(panel);
            scrollPane.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
            return scrollPane;
        }

        private JPanel createGroupPanel(final AttributeGroup group) {
            final JPanel panel = new PreferredHeightPanel();
            panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
            panel.setBorder(BorderFactory.createTitledBorder(BORDER_ETCHED, group.getTitle()));
            return panel;
        }

        private Map<AttributeGroup, Collection<Attribute<?>>>
            groupAndSortAttributes(final Collection<Attribute<?>> attributes) {
            return attributes.stream().collect(Collectors.groupingBy(Attribute::getGroup,
                () -> new TreeMap<>(
                    Comparator.comparing(AttributeGroup::getTitle, Comparator.nullsLast(Comparator.naturalOrder()))),
                Collectors.mapping(Function.identity(),
                    Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(Attribute::getLabel))))));
        }
    }

    private static final long serialVersionUID = 4495136933131658325L;

    private static final Border BORDER_ETCHED = BorderFactory.createEtchedBorder();

    private static final Border BORDER_INSETS = new EmptyBorder(new Insets(2, 6, 2, 6));

    private static final Border BORDER_TABLE_INSETS = BorderFactory.createCompoundBorder(BORDER_INSETS, BORDER_ETCHED);

    private static final Predicate<Attribute<?>> PREDICATE_ALL_ATTRIBUTES = attribute -> true;

    private final BiFunction<String, String, String> m_attributeEntryKeyErrorMessageFunction;

    private final Predicate<Attribute<?>> m_attributePredicate;

    private final Collection<AttributeTable> m_attributeTables = new ArrayList<>();

    private final Map<AttributeCollectionBinding<?>, Collection<Attribute<?>>> m_boundAttributes = new HashMap<>();

    private final AtomicInteger m_changeCounter = new AtomicInteger();

    private final Collection<PropertiesAttributeTablePanel> m_propertiesTablePanels = new ArrayList<>();

    private final Lock m_structureLock = new ReentrantLock();

    private final VariableContext m_variableContext;

    /**
     * Constructs an {@link AttributeTablePanel}.
     *
     * @param attributePredicate the {@link Predicate} for filtering which bound {@link Attribute} objects' data to
     *            display on the panel.
     * @param attributeEntryKeyErrorMessageFunction the function that results in an error message iff the second
     *            argument, a key from an associative value of an attribute identified by the first argument, is
     *            erroneous.
     * @param variableContext the provider of the currently available variables.
     * @param bindings the {@linkplain AttributeCollectionBinding bindings to the attribute collections} whose data to
     *            display on the panel.
     */
    public AttributeTablePanel(final Predicate<Attribute<?>> attributePredicate,
        final BiFunction<String, String, String> attributeEntryKeyErrorMessageFunction,
        final VariableContext variableContext, final AttributeCollectionBinding<?>... bindings) {
        super(new BorderLayout(), true);
        m_attributePredicate = Objects.requireNonNull(attributePredicate, "attributePredicate");
        m_attributeEntryKeyErrorMessageFunction =
            Objects.requireNonNull(attributeEntryKeyErrorMessageFunction, "attributeEntryKeyErrorMessageFunction");
        m_variableContext = Objects.requireNonNull(variableContext, "variableContext");
        final Map<AttributeCollectionBinding<?>, Collection<Attribute<?>>> boundAttributes = m_boundAttributes;
        for (final AttributeCollectionBinding<?> binding : bindings) {
            boundAttributes.put(binding, binding.getAttributes());
            binding.addInvalidationObserver(this::updateBoundAttributes);
        }
        markAsDirty();
    }

    /**
     * Constructs an {@link AttributeTablePanel}.
     *
     * @param attributeEntryKeyErrorMessageFunction the function that results in an error message iff the second
     *            argument, a key from an associative value of an attribute identified by the first argument, is
     *            erroneous.
     * @param variableContext the provider of the currently available variables.
     * @param bindings the {@linkplain AttributeCollectionBinding bindings to the attribute collections} whose data to
     *            display on the panel.
     */
    public AttributeTablePanel(final BiFunction<String, String, String> attributeEntryKeyErrorMessageFunction,
        final VariableContext variableContext, final AttributeCollectionBinding<?>... bindings) {
        this(PREDICATE_ALL_ATTRIBUTES, attributeEntryKeyErrorMessageFunction, variableContext, bindings);
    }

    private void markAsDirty() {
        final int changeCount = m_changeCounter.incrementAndGet();
        SwingUtilities.invokeLater(() -> {
            // If there was a later update, then do nothing.
            if (changeCount == m_changeCounter.get()) {
                // Perform the model re-building in the background.
                new ModelAndContentBuildingWorker(changeCount).execute();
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
        m_structureLock.lock();
        try {
            boolean result = true;
            for (final AttributeTable table : m_attributeTables) {
                result &= !table.isEditing() || table.getCellEditor().stopCellEditing();
            }
            for (final PropertiesAttributeTablePanel tablePanel : m_propertiesTablePanels) {
                result &= tablePanel.stopTableCellEditing();
            }
            return result;
        } finally {
            m_structureLock.unlock();
        }
    }

    /**
     * Validates the attribute values on this panel.
     *
     * @throws InvalidSettingsException if there is an invalid value on this panel.
     */
    public void validateValues() throws InvalidSettingsException {
        m_structureLock.lock();
        try {
            for (final PropertiesAttributeTablePanel tablePanel : m_propertiesTablePanels) {
                tablePanel.validateProperties();
            }
        } finally {
            m_structureLock.unlock();
        }
    }

    private Function<String, String> getKeyErrorMessageFunction(final Attribute<?> attribute) {
        final String attributeId = Objects.requireNonNull(attribute, "attribute").getId();
        return key -> m_attributeEntryKeyErrorMessageFunction.apply(attributeId, key);
    }
}
