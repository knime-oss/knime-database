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
package org.knime.database.node.component.attribute;

import java.awt.Component;
import java.awt.Font;
import java.util.Collection;
import java.util.Objects;

import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.UIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.StringUtils;
import org.knime.database.attribute.Attribute;

/**
 * Table for displaying and editing {@link Attribute} data.
 *
 * @author Noemi Balassa
 */
public class AttributeTable extends JTable {
    /**
     * Interface that declares the signature of a string value formatting method.
     *
     * @author Noemi Balassa
     */
    @FunctionalInterface
    interface ValueFormatter {
        /**
         * Formats the argument value.
         *
         * @param value the string value to format.
         * @return the formatted value as a string.
         */
        String format(String value);
    }

    private static class AttributeRenderer extends DefaultTableCellRenderer.UIResource implements ValueFormatter {
        private static final long serialVersionUID = -2936783149367602241L;

        AttributeRenderer() {
            // Visibility.
        }

        @Override
        public String format(final String value) {
            return '"' + value + '"';
        }

        @Override
        public Component getTableCellRendererComponent(final JTable table, final Object value, final boolean isSelected,
            final boolean hasFocus, final int row, final int column) {
            // The component is this object, but better be safe than sorry. It should at least always be JComponent.
            final JComponent component =
                (JComponent)super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            final AttributeTableModel model = (AttributeTableModel)table.getModel();
            final Attribute<?> attribute = model.getAttribute(row);
            AttributeTable.setToolTipText(component, attribute, this, column);
            if (attribute.isDefaultValueDifferent()) {
                component.setFont(component.getFont().deriveFont(Font.BOLD));
            }
            return component;
        }
    }

    private static class BooleanAttributeRenderer extends JCheckBox
        implements TableCellRenderer, UIResource, ValueFormatter {
        private static final long serialVersionUID = 8999215986302095021L;

        private static final Border BORDER_NO_FOCUS = new EmptyBorder(1, 1, 1, 1);

        BooleanAttributeRenderer() {
            super();
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorderPainted(true);
        }

        @Override
        public String format(final String value) {
            return value;
        }

        @Override
        public Component getTableCellRendererComponent(final JTable table, final Object value, final boolean selected,
            final boolean hasFocus, final int row, final int column) {
            if (selected) {
                setForeground(table.getSelectionForeground());
                super.setBackground(table.getSelectionBackground());
            } else {
                setForeground(table.getForeground());
                setBackground(table.getBackground());
            }
            setSelected(value != null && (Boolean)value);

            if (hasFocus) {
                setBorder(UIManager.getBorder("Table.focusCellHighlightBorder"));
            } else {
                setBorder(BORDER_NO_FOCUS);
            }

            final AttributeTableModel tableModel = (AttributeTableModel)table.getModel();
            final Attribute<?> attribute = tableModel.getAttribute(row);
            AttributeTable.setToolTipText(this, attribute, this, column);
            return this;
        }
    }

    private static class NumberAttributeRenderer extends AttributeRenderer {
        private static final long serialVersionUID = 455501721393233471L;

        NumberAttributeRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public String format(final String value) {
            return value;
        }
    }

    private static final long serialVersionUID = 3612568624126694760L;

    private static final UIDefaults.LazyValue LAZY_ATTRIBUTE_RENDERER = t -> new AttributeRenderer();

    private static final UIDefaults.LazyValue LAZY_BOOLEAN_ATTRIBUTE_RENDERER = t -> new BooleanAttributeRenderer();

    private static final UIDefaults.LazyValue LAZY_NUMBER_ATTRIBUTE_RENDERER = t -> new NumberAttributeRenderer();

    /**
     * Sets the tool tip text on a component for an attribute, using a given {@linkplain ValueFormatter value
     * formatter}, based on which table column the component is in.
     *
     * @param component the component whose tool tip text to set.
     * @param attribute the attribute whose data is to be added to the tool tip text.
     * @param valueFormatter the {@linkplain ValueFormatter value formatter} to be used for formatting the description
     *            of {@code attribute}.
     * @param column the index of the table column {@code component} is in.
     */
    static void setToolTipText(final JComponent component, final Attribute<?> attribute,
        final ValueFormatter valueFormatter, final int column) {
        final String toolTipText;
        switch (column) {
            case 0:
                toolTipText = attribute.getId();
                break;
            case 1:
                toolTipText = getValueDescriptionToolTipText(attribute, valueFormatter);
                break;
            default:
                toolTipText = null;
        }
        if (!StringUtils.isBlank(toolTipText)) {
            component.setToolTipText(toolTipText);
        }
    }

    private static String getValueDescriptionToolTipText(final Attribute<?> attribute,
        final ValueFormatter valueFormatter) {
        final String description = attribute.getDescription().orElse("").trim();
        return new StringBuilder("<html>").append(description).append("<p><strong>Default:</strong> ")
            .append(valueFormatter.format(StringEscapeUtils.escapeHtml4(attribute.getDefaultValueAsString())))
            .append("</html>").toString();
    }

    private AttributeTableModel m_dataModel;

    /**
     * Constructs an {@link AttributeTable} object.
     *
     * @param attributes the {@linkplain Attribute attributes} whose data to display on the panel.
     */
    public AttributeTable(final Collection<Attribute<?>> attributes) {
        super(new AttributeTableModel(attributes));
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void createDefaultRenderers() {
        super.createDefaultRenderers();
        defaultRenderersByColumnClass.put(Object.class, LAZY_ATTRIBUTE_RENDERER);
        defaultRenderersByColumnClass.put(Boolean.class, LAZY_BOOLEAN_ATTRIBUTE_RENDERER);
        defaultRenderersByColumnClass.put(Number.class, LAZY_NUMBER_ATTRIBUTE_RENDERER);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public TableCellEditor getCellEditor(final int row, final int column) {
        return getDefaultEditor(m_dataModel.getCellClass(row, column));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public TableCellRenderer getCellRenderer(final int row, final int column) {
        return getDefaultRenderer(m_dataModel.getCellClass(row, column));
    }

    /**
     * {@inheritDoc}
     */
    @SuppressWarnings("hiding")
    @Override
    public void setModel(final TableModel dataModel) {
        if (!(Objects.requireNonNull(dataModel, "dataModel") instanceof AttributeTableModel)) {
            throw new IllegalArgumentException("dataModel must be for attributes.");
        }
        super.setModel(dataModel);
        m_dataModel = (AttributeTableModel)this.dataModel;
    }
}
