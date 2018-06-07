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
 *   Dec 8, 2017 (Viktor_Buria): created
 */
package org.knime.database.node.component.typeconverter;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import org.apache.commons.lang3.Validate;

/**
 * A Type Converter's table model
 *
 * @author Viktor Buria, KNIME
 * @param <T> a type for conversion
 */
public class TypeConverterTableModel<T> extends AbstractTableModel {

    private static final long serialVersionUID = -5711997120002836902L;

    private static final int COLUMNS_COUNT = 3;

    /**
     * Index of name column
     */
    private static final int COLUMN_NAME_IDX = 0;

    /**
     * Index of type column
     */
    public static final int COLUMN_TYPE_IDX = 1;

    /**
     * Index of converter to type column
     */
    public static final int COLUMN_CONVERT_TO_TYPE_IDX = 2;

    private final String[] m_colNames;

    private List<TypeConverterTableRow<T>> m_rows = new ArrayList<>();

    /**
     * Constructor
     *
     * @param colNames the column names to display
     */
    public TypeConverterTableModel(final String[] colNames) {
        Validate.notEmpty(colNames, "colNames must not be null or empty");
        if (colNames.length != COLUMNS_COUNT) {
            throw new IllegalArgumentException(
                String.format("Column names should have exactly %s elements", COLUMNS_COUNT));
        }

        m_colNames = colNames;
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
    public int getColumnCount() {
        return m_colNames.length;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getColumnName(final int columnIdx) {
        return m_colNames[columnIdx];
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isCellEditable(final int rowIndex, final int columnIndex) {
        return columnIndex == COLUMN_CONVERT_TO_TYPE_IDX;
    }

    /**
     * @param rows the m_elements to set
     */
    public void updateRows(final List<TypeConverterTableRow<T>> rows) {
        this.m_rows = rows;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setValueAt(final Object value, final int rowIndex, final int columnIndex) {
        if (value == null) {
            return;
        }
        final TypeConverterTableRow<T> elem = getElement(rowIndex);

        if (columnIndex == COLUMN_CONVERT_TO_TYPE_IDX) {
            final String typeConverterId = (String)value;
            elem.setTypeConverterId(typeConverterId);
        }

        fireTableCellUpdated(rowIndex, columnIndex);
    }

    /**
     * Returns element at the specified index
     *
     * @param row index of the element to return
     * @return element at the specified index
     */
    public TypeConverterTableRow<T> getElement(final int row) {
        if (row < 0 || getRowCount() <= row) {
            throw new IllegalArgumentException("Invalid row index: " + row);
        }
        return m_rows.get(row);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getValueAt(final int row, final int column) {
        final TypeConverterTableRow<T> rowData = m_rows.get(row);
        switch (column) {
            case COLUMN_NAME_IDX:
                return rowData.getName();
            case COLUMN_TYPE_IDX:
                return rowData.getType();
            case COLUMN_CONVERT_TO_TYPE_IDX:
                return rowData.getTypeConverterId();
            default:
                throw new IllegalArgumentException(
                    String.format("Column index %s is out of range [0:%s)", column, getColumnCount()));
        }
    }

}
