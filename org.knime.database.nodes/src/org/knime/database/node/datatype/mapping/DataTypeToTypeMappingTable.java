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
import java.awt.Graphics;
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
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;

import org.knime.core.node.util.SharedIcons;

/**
 * Table for displaying and editing data-type-to-data-type mappings.
 *
 * @author Noemi Balassa
 */
public class DataTypeToTypeMappingTable extends JTable {
    private static final class IconHeaderRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 5503906979261345493L;

        private final TableCellRenderer m_defaultRenderer;

        IconHeaderRenderer(final JTableHeader tableHeader) {
            // This renderer is used if the default renderer cannot be replicated or is not a label.
            setHorizontalAlignment(SwingConstants.CENTER);
            final TableCellRenderer defaultRenderer = tableHeader.getDefaultRenderer();
            m_defaultRenderer = defaultRenderer instanceof JLabel ? defaultRenderer : null;
        }

        @Override
        public Component getTableCellRendererComponent(final JTable table, final Object value, final boolean selected,
            final boolean hasFocus, final int row, final int column) {
            super.getTableCellRendererComponent(table, value, selected, hasFocus, row, column);
            if (m_defaultRenderer != null) {
                m_defaultRenderer.getTableCellRendererComponent(table, value, selected, hasFocus, row, column);
            }
            return this;
        }

        @Override
        protected void setValue(final Object value) {
            setIcon((value instanceof Icon) ? (Icon)value : null);
        }

        @Override
        public void paint(final Graphics g) {
            boolean painted = false;
            if (m_defaultRenderer != null) {
                final JLabel label = (JLabel)m_defaultRenderer;
                final int originalHorizontalAlignment = label.getHorizontalAlignment();
                final Icon originalIcon = label.getIcon();
                final String originalText = label.getText();
                try {
                    label.setHorizontalAlignment(getHorizontalAlignment());
                    label.setIcon(getIcon());
                    label.setText(getText());
                    label.setBounds(getBounds());
                    label.paint(g);
                    painted = true;
                } finally {
                    label.setHorizontalAlignment(originalHorizontalAlignment);
                    label.setIcon(originalIcon);
                    label.setText(originalText);
                }
            }
            if (!painted) {
                super.paint(g);
            }
        }
    }

    private class ComboBoxCellEditor extends DefaultCellEditor {
        private static final long serialVersionUID = -1162578859996718211L;

        ComboBoxCellEditor() {
            super(new JComboBox<>());
        }

        @Override
        public Component getTableCellEditorComponent(final JTable table, final Object value, final boolean selected,
            final int row, final int column) {
            @SuppressWarnings("hiding")
            final DataTypeToTypeMappingTableModel dataModel = getTableModel();
            final List<Object> values = dataModel.getValuesAt(row, column);
            @SuppressWarnings("unchecked")
            final JComboBox<Object> combo = (JComboBox<Object>)getComponent();
            combo.removeAllItems();
            values.forEach(combo::addItem);
            combo.setEditable(dataModel.isCustomValueAllowed(row, column));
            return super.getTableCellEditorComponent(table, value, selected, row, column);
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
            final DataTypeToTypeMappingTableModel model = getTableModel();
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
            final DataTypeToTypeMappingTableModel model = getTableModel();
            if (tableHeader.columnAtPoint(event.getPoint()) == model.getDeleteColumnIndex()) {
                model.addRow();
            }
        }
    }

    private static final long serialVersionUID = 9034606399145281841L;

    private static final int COLUMN_WIDTH_ADD_AND_DELETE = 25;

    /**
     * The tabular data model of this table.
     */
    private DataTypeToTypeMappingTableModel m_dataModel;

    /**
     * Constructs a {@link DataTypeToTypeMappingTable}.
     */
    public DataTypeToTypeMappingTable() {
        this(new DataTypeToTypeMappingTableModel());
    }

    /**
     * Constructs a {@link DataTypeToTypeMappingTable}.
     *
     * @param dataModel the tabular data model of the table.
     */
    protected DataTypeToTypeMappingTable(@SuppressWarnings("hiding") final DataTypeToTypeMappingTableModel dataModel) {
        super(dataModel);
        setRowSelectionAllowed(false);
        tableHeader.setReorderingAllowed(false);
        @SuppressWarnings("hiding")
        final TableColumnModel columnModel = getColumnModel();
        TableCellEditor comboBoxCellEditor = null;
        for (int columnCount = columnModel.getColumnCount(), i = 0; i < columnCount; i++) {
            if (dataModel.getColumnClass(i) == Object.class) {
                final TableColumn column = columnModel.getColumn(i);
                if (comboBoxCellEditor == null) {
                    comboBoxCellEditor = new ComboBoxCellEditor();
                }
                column.setCellEditor(comboBoxCellEditor);
            }
        }
        final int addAndDeleteRowColumnIndex = m_dataModel.getDeleteColumnIndex();
        if (addAndDeleteRowColumnIndex > -1) {
            final TableColumn column = columnModel.getColumn(addAndDeleteRowColumnIndex);
            column.setHeaderValue(SharedIcons.ADD_PLUS_FILLED.get());
            column.setHeaderRenderer(new IconHeaderRenderer(tableHeader));
            column.setMaxWidth(COLUMN_WIDTH_ADD_AND_DELETE);
            column.setMinWidth(COLUMN_WIDTH_ADD_AND_DELETE);
            column.setPreferredWidth(COLUMN_WIDTH_ADD_AND_DELETE);
            tableHeader.addMouseListener(new HeaderColumnMouseListener());
            addMouseListener(new TableCellMouseListener());
        }
    }

    @Override
    public void setModel(@SuppressWarnings("hiding") final TableModel dataModel) {
        if (!(Objects.requireNonNull(dataModel, "dataModel") instanceof DataTypeToTypeMappingTableModel)) {
            throw new IllegalArgumentException(
                "dataModel must be a " + DataTypeToTypeMappingTableModel.class.getTypeName() + " instance.");
        }
        super.setModel(dataModel);
        m_dataModel = (DataTypeToTypeMappingTableModel)dataModel;
    }

    /**
     * Gets the tabular data model of this table.
     *
     * @return a {@link DataTypeToTypeMappingTableModel}.
     */
    DataTypeToTypeMappingTableModel getTableModel() {
        return m_dataModel;
    }
}
