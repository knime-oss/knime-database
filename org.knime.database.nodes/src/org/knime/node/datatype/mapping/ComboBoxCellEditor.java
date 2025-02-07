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

package org.knime.node.datatype.mapping;

import java.awt.Component;
import java.util.List;
import java.util.Objects;

import javax.swing.DefaultCellEditor;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JTable;

import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.map.ProductionPath;

/**
 * Cell editor for type mapping table.
 *
 * @author Mor Kalla
 */
public class ComboBoxCellEditor extends DefaultCellEditor {

    private static final long serialVersionUID = -1162578859996718211L;

    private boolean m_editable;

    private boolean m_initializing;

    private int m_preparedColumn = -1;

    private int m_preparedRow = -1;

    private List<Object> m_values;

    private int m_row;

    private int m_column;

    private JTable m_table;

    /**
     * Creates a {@link ComboBoxCellEditor} object.
     */
    public ComboBoxCellEditor() {
        this(new JComboBox<>());
    }

    private ComboBoxCellEditor(final JComboBox<String> comboBox) {
        super(comboBox);
        comboBox.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getListCellRendererComponent(final JList list, final Object value,
                                final int index, final boolean isSelected, final boolean cellHasFocus) {
                final JComponent comp = (JComponent) super.getListCellRendererComponent(list,
                        value, index, isSelected, cellHasFocus);
                if (value instanceof ProductionPathCellValue) {
                    final ProductionPath productionPath = ((ProductionPathCellValue)value).getProductionPath();
                    String toolTip = null;
                    if (productionPath != null) {
                        final JavaToDataCellConverterFactory<?> factory =
                                productionPath.getConverterFactory();
                        final String factoryName = factory.getName();
                        if (!factoryName.equals(factory.getSourceType().getSimpleName())) {
                            toolTip = factory.getName();
                        }
                    }
                    list.setToolTipText(toolTip);
                }
                return comp;
            }

        });
    }

    @Override
    public Component getTableCellEditorComponent(final JTable table, final Object value, final boolean selected,
        final int row, final int column) {
        if (m_preparedColumn == -1) {
            throw new IllegalStateException("Cell editor has not been prepared for (" + row + ", " + column + ").");
        }
        if (m_preparedColumn != column || m_preparedRow != row) {
            throw new IllegalStateException("Cell editor has been prepared for (" + m_preparedRow + ", "
                + m_preparedColumn + "), not (" + row + ", " + column + ").");
        }
        @SuppressWarnings("unchecked")
        final JComboBox<Object> combo = (JComboBox<Object>)getComponent();

        m_table = table;
        m_row = row;
        m_column = column;

        m_initializing = true;
        try {
            combo.removeAllItems();
            m_values.forEach(combo::addItem);
            combo.setEditable(m_editable);
        } finally {
            m_initializing = false;
        }
        return super.getTableCellEditorComponent(table, value, selected, row, column);
    }

    @Override
    public boolean stopCellEditing() {
        if (m_initializing) {
            return false;
        }

        final boolean stopped = super.stopCellEditing();
        if (stopped) {
            @SuppressWarnings("unchecked")
            final JComboBox<Object> combobox = (JComboBox<Object>)getComponent();
            if (combobox.isEditable()) {
                final String newValue = combobox.getEditor().getItem().toString();
                m_table.setValueAt(newValue, m_row, m_column);
            }

            m_editable = false;
            m_preparedColumn = -1;
            m_preparedRow = -1;
            m_values = null;
        }
        return stopped;
    }

    /**
     * Prepares this cell editor for editing the cell at the coordinates.
     *
     * @param row the row of the cell to be edited.
     * @param column the column of the cell to be edited.
     * @param values the possible known values of the cell to be edited.
     * @param editable whether a custom value can be entered into the cell to be edited.
     */
    void prepare(final int row, final int column, final List<Object> values, final boolean editable) {
        m_preparedRow = row;
        m_preparedColumn = column;
        m_values = Objects.requireNonNull(values, "values");
        m_editable = editable;
    }

}
