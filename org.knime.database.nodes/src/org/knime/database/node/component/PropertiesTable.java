/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.component;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.UIDefaults;
import javax.swing.border.Border;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.util.SharedIcons;
import org.knime.core.util.Pair;
import org.knime.database.node.component.AbstractPropertiesTableModel.CellData;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;

/**
 * Table for displaying and editing {@link Properties} or {@link DerivableProperties} data.
 *
 * @author Noemi Balassa
 */
class PropertiesTable extends JTable {

    private static class RestrictedValueEditor extends DefaultCellEditor {

        private static final long serialVersionUID = 3783203583296044900L;

        private static JComboBox<ValueType> createComboBox() {
            final JComboBox<ValueType> comboBox = new JComboBox<>();
            comboBox.setRenderer(new StringRenderer());
            return comboBox;
        }

        RestrictedValueEditor() {
            super(createComboBox());
        }

        @Override
        public Component getTableCellEditorComponent(final JTable table, final Object value, final boolean isSelected,
            final int row, final int column) {
            final PropertiesTable propertiesTable = (PropertiesTable)table;
            final AbstractPropertiesTableModel<?>.TableRowData<?> rowData = propertiesTable.m_dataModel.getRow(row);
            final List<Object> values = rowData.getValues().orElseThrow(() -> new IllegalStateException(
                "No values are available for restricted derivable property value type: " + rowData.getValueType()));
            @SuppressWarnings("unchecked")
            final JComboBox<Object> combo = (JComboBox<Object>)getComponent();
            combo.removeAllItems();
            values.forEach(combo::addItem);
            return super.getTableCellEditorComponent(table, value, isSelected, row, column);
        }

    }

    private static class StringEditor extends DefaultCellEditor {

        private static final long serialVersionUID = 167385395605097561L;

        private static final Border BORDER = new LineBorder(Color.BLACK);

        StringEditor() {
            super(new JTextField());
        }

        @Override
        public Component getTableCellEditorComponent(final JTable table, final Object value, final boolean isSelected,
            final int row, final int column) {
            ((JComponent)getComponent()).setBorder(BORDER);
            final Object cellValue = value instanceof CellData ? ((CellData)value).getText() : value;
            return super.getTableCellEditorComponent(table, cellValue, isSelected, row, column);
        }

    }

    private static class StringRenderer extends DefaultTableCellRenderer.UIResource
        implements ListCellRenderer<Object> {

        private static final long serialVersionUID = 349231678687769212L;

        private static final Border BORDER_ERRONEOUS_CELL = BorderFactory.createMatteBorder(1, 1, 1, 1, Color.RED);

        private Border m_originalBorder = null;

        StringRenderer() {
            // Visibility.
        }

        @Override
        public Component getListCellRendererComponent(final JList<?> list, final Object value, final int index,
            final boolean isSelected, final boolean cellHasFocus) {
            if (isSelected) {
                setBackground(list.getSelectionBackground());
                setForeground(list.getSelectionForeground());
            } else {
                setBackground(list.getBackground());
                setForeground(list.getForeground());
            }
            setValue(value);
            return this;
        }

        @Override
        public Dimension getPreferredSize() {
            final String text = getText();
            if (text == null || text.isEmpty()) {
                setText(" ");
                final Dimension size = super.getPreferredSize();
                setText("");
                return size;
            }
            return super.getPreferredSize();
        }

        @Override
        protected void setValue(final Object value) {
            if (m_originalBorder == null) {
                m_originalBorder = getBorder();
            }
            if (value instanceof CellData) {
                final CellData cellData = (CellData)value;
                super.setValue(cellData.getText());
                setIcon(cellData.getIcon());
                setToolTipText(cellData.getToolTipText());
                setBorder(cellData.isErroneous() ? BORDER_ERRONEOUS_CELL : m_originalBorder);
            } else {
                super.setValue(value);
                setIcon(null);
                setToolTipText(null);
                setBorder(m_originalBorder);
            }
        }

    }

