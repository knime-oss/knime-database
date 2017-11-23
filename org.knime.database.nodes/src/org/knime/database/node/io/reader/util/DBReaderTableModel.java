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
 *   2017. nov. 20. (Mor_Kalla): created
 */
package org.knime.database.node.io.reader.util;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.table.AbstractTableModel;

import org.knime.core.data.DataType;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.impl.TypeConverterUtil;
import org.knime.database.metadata.model.DBColumn;

/**
 *
 * @author Mor_Kalla
 */
public class DBReaderTableModel extends AbstractTableModel {


    private static final long serialVersionUID = 1L;

    public final static String COLUMN_NAME = "name";

    public final static String COLUMN_SQL_TYPE = "sqlType";

    public final static String COLUMN_KNIME_TYPE = "knimeType";

    public final static int COLUMN_NAME_IDX = 0;

    public final static int COLUMN_SQL_TYPE_IDX = 1;

    public final static int COLUMN_KNIME_TYPE_IDX = 2;

    private final static String[] m_colNames = new String[]{"Database Column Name", "Database Type", "KNIME Type"};

    private final static Class<?>[] m_classes = new Class<?>[]{String.class, String.class, DataType.class};

    private  Map<String, DefaultCellEditor>  m_cellEditors;

    private List<DBReaderTableRow> m_elements = new ArrayList<>();

    /**
     * Creates a new instance of TableCreatorTableModel
     *
     */
    public DBReaderTableModel() {

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isCellEditable(final int rowIndex, final int columnIndex) {
        return columnIndex == COLUMN_KNIME_TYPE_IDX;
    }


    /**
     * @return the cellEditors
     */
    public Map<String, DefaultCellEditor> getCellEditors() {
        return m_cellEditors;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getRowCount() {
        return m_elements.size();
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
    public void setValueAt(final Object value, final int rowIndex, final int columnIndex) {
        if (value == null) {
            return;
        }
        DBReaderTableRow elem = getElement(rowIndex);

        if (columnIndex == COLUMN_KNIME_TYPE_IDX) {
            DataType knimeType = (DataType)value;
            elem.setKnimeType(knimeType);
        }
    }

    /**
     * Returns element at the specified index
     *
     * @param row index of the element to return
     * @return element at the specified index
     */
    protected DBReaderTableRow getElement(final int row) {
        if (row < 0 || getRowCount() <= row) {
            throw new IllegalArgumentException("Invalid row index: " + row);
        }
        return m_elements.get(row);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getValueAt(final int row, final int column) {
        final DBReaderTableRow rowData = m_elements.get(row);
        switch (column) {
            case COLUMN_NAME_IDX:
                return rowData.getName();
            case COLUMN_SQL_TYPE_IDX:
                return rowData.getSqlType();
            case COLUMN_KNIME_TYPE_IDX:
                return rowData.getKnimeType();
            default:
                throw new IllegalArgumentException(
                    String.format("Column index %s is out of range [0:%s)", column, getColumnCount()));
        }
    }

    /**
     * @param dbDataObject
     * @param typeConverterUtil
     */
    public void loadData(final DBDataObject dbDataObject, final TypeConverterUtil typeConverterUtil) {

        List<DBReaderTableRow> elements = new ArrayList<>();
        Map<String, DefaultCellEditor>  cellEditors = new HashMap<>();
        DBColumn[] dbColumns = dbDataObject.getDBTableSpec().getColumns();

        for (int i=0;i<dbColumns.length;i++) {
            String name = dbColumns[i].getName();
            SQLType sqlType = dbColumns[i].getColumnType();
            String sqlTypeString = dbColumns[i].getColumnTypeName();
            DataType dataType = typeConverterUtil.getDefaultDataType(sqlType);
            DBReaderTableRow element = new DBReaderTableRow(name,sqlTypeString,dataType);

            if (!cellEditors.containsKey(sqlTypeString)) {
                List<DataType> dataTypes = typeConverterUtil.getDataTypes(sqlType);

                JComboBox<DataType> comboBox = new JComboBox<>(dataTypes.toArray(new DataType[dataTypes.size()]));
                cellEditors.put(sqlTypeString, new DBReaderCellEditor(comboBox));
            }

            elements.add(element);
        }

        m_elements = elements;
        m_cellEditors = cellEditors;
    }

}
