/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Nov 15, 2017 (Viktor_Buria): created
 */
package org.knime.database.node.connector.generic.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.swing.table.AbstractTableModel;

import org.knime.core.node.NodeLogger;

/**
 * Default implementation of {@link ParametersTableModel} for the parameter tabs of DB Connector node
 *
 * @author Viktor Buria, KNIME
 */
public abstract class AbstractParametersTableModel extends AbstractTableModel implements ParametersTableModel {

    private static final long serialVersionUID = -275927573720938068L;

    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractParametersTableModel.class);

    private static final int COLUMN_NAME = 0;

    private static final int COLUMN_VALUE = 1;

    private final String[] m_columnNames = {"Name", "Value"};

    private final Class<?>[] m_columnTypes = new Class[]{String.class, String.class};

    private List<TableRowData> m_rows = new ArrayList<>();

    /**
     * {@inheritDoc}
     */
    @Override
    public int getColumnCount() {
        return m_columnNames.length;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getColumnName(final int column) {
        return m_columnNames[column];
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getRowCount() {
        return m_rows.size();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> getColumnClass(final int column) {
        return m_columnTypes[column];
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getValueAt(final int row, final int column) {
        final TableRowData rowData = m_rows.get(row);
        switch (column) {
            case COLUMN_NAME:
                return rowData.getName();
            case COLUMN_VALUE:
                return rowData.getValue();
            default:
                throw new IllegalArgumentException(
                    String.format("Column index %s is out of range [0:%s)", column, getColumnCount()));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setValueAt(final Object value, final int row, final int column) {
        final TableRowData rowData = m_rows.get(row);
        switch (column) {
            case COLUMN_NAME:
                rowData.setName(value.toString());
                break;
            case COLUMN_VALUE:
                rowData.setValue(value.toString());
                break;
            default:
                throw new IllegalArgumentException(
                    String.format("Column index %s is out of range [0:%s)", column, getColumnCount()));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> getData() {
        return m_rows.stream()
            .collect(Collectors.toMap(TableRowData::getName, TableRowData::getValue, (key, nextKey) -> {
                LOGGER.debug(String.format("Duplicate key %s found! The first one will be chosen.", key));
                return key;
            }));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setData(final Map<String, String> parameters) {
        final List<TableRowData> rows = parameters.entrySet().stream()
            .map(entry -> new TableRowData(entry.getKey(), entry.getValue())).collect(Collectors.toList());
        reorderTableRows(rows);
        m_rows = rows;
    }

    /**
     * This method is defines an order of rows in a table.
     *
     * @param rows the TableRowData rows for reordering
     */
    protected void reorderTableRows(final List<TableRowData> rows) {
        Collections.sort(rows);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeRows(final int[] selectedRows) {
        List<Integer> rowsToRemove = Arrays.stream(selectedRows).mapToObj(Integer::valueOf)
            .sorted(Collections.reverseOrder()).collect(Collectors.toList());
        rowsToRemove.forEach(rowIndex -> m_rows.remove(rowIndex.intValue()));
        //redraw a table
        fireTableDataChanged();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void appendEmptyRow() {
        m_rows.add(new TableRowData("", ""));
        //redraw a table
        fireTableDataChanged();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getLastRowIndex() {
        return m_rows.size() - 1;
    }

    private static class TableRowData implements Comparable<TableRowData> {
        private String m_name;

        private String m_value;

        /**
         * @param name
         * @param value
         */
        public TableRowData(final String name, final String value) {
            this.m_name = name;
            this.m_value = value;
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

        /**
         * {@inheritDoc}
         */
        @Override
        public int compareTo(final TableRowData otherData) {
            return m_name.compareTo(otherData.getName());
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public int hashCode() {
            return Objects.hash(m_name, m_value);
        }

        /**
         * {@inheritDoc}
         */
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
            TableRowData other = (TableRowData)obj;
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

}