    private static class ValueTypeEditor extends DefaultCellEditor {

        private static final long serialVersionUID = 653921076427559247L;

        private static JComboBox<ValueType> createComboBox() {
            final JComboBox<ValueType> comboBox = new JComboBox<>();
            comboBox.setRenderer(new ValueTypeRenderer());
            comboBox.addItem(ValueType.LITERAL);
            comboBox.addItem(ValueType.FLOW_VARIABLE);
            comboBox.addItem(ValueType.CREDENTIALS_LOGIN);
            comboBox.addItem(ValueType.CREDENTIALS_PASSWORD);
            comboBox.addItem(ValueType.LOCAL_URL);
            comboBox.addItem(ValueType.LOCAL_URL_AS_URL);
            comboBox.addItem(ValueType.FSPATH);
            comboBox.addItem(ValueType.FSPATH_AS_URL);
            //comboBox.addItem(ValueType.CONTEXT_PROPERTY);
            return comboBox;
        }

        ValueTypeEditor() {
            super(createComboBox());
        }
    }

    private static class ValueTypeRenderer extends DefaultTableCellRenderer.UIResource
        implements ListCellRenderer<ValueType> {

        private static final long serialVersionUID = -572306651962473090L;

        ValueTypeRenderer() {
            // Visibility.
        }

        @Override
        public Component getListCellRendererComponent(final JList<? extends ValueType> list, final ValueType value,
            final int index, final boolean isSelected, final boolean cellHasFocus) {
            if (isSelected) {
                setBackground(list.getSelectionBackground());
                setForeground(list.getSelectionForeground());
            } else {
                setBackground(list.getBackground());
                setForeground(list.getForeground());
            }
            setValue(value);
            return this;
        }

        @Override
        protected void setValue(final Object value) {
            if (value instanceof ValueType) {
                final Pair<Icon, String> visuals = getVisuals((ValueType)value);
                setIcon(visuals.getFirst());
                final String toolTipText = visuals.getSecond();
                setToolTipText(StringUtils.isBlank(toolTipText) ? null : toolTipText);
            } else {
                throw new IllegalArgumentException("value must be an " + ValueType.class.getTypeName() + " instance.");
            }
        }

    }

    private static final long serialVersionUID = 2672107530453165780L;

    private static final int ADDITIONAL_ROW_HEIGHT = 7;

    private static final int COLUMN_WIDTH_TYPE = 41;

    private static final UIDefaults.LazyValue LAZY_STRING_EDITOR = t -> new StringEditor();

    private static final UIDefaults.LazyValue LAZY_STRING_RENDERER = t -> new StringRenderer();

    private static final UIDefaults.LazyValue LAZY_VALUE_TYPE_EDITOR = t -> new ValueTypeEditor();

    private static final UIDefaults.LazyValue LAZY_VALUE_TYPE_RENDERER = t -> new ValueTypeRenderer();

    private static final Map<ValueType, Pair<Icon, String>> VALUE_TYPE_VISUALS;

    private static final Pair<Icon, String> UNKNOWN_TYPE_VISUALS =
        Pair.create(SharedIcons.WARNING.get(), "Unknown value type");

