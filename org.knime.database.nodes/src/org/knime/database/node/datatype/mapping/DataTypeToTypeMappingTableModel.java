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
 *   May 31, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.datatype.mapping;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import javax.swing.Icon;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.util.SharedIcons;

/**
 * {@link TableModel} implementation for tables that contain data-type-to-data-type mappings.
 *
 * @author Noemi Balassa
 */
public class DataTypeToTypeMappingTableModel extends AbstractTableModel {

    /**
     * The name for columns that contain KNIME types.
     */
    public static final String COLUMN_NAME_KNIME_TYPE = "KNIME Type";

    /**
     * The name for columns that contain destination types to map to.
     */
    public static final String COLUMN_NAME_MAPPING = "Mapping";

    private static final long serialVersionUID = -8158308888664271752L;

    private static final Icon ICON_DELETE_ROW = SharedIcons.DELETE_TRASH.get();

    /**
     * The index of the column that contains the <em>add row</em> header and <em>delete row</em> cells.
     */
    private final int m_deleteColumnIndex;

    private final String[] m_columnHeaderNames;

    private final int m_columnCount;

    private final List<Object[]> m_rows = new ArrayList<>();

    /**
     * Checks that {@code value} is not {@code null} or <em>blank</em>.
     *
     * @param value the value to check.
     * @param name the name identifying {@code value} to construct messages with if an exception needs to be thrown.
     * @return {@code value}.
     * @throws IllegalArgumentException if {@code value} is <em>blank</em>.
     * @throws NullPointerException if {@code value} is {@code null}.
     */
    protected static String requireNonBlank(final String value, final String name) {
        if (StringUtils.isBlank(Objects.requireNonNull(value, name))) {
            throw new IllegalArgumentException(name + " must not be blank.");
        }
        return value;
    }

    /**
     * Constructs a {@link DataTypeToTypeMappingTableModel}.
     */
    public DataTypeToTypeMappingTableModel() {
        this(COLUMN_NAME_KNIME_TYPE, COLUMN_NAME_MAPPING);
    }

    /**
     * Constructs a {@link DataTypeToTypeMappingTableModel}.
     *
     * @param columnNames the names of the columns before the last, <em>add/delete rows</em> column.
     */
    public DataTypeToTypeMappingTableModel(final String... columnNames) {
        int columnCount = columnNames.length;
        for (int i = 0; i < columnCount; i++) {
            requireNonBlank(columnNames[i], "columnNames[" + i + ']');
        }
        // The last column is used for adding and deleting rows.
        m_deleteColumnIndex = columnCount;
        ++columnCount;
        m_columnHeaderNames = Arrays.copyOf(columnNames, columnCount);
        m_columnCount = columnCount;
    }

    /**
     * Appends a new row to the end of the tabular data.
     */
    public void addRow() {
        addRow(new String[]{"", ""});
    }

    @Override
    public Class<?> getColumnClass(final int columnIndex) {
        // TODO (AP-8822): Use something better than Object.
        return columnIndex == m_deleteColumnIndex ? Icon.class : Object.class;
    }

    @Override
    public int getColumnCount() {
        return m_columnCount;
    }

    @Override
    public String getColumnName(final int column) {
        return m_columnHeaderNames[column];
    }

    @Override
    public int getRowCount() {
        return m_rows.size();
    }

    @Override
    public Object getValueAt(final int rowIndex, final int columnIndex) {
        return columnIndex == m_deleteColumnIndex ? ICON_DELETE_ROW : m_rows.get(rowIndex)[columnIndex];
    }

    /**
     * Gets the possible values for a cell at {@code columnIndex} and {@code rowIndex}.
     *
     * @param rowIndex the row whose possible values are to be queried.
     * @param columnIndex the column whose possible values are to be queried.
     * @return the list of possible values at the specified cell.
     */
    public List<Object> getValuesAt(final int rowIndex, final int columnIndex) {
        // TODO (AP-8822): Replace with real values.
        switch (columnIndex) {
            case 0:
                return Arrays.asList("I", "D", "Image");
            case 1:
                return Arrays.asList("Double", "Double (default)", "blob", "VARCHAR");
            default:
                throw new IllegalArgumentException("columnIndex is out of range [0,1]: " + columnIndex);
        }
    }

    @Override
    public boolean isCellEditable(final int rowIndex, final int columnIndex) {
        return columnIndex != m_deleteColumnIndex;
    }

    /**
     * Gets whether a custom value can be entered into a cell at {@code rowIndex} and {@code columnIndex}.
     * <p>
     * This property has meaning for cells that {@linkplain #getValuesAt have a collection of possible values} to choose
     * from.
     * </p>
     *
     * @param rowIndex the row of the cell.
     * @param columnIndex the column of the cell.
     * @return {@code true} iff it is allowed the enter a custom value into the cell.
     */
    public boolean isCustomValueAllowed(final int rowIndex, final int columnIndex) {
        return false;
    }

    /**
     * Removes the row at the specified index.
     *
     * @param index the index of the row to be removed.
     */
    public void removeRow(final int index) {
        m_rows.remove(index);
        fireTableRowsDeleted(index, index);
    }

    @Override
    public void setValueAt(final Object value, final int rowIndex, final int columnIndex) {
        final Object[] row = m_rows.get(rowIndex);
        final Object[] updatedRow = update(row, value, columnIndex);
        if (updatedRow != row) {
            m_rows.set(rowIndex, updatedRow);
        }
    }

    /**
     * Appends a new row to the end of the tabular data.
     *
     * @param row the row to append.
     */
    void addRow(final Object[] row) {
        final int index = m_rows.size();
        m_rows.add(row);
        fireTableRowsInserted(index, index);
    }

    /**
     * Updates {@code row} with {@code value} at {@code columnIndex}.
     *
     * @param row the row data to update.
     * @param value the value to update the row with.
     * @param columnIndex the column to update.
     * @return the updated row data.
     */
    Object[] update(final Object[] row, final Object value, final int columnIndex) {
        row[columnIndex] = value instanceof String ? (String)value : "";
        return row;
    }

    /**
     * Gets the index of the column that contains the <em>add row</em> header and <em>delete row</em> cells.
     *
     * @return a column index; {@code -1} if there is no <em>add/delete rows</em> column in this table.
     */
    int getDeleteColumnIndex() {
        return m_deleteColumnIndex;
    }

}
