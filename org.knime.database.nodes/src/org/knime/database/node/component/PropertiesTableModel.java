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
import java.util.Properties;
import java.util.stream.Collectors;

import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableModel;

/**
 * {@link TableModel} implementation for tables that contain a dynamic amount of rows with editable property keys and
 * values.
 *
 * @author Noemi Balassa
 * @author Viktor Buria
 */
public class PropertiesTableModel extends AbstractTableModel {
    private static class TableRowData implements Comparable<TableRowData> {
        private String m_name;

        private String m_value;

        /**
         * Constructs a {@link TableRowData} object with an {@linkplain String#isEmpty() empty} {@linkplain #getName()
         * name} and {@linkplain #getValue() value}.
         */
        TableRowData() {
            this("", "");
        }

        /**
         * Constructs a {@link TableRowData} object with the specified name and value.
         *
         * @param name the name of the row.
         * @param value the value of the row.
         */
        TableRowData(final String name, final String value) {
            this.m_name = Objects.requireNonNull(name, "name");
            this.m_value = Objects.requireNonNull(value, "value");
        }

        public String getName() {
            return m_name;
        }

        public void setName(final String name) {
            m_name = name;
        }

        public String getValue() {
            return m_value;
        }

        public void setValue(final String value) {
            m_value = value;
        }

        @Override
        public int compareTo(final TableRowData otherData) {
            return m_name.compareTo(otherData.getName());
        }

        @Override
        public int hashCode() {
            return Objects.hash(m_name, m_value);
        }

        @Override
        public boolean equals(final Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null) {
                return false;
            }
            if (getClass() != obj.getClass()) {
                return false;
            }
            final TableRowData other = (TableRowData)obj;
            if (m_name == null) {
                if (other.m_name != null) {
                    return false;
                }
            } else if (!m_name.equals(other.m_name)) {
                return false;
            }
            if (m_value == null) {
                if (other.m_value != null) {
                    return false;
                }
            } else if (!m_value.equals(other.m_value)) {
                return false;
            }
            return true;
        }

        @Override
        public String toString() {
            return "TableRowData [m_name=" + m_name + ", m_value=" + m_value + "]";
        }
    }

    private static final long serialVersionUID = 8250685292520666528L;

    private static final int INDEX_COLUMN_NAME = 0;

    private static final int INDEX_COLUMN_VALUE = 1;

    private static final String[] COLUMN_NAMES = {"Name", "Value"};

    private static final Class<?>[] COLUMN_TYPES = new Class[]{String.class, String.class};

    private static final int COUNT_COLUMNS = COLUMN_NAMES.length;

    private List<TableRowData> m_rows = new ArrayList<>();

    /**
     * Adds an empty row to the end of the table.
     */
    public void appendEmptyRow() {
        final int rowIndex = m_rows.size();
        m_rows.add(new TableRowData());
        fireTableRowsInserted(rowIndex, rowIndex);
    }

    @Override
    public Class<?> getColumnClass(final int column) {
        return COLUMN_TYPES[column];
    }

    @Override
    public int getColumnCount() {
        return COUNT_COLUMNS;
    }

    @Override
    public String getColumnName(final int column) {
        return COLUMN_NAMES[column];
    }

    /**
     * Gets the table data as a map.
     *
     * @return the table data as a map.
     */
    public Map<String, String> getMap() {
        return m_rows.stream().collect(Collectors.toMap(TableRowData::getName, TableRowData::getValue, (oldValue,
            newValue) -> {
            throw new IllegalStateException("Multiple values are present for the same key.");
        }));
    }

    /**
     * Gets the table data as a {@link Properties} object.
     *
     * @return the table data as a {@link Properties} object.
     */
    public Properties getProperties() {
        final Properties properties = new Properties();
        for (final TableRowData row : m_rows) {
            final String key = row.getName();
            if (properties.setProperty(key, row.getValue()) != null) {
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
        final TableRowData rowData = m_rows.get(row);
        switch (column) {
            case INDEX_COLUMN_NAME:
                return rowData.getName();
            case INDEX_COLUMN_VALUE:
                return rowData.getValue();
            default:
                throw illegalColumnIndexArgumentException(column);
        }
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
        final List<TableRowData> rows = map.entrySet().stream().map(entry -> new TableRowData(entry.getKey(), entry
            .getValue())).collect(Collectors.toList());
        Collections.sort(rows);
        m_rows = rows;
    }

    /**
     * Sets the table data from a {@link Properties} object.
     *
     * @param properties the {@link Properties} object that contains the data to set.
     */
    public void setProperties(final Properties properties) {
        Objects.requireNonNull(properties, "properties");
        final List<TableRowData> rows = new ArrayList<>(properties.size());
        for (final Map.Entry<Object, Object> entry : properties.entrySet()) {
            final Object name = entry.getKey();
            final Object value = entry.getValue();
            if (name instanceof String && value instanceof String) {
                rows.add(new TableRowData((String)name, (String)value));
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
        final TableRowData rowData = m_rows.get(row);
        switch (column) {
            case INDEX_COLUMN_NAME:
                rowData.setName(processInputValue(value.toString()));
                break;
            case INDEX_COLUMN_VALUE:
                rowData.setValue(processInputValue(value.toString()));
                break;
            default:
                throw illegalColumnIndexArgumentException(column);
        }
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

    private IllegalArgumentException illegalColumnIndexArgumentException(final int column) {
        final String message = String.format("Column index %s is out of range [0:%s)", column, getColumnCount());
        return new IllegalArgumentException(message);
    }
}