    static {
        final Map<ValueType, Pair<Icon, String>> map = new EnumMap<>(ValueType.class);
        map.put(ValueType.CONTEXT_PROPERTY, Pair.create(SharedIcons.TYPE_COMPLEX.get(), "Context property"));
        map.put(ValueType.CREDENTIALS_LOGIN, Pair.create(SharedIcons.TYPE_USERNAME.get(), "Credentials - login name"));
        map.put(ValueType.CREDENTIALS_PASSWORD, Pair.create(SharedIcons.TYPE_PASSWORD.get(), "Credentials - password"));
        map.put(ValueType.FLOW_VARIABLE, Pair.create(SharedIcons.FLOWVAR_GENERAL.get(), "Flow variable"));
        map.put(ValueType.LITERAL, Pair.create(SharedIcons.TYPE_LITERAL.get(), "Literal value"));
        map.put(ValueType.LOCAL_URL, Pair.create(SharedIcons.TYPE_URI_INPUT.get(), "KNIME URL to local path"));
        map.put(ValueType.LOCAL_URL_AS_URL, Pair.create(SharedIcons.TYPE_URI_INPUT.get(), "KNIME URL to local URL"));
        map.put(ValueType.FSPATH, Pair.create(SharedIcons.FLOWVAR_PATH.get(), "FSPath variable to local path"));
        map.put(ValueType.FSPATH_AS_URL, Pair.create(SharedIcons.FLOWVAR_PATH.get(), "FSPath variable to local URL"));
        VALUE_TYPE_VISUALS = Collections.unmodifiableMap(map);
    }

    /**
     * Gets the visuals (icon and tool tip text) corresponding to a value type.
     *
     * @param type the value type whose visuals to get.
     * @return a pair of an {@link Icon} object and a string value.
     */
    static Pair<Icon, String> getVisuals(final ValueType type) {
        final Pair<Icon, String> visuals = VALUE_TYPE_VISUALS.get(type);
        if (visuals == null) {
            return UNKNOWN_TYPE_VISUALS;
        }
        return visuals;
    }

    private AbstractPropertiesTableModel<?> m_dataModel;

    private TableCellEditor m_restrictedValueEditor;

    /**
     * Constructs a {@link PropertiesTable}.
     *
     * @param tableModel the data model for the table.
     */
    PropertiesTable(final AbstractPropertiesTableModel<?> tableModel) {
        super(tableModel);
        tableHeader.setReorderingAllowed(false);
        setRowHeight(getRowHeight() + ADDITIONAL_ROW_HEIGHT);
        final int typeColumnIndex = tableModel.getTypeColumnIndex();
        if (typeColumnIndex > -1) {
            final TableColumn column = columnModel.getColumn(typeColumnIndex);
            column.setMaxWidth(COLUMN_WIDTH_TYPE);
            column.setMinWidth(COLUMN_WIDTH_TYPE);
            column.setPreferredWidth(COLUMN_WIDTH_TYPE);
        }
    }

    @Override
    public TableCellEditor getCellEditor(final int row, final int column) {
        @SuppressWarnings("hiding")
        final AbstractPropertiesTableModel<?> dataModel = m_dataModel;
        return column == dataModel.getValueColumnIndex() && dataModel.getRow(row).getValueType().isRestricted()
            ? getRestrictedValueEditor() : super.getCellEditor(row, column);
    }

    @Override
    public void setModel(final TableModel dataModel) {
        if (!(Objects.requireNonNull(dataModel, "dataModel") instanceof AbstractPropertiesTableModel<?>)) {
            throw new IllegalArgumentException(
                "dataModel must be an " + AbstractPropertiesTableModel.class.getSimpleName() + '.');
        }
        super.setModel(dataModel);
        m_dataModel = (AbstractPropertiesTableModel<?>)dataModel;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void createDefaultEditors() {
        super.createDefaultEditors();
        defaultEditorsByColumnClass.put(Object.class, LAZY_STRING_EDITOR);
        defaultEditorsByColumnClass.put(ValueType.class, LAZY_VALUE_TYPE_EDITOR);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void createDefaultRenderers() {
        super.createDefaultRenderers();
        defaultRenderersByColumnClass.put(Object.class, LAZY_STRING_RENDERER);
        defaultRenderersByColumnClass.put(ValueType.class, LAZY_VALUE_TYPE_RENDERER);
    }

    private TableCellEditor getRestrictedValueEditor() {
        @SuppressWarnings("hiding")
        TableCellEditor cellEditor = m_restrictedValueEditor;
        if (cellEditor == null) {
            cellEditor = new RestrictedValueEditor();
            m_restrictedValueEditor = cellEditor;
        }
        return cellEditor;
    }

}
