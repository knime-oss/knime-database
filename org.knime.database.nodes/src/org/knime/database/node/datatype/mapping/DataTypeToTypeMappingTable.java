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
 *   Jun 01, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.datatype.mapping;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;

import javax.swing.DefaultCellEditor;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;

import org.knime.core.node.util.SharedIcons;

/**
 * Table for displaying and editing data-type-to-data-type mappings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public class DataTypeToTypeMappingTable<X> extends JTable {
    private static final class IconHeaderRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 5503906979261345493L;

        private final TableCellRenderer m_defaultRenderer;

        private int m_originalHorizontalAlignment = -1;

        IconHeaderRenderer(final JTableHeader tableHeader) {
            // This renderer is used if the default renderer cannot be replicated or is not a label.
            setHorizontalAlignment(SwingConstants.CENTER);
            final TableCellRenderer defaultRenderer = tableHeader.getDefaultRenderer();
            m_defaultRenderer = defaultRenderer instanceof JLabel ? defaultRenderer : null;
        }

        @Override
        public Component getTableCellRendererComponent(final JTable table, final Object value, final boolean selected,
            final boolean hasFocus, final int row, final int column) {
            final Component component;
            if (value instanceof Icon) {
                component =
                    m_defaultRenderer.getTableCellRendererComponent(table, null, selected, hasFocus, row, column);
                if (component instanceof JLabel) {
                    final JLabel label = (JLabel)component;
                    if (m_originalHorizontalAlignment == -1) {
                        m_originalHorizontalAlignment = label.getHorizontalAlignment();
                    }
                    label.setHorizontalAlignment(SwingConstants.CENTER);
                    label.setIcon((Icon)value);
                    return component;
                } else {
                    return super.getTableCellRendererComponent(table, value, selected, hasFocus, row, column);
                }
            } else {
                component =
                    m_defaultRenderer.getTableCellRendererComponent(table, value, selected, hasFocus, row, column);
                if (component instanceof JLabel && m_originalHorizontalAlignment != -1) {
                    final JLabel label = (JLabel)component;
                    label.setHorizontalAlignment(m_originalHorizontalAlignment);
                    label.setIcon(null);
                }
                return component;
            }
        }

        @Override
        protected void setValue(final Object value) {
            setIcon((value instanceof Icon) ? (Icon)value : null);
        }
    }

    private class ComboBoxCellEditor extends DefaultCellEditor {
        private static final long serialVersionUID = -1162578859996718211L;

        private boolean m_editable;

        private boolean m_initializing;

        private int m_preparedColumn = -1;

        private int m_preparedRow = -1;

        private List<Object> m_values;

        ComboBoxCellEditor() {
            super(new JComboBox<>());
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

    private class TableCellMouseListener extends MouseAdapter {
        TableCellMouseListener() {
            // Visibility.
        }

        @Override
        public void mouseClicked(final MouseEvent event) {
            if (!isEnabled()) {
                return;
            }
            final Point point = event.getPoint();
            final DataTypeMappingTableModel<X> model = getTableModel();
            if (columnAtPoint(point) == model.getDeleteColumnIndex()) {
                model.removeRow(rowAtPoint(point));
            }
        }
    }

    private class HeaderColumnMouseListener extends MouseAdapter {
        HeaderColumnMouseListener() {
            // Visibility.
        }

        @Override
        public void mouseClicked(final MouseEvent event) {
            if (!isEnabled()) {
                return;
            }
            final DataTypeMappingTableModel<X> model = getTableModel();
            if (tableHeader.columnAtPoint(event.getPoint()) == model.getDeleteColumnIndex()) {
                model.addRow();
            }
        }
    }

    private static final long serialVersionUID = 9034606399145281841L;

    private static final int ADDITIONAL_ROW_HEIGHT = 4;

    private static final int COLUMN_WIDTH_ADD_AND_DELETE = 25;

    /**
     * The tabular data model of this table.
     */
    private DataTypeMappingTableModel<X> m_dataModel;

    private ComboBoxCellEditor m_comboBoxCellEditor;

    /**
     * Constructs a {@link DataTypeToTypeMappingTable}.
     *
     * @param dataModel the tabular data model of the table.
     */
    protected DataTypeToTypeMappingTable(@SuppressWarnings("hiding") final DataTypeMappingTableModel<X> dataModel) {
        super(dataModel);
        setRowSelectionAllowed(false);
        tableHeader.setReorderingAllowed(false);
        setRowHeight(getRowHeight() + ADDITIONAL_ROW_HEIGHT);
        final int addAndDeleteRowColumnIndex = m_dataModel.getDeleteColumnIndex();
        if (addAndDeleteRowColumnIndex > -1) {
            final TableColumn column = columnModel.getColumn(addAndDeleteRowColumnIndex);
            column.setHeaderValue(SharedIcons.ADD_PLUS_FILLED.get());
            column.setMaxWidth(COLUMN_WIDTH_ADD_AND_DELETE);
            column.setMinWidth(COLUMN_WIDTH_ADD_AND_DELETE);
            column.setPreferredWidth(COLUMN_WIDTH_ADD_AND_DELETE);
            tableHeader.setDefaultRenderer(new IconHeaderRenderer(tableHeader));
            tableHeader.addMouseListener(new HeaderColumnMouseListener());
            addMouseListener(new TableCellMouseListener());
        }
    }

    @Override
    public TableCellEditor getCellEditor(final int row, final int column) {
        final Class<?> columnClass = getColumnClass(column);
        if (columnClass == String.class) {
            @SuppressWarnings("hiding")
            final DataTypeMappingTableModel<X> dataModel = getTableModel();
            final List<Object> values = dataModel.getValuesAt(row, column);
            if (!values.isEmpty()) {
                ComboBoxCellEditor comboBoxCellEditor = m_comboBoxCellEditor;
                if (comboBoxCellEditor == null) {
                    comboBoxCellEditor = new ComboBoxCellEditor();
                    m_comboBoxCellEditor = comboBoxCellEditor;
                }
                comboBoxCellEditor.prepare(row, column, values, dataModel.isCustomValueAllowed(row, column));
                return comboBoxCellEditor;
            } else if (!dataModel.isCustomValueAllowed(row, column)) {
                return null; // Not editable.
            }
        }
        return super.getCellEditor(row, column);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setModel(@SuppressWarnings("hiding") final TableModel dataModel) {
        if (!(Objects.requireNonNull(dataModel, "dataModel") instanceof DataTypeMappingTableModel)) {
            throw new IllegalArgumentException(
                "dataModel must be a " + DataTypeMappingTableModel.class.getTypeName() + " instance.");
        }
        super.setModel(dataModel);
        m_dataModel = (DataTypeMappingTableModel<X>)dataModel;
    }

    /**
     * Gets the tabular data model of this table.
     *
     * @return a {@link DataTypeMappingTableModel}.
     */
    DataTypeMappingTableModel<X> getTableModel() {
        return m_dataModel;
    }
}
