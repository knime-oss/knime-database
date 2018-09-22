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
 *   Mar 5, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.swing.Icon;
import javax.swing.table.AbstractTableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;

/**
 * Abstract base class for tables that contain a dynamic amount of rows with editable property keys and values.
 *
 * @param <R> the type of the rows within the table.
 * @author Noemi Balassa
 */
public abstract class AbstractPropertiesTableModel<R extends AbstractPropertiesTableModel<R>.TableRowData<R>>
    extends AbstractTableModel {

    /**
     * List or table cell data to display.
     *
     * @author Noemi Balassa
     */
    public static final class CellData implements Comparable<CellData> {

        private final boolean m_erroneous;

        private final Icon m_icon;

        private final String m_text;

        private final String m_toolTipText;

        /**
         * Constructs a {@link CellData}.
         *
         * @param text the text to display in the cell.
         */
        public CellData(final String text) {
            if (StringUtils.isBlank(text)) {
                m_erroneous = true;
                m_text = "";
            } else {
                m_erroneous = false;
                m_text = text;
            }
            m_icon = null;
            m_toolTipText = null;
        }

        /**
         * Constructs a {@link CellData}.
         *
         * @param text the text to display in the cell.
         * @param erroneous whether the cell's data is known to be erroneous.
         */
        public CellData(final String text, final boolean erroneous) {
            this(text, null, erroneous, null);
        }

        /**
         * Constructs a {@link CellData}.
         *
         * @param text the text to display in the cell.
         * @param icon the icon to display in the cell.
         * @param erroneous whether the cell's data is known to be erroneous.
         */
        public CellData(final String text, final Icon icon, final boolean erroneous) {
            this(text, icon, erroneous, null);
        }

        /**
         * Constructs a {@link CellData}.
         *
         * @param text the text to display in the cell.
         * @param icon the icon to display in the cell.
         * @param erroneous whether the cell's data is known to be erroneous.
         * @param toolTipText the text to display in a tool tip for the cell.
         */
        public CellData(final String text, final Icon icon, final boolean erroneous, final String toolTipText) {
            m_text = text == null ? "" : text;
            m_icon = icon;
            m_erroneous = erroneous;
            m_toolTipText = toolTipText;
        }

        @Override
        public int compareTo(final CellData o) {
            final String text = m_text;
            final String otherText = o.m_text;
            if (text == otherText) {
                return 0;
            }
            return text == null ? -1 : otherText == null ? 1 : text.compareTo(otherText);
        }

        @Override
        public boolean equals(final Object obj) {
            if (obj == null || obj.getClass() != CellData.class) {
                return false;
            }
            final CellData other = (CellData)obj;
            return Objects.equals(m_text, other.m_text);
        }

        /**
         * Gets the icon to display in the cell.
         *
         * @return an {@link Icon} object or {@code null}.
         */
        public Icon getIcon() {
            return m_icon;
        }

        /**
         * Gets the text to display in the cell.
         *
         * @return a {@link String} object or {@code null}.
         */
        public String getText() {
            return m_text;
        }

        /**
         * Gets the text to display in a tool tip for the cell.
         *
         * @return a {@link String} object or {@code null}.
         */
        public String getToolTipText() {
            return m_toolTipText;
        }

        @Override
        public int hashCode() {
            final String text = m_text;
            return text == null ? 0 : text.hashCode();
        }

        /**
         * Gets whether the cell's data is known to be erroneous.
         *
         * @return {@code true} if the cell's data is known to be erroneous.
         */
        public boolean isErroneous() {
            return m_erroneous;
        }

        @Override
        public String toString() {
            return m_text;
        }

    }

    /**
     * Row data with an editable property key and value.
     *
     * @param <T> the {@code TableRowData} subclass.
     * @author Noemi Balassa
     */
    public abstract class TableRowData<T extends TableRowData<T>> implements Comparable<T> {
        @Override
        public int compareTo(final T o) {
            return getStringKey().compareTo(o.getStringKey());
        }

        /**
         * Gets the property key value of this row.
         *
         * @return a {@link String} or {@link CellData} object.
         */
        public Object getKey() {
            final String key = getStringKey();
            if (key.isEmpty()) {
                return EMPTY_CELL_DATA;
            }
            final String errorMessage = m_keyErrorMessageFunction.apply(key);
            return errorMessage == null ? key : new CellData(key, null, true, errorMessage);
        }

        /**
         * Gets the property key value of this row.
         *
         * @return a {@link String} value.
         */
        public abstract String getStringKey();

        /**
         * Gets the property value of this row.
         *
         * @return a {@link String} value.
         */
        public abstract String getStringValue();

        /**
         * Gets the property value of this row.
         *
         * @return a {@link String} or {@link CellData} object.
         */
        public abstract Object getValue();

        /**
         * Gets the available values if restricting them is necessary.
         *
         * @return a list with the available values, an empty list if no value is available, or an
         *         {@linkplain Optional#empty() empty} {@link Optional} object if the values are not to be restricted.
         */
        public Optional<List<Object>> getValues() {
            return Optional.empty();
        }

        /**
         * Gets the type of the property value.
         *
         * @return a {@link ValueType}.
         */
        public ValueType getValueType() {
            return ValueType.LITERAL;
        }

        /**
         * Sets the property key value of this row.
         *
         * @param key {@link String} value to set.
         */
        public abstract void setKey(String key);

        /**
         * Sets the property value of this row.
         *
         * @param value the {@link String} value to set.
         */
        public abstract void setValue(String value);

        /**
         * Sets the type of the property value.
         *
         * @param valueType the {@link ValueType} to set.
         */
        public void setValueType(final ValueType valueType) {
            throw new UnsupportedOperationException();
        }
    }

    /**
     * Erroneous empty cell data.
     */
    protected static final CellData EMPTY_CELL_DATA = new CellData("");

    private static final long serialVersionUID = 8250685292520666528L;

    private static final int INDEX_COLUMN_KEY = 0;

    private static final int MAXIMUM_COLUMN_COUNT = 3;

    private final int m_columnCount;

    private final String[] m_columnNames;

    private final Function<String, String> m_keyErrorMessageFunction;

    private final int m_typeColumnIndex;

    private final int m_valueColumnIndex;

    private List<R> m_rows = new ArrayList<>();

    private boolean m_derivablePropertiesModel;

    /**
     * Constructs a {@link AbstractPropertiesTableModel}.
     *
     * @param columnNames the names of the table columns.
     * @param typeColumnIndex the index of the type column or {@code -1} if there is no type column in the table.
     * @param valueColumnIndex the index of the value column.
     * @param keyErrorMessageFunction the function that results in an error message iff the key value argument is
     *            erroneous.
     */
    AbstractPropertiesTableModel(final String[] columnNames, final int typeColumnIndex, final int valueColumnIndex,
        final Function<String, String> keyErrorMessageFunction) {
        final int columnCount = Objects.requireNonNull(columnNames, "columnNames").length;
        if (columnCount < 2) {
            throw new IllegalArgumentException("columnNames must contain at least two elements.");
        }
        if (columnCount > MAXIMUM_COLUMN_COUNT) {
            throw new IllegalArgumentException(
                "columnNames must contain at most " + MAXIMUM_COLUMN_COUNT + " elements.");
        }
        m_columnCount = columnCount;
        m_columnNames = columnNames;
        m_derivablePropertiesModel = -1 != typeColumnIndex;
        if (typeColumnIndex <= 0 && m_derivablePropertiesModel || typeColumnIndex >= columnCount) {
            throw new IndexOutOfBoundsException(
                "typeColumnIndex is not an element of either [-1] or [1," + columnCount + "): " + valueColumnIndex);
        }
        if (valueColumnIndex <= 0 || valueColumnIndex >= columnCount) {
            throw new IndexOutOfBoundsException(
                "valueColumnIndex is not an element of [1," + columnCount + "): " + valueColumnIndex);
        }
        if (typeColumnIndex == valueColumnIndex) {
            throw new IllegalArgumentException(
                "typeColumnIndex and valueColumnIndex must not be equal: " + typeColumnIndex);
        }
        m_typeColumnIndex = typeColumnIndex;
        m_valueColumnIndex = valueColumnIndex;
        m_keyErrorMessageFunction = Objects.requireNonNull(keyErrorMessageFunction, "keyErrorMessageFunction");
    }

    /**
     * Adds an empty row to the end of the table.
     */
    public void appendEmptyRow() {
        final int rowIndex = m_rows.size();
        m_rows.add(createEmptyRow());
        fireTableRowsInserted(rowIndex, rowIndex);
    }

    @Override
    public Class<?> getColumnClass(final int column) {
        if (column >= 0 && column < m_columnCount) {
            return column == m_typeColumnIndex ? ValueType.class : String.class;
        }
        throw new IndexOutOfBoundsException("column: " + column);
    }

    @Override
    public int getColumnCount() {
        return m_columnCount;
    }

    @Override
    public String getColumnName(final int column) {
        return m_columnNames[column];
    }

    /**
     * Gets the table data as a map.
     *
     * @return the table data as a map.
     */
    public Map<String, String> getMap() {
        return m_rows.stream().collect(
            Collectors.toMap(TableRowData::getStringKey, TableRowData::getStringValue, (oldValue, newValue) -> {
                throw new IllegalStateException("Multiple values are present for the same key.");
            }));
    }

    /**
     * Gets the table data as a {@link DerivableProperties} object.
     *
     * @return the table data as a {@link DerivableProperties} object.
     */
    public DerivableProperties getDerivableProperties() {
        if (!m_derivablePropertiesModel) {
            throw new UnsupportedOperationException("This table does not contain derivable property values.");
        }
        final DerivableProperties properties = new DerivableProperties();
        for (final R row : m_rows) {
            final String key = row.getStringKey();
            if (properties.setDerivableProperty(key, row.getValueType(), row.getStringValue()) != null) {
                // The values are omitted to avoid leaking confidential information.
                throw new IllegalStateException(String.format("Multiple values are present for key \"%s\".", key));
            }
        }
        return properties;
    }

    /**
     * Gets the table data as a {@link Properties} object.
     *
     * @return the table data as a {@link Properties} object.
     */
    public Properties getProperties() {
        if (m_derivablePropertiesModel) {
            throw new UnsupportedOperationException("This table contains derivable property values.");
        }
        final Properties properties = new Properties();
        for (final R row : m_rows) {
            final String key = row.getStringKey();
            if (properties.setProperty(key, row.getStringValue()) != null) {
                // The values are omitted to avoid leaking confidential information.
                throw new IllegalStateException(String.format("Multiple values are present for key \"%s\".", key));
            }
        }
        return properties;
    }

    /**
     * Gets the index of last row.
     *
     * @return the last row's index.
     */
    public int getLastRowIndex() {
        return m_rows.size() - 1;
    }

    @Override
    public int getRowCount() {
        return m_rows.size();
    }

    @Override
    public Object getValueAt(final int row, final int column) {
        final R rowData = m_rows.get(row);
        if (column == INDEX_COLUMN_KEY) {
            return rowData.getKey();
        } else if (column == m_valueColumnIndex) {
            return rowData.getValue();
        } else if (column == m_typeColumnIndex && m_derivablePropertiesModel) {
            return rowData.getValueType();
        } else {
            throw illegalColumnIndexArgumentException(column);
        }
    }

    /**
     * Gets whether this model contains derivable or only (untyped) literal property values.
     *
     * @return {@code true} iff this model contains derivable property values.
     */
    public boolean isDerivablePropertiesModel() {
        return m_derivablePropertiesModel;
    }

    @Override
    public boolean isCellEditable(final int row, final int column) {
        return true;
    }

    /**
     * Removes the specified rows.
     *
     * @param selectedRows the indices of the rows to remove.
     */
    public void removeRows(final int[] selectedRows) {
        for (int i = selectedRows.length - 1; i >= 0; i--) {
            m_rows.remove(selectedRows[i]);
        }
        fireTableDataChanged();
    }

    /**
     * Sets the table data from a map.
     *
     * @param map the map that contains the data to set.
     */
    public void setMap(final Map<String, String> map) {
        final List<R> rows = map.entrySet().stream().map(this::createRow).collect(Collectors.toList());
        Collections.sort(rows);
        m_rows = rows;
    }

    /**
     * Sets the table data from a {@link DerivableProperties} object.
     *
     * @param properties the {@link DerivableProperties} object that contains the data to set.
     */
    public void setProperties(final DerivableProperties properties) {
        if (!m_derivablePropertiesModel) {
            throw new UnsupportedOperationException("This table does not accept derivable property values.");
        }
        final List<R> rows = properties.entrySet().stream().map(this::createDerivableRow).collect(Collectors.toList());
        Collections.sort(rows);
        m_rows = rows;
    }

    /**
     * Sets the table data from a {@link Properties} object.
     *
     * @param properties the {@link Properties} object that contains the data to set.
     */
    public void setProperties(final Properties properties) {
        if (m_derivablePropertiesModel) {
            throw new UnsupportedOperationException("This table accepts only derivable property values.");
        }
        Objects.requireNonNull(properties, "properties");
        final List<R> rows = new ArrayList<>(properties.size());
        for (final Map.Entry<Object, Object> entry : properties.entrySet()) {
            final Object name = entry.getKey();
            final Object value = entry.getValue();
            if (name instanceof String && value instanceof String) {
                rows.add(createRow((String)name, (String)value));
            } else {
                throw new IllegalArgumentException("properties contains non-String key or value.");
            }
        }
        Collections.sort(rows);
        m_rows = rows;
        fireTableDataChanged();
    }

    @Override
    public void setValueAt(final Object value, final int row, final int column) {
        Objects.requireNonNull(value, "value");
        final R rowData = m_rows.get(row);
        if (column == INDEX_COLUMN_KEY) {
            rowData.setKey(processInputValue(value.toString()));
        } else if (column == m_valueColumnIndex) {
            rowData.setValue(processInputValue(value.toString()));
        } else if (column == m_typeColumnIndex && m_derivablePropertiesModel) {
            if (!(value instanceof ValueType)) {
                throw new IllegalArgumentException("value must be a " + ValueType.class.getTypeName() + " instance.");
            }
            rowData.setValueType((ValueType)value);
        } else {
            throw illegalColumnIndexArgumentException(column);
        }
        fireTableRowsUpdated(row, row);
    }

    /**
     * Processes a value before it is set as a property's name or value.
     * <p>
     * The default implementation {@linkplain String#trim() trims} the value.
     * </p>
     *
     * @param value the {@linkplain String string} value to process.
     * @return the processed value.
     */
    protected String processInputValue(final String value) {
        return value.trim();
    }

    /**
     * Creates a row for this table with data from a derivable property map entry.
     *
     * @param entry the map entry to get the data for the row from.
     * @return a {@link TableRowData} object of type {@code R}.
     */
    abstract R createDerivableRow(Map.Entry<String, DerivableProperties.Value> entry);

    /**
     * Creates an empty row for this table.
     *
     * @return a {@link TableRowData} object of type {@code R}.
     */
    abstract R createEmptyRow();

    /**
     * Creates a row for this table with data from a map entry.
     *
     * @param entry the map entry to get the data for the row from.
     * @return a {@link TableRowData} object of type {@code R}.
     */
    abstract R createRow(Map.Entry<String, String> entry);

    /**
     * Creates a row for this table with the specified property values.
     *
     * @param key the key of the property.
     * @param value the value of the property.
     * @return a {@link TableRowData} object of type {@code R}.
     */
    abstract R createRow(String key, String value);

    /**
     * Gets the row at {@code index}.
     *
     * @param index the index of the row.
     * @return a {@link TableRowData} object.
     */
    R getRow(final int index) {
        return m_rows.get(index);
    }

    /**
     * Gets the index of the type column.
     *
     * @return a column index, or {@code -1} if there is no type column.
     */
    int getTypeColumnIndex() {
        return m_typeColumnIndex;
    }

    /**
     * Gets the index of the value column.
     *
     * @return the index of the value column.
     */
    int getValueColumnIndex() {
        return m_valueColumnIndex;
    }

    private IllegalArgumentException illegalColumnIndexArgumentException(final int column) {
        final String message = String.format("Column index %s is out of range [0,%s)", column, getColumnCount());
        return new IllegalArgumentException(message);
    }
}
