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
import java.util.List;

import javax.swing.table.AbstractTableModel;

import org.knime.core.data.DataType;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.impl.TypeConverterUtil;
import org.knime.database.metadata.model.DBColumn;

/**
 *
 * @author Mor_Kalla
 */
public class TableReaderTableModel extends AbstractTableModel {


    private static final long serialVersionUID = 1L;

    public final static int COLUMN_NAME = 0;

    public final static int COLUMN_SQL_TYPE = 1;

    public final static int COLUMN_KNIME_TYPE = 2;

    private final static String[] m_colNames = new String[]{"Database Column Name", "Database Type", "KNIME Type"};

    private final static Class<?>[] m_classes = new Class<?>[]{String.class, String.class, DataType.class};

    private List<TableRowData> m_elements = new ArrayList<>();

    /**
     * Creates a new instance of TableCreatorTableModel
     *
     */
    public TableReaderTableModel() {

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
        TableRowData elem = getElement(rowIndex);

        if (columnIndex == COLUMN_KNIME_TYPE) {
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
    protected TableRowData getElement(final int row) {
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
        final TableRowData rowData = m_elements.get(row);
        switch (column) {
            case COLUMN_NAME:
                return rowData.getName();
            case COLUMN_SQL_TYPE:
                return rowData.getSqlType();
            case COLUMN_KNIME_TYPE:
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

        List<TableRowData> elements = new ArrayList<>();
        DBColumn[] dbColumns = dbDataObject.getDBTableSpec().getColumns();

        for (int i=0;i<dbColumns.length;i++) {
            String name = dbColumns[i].getName();
            SQLType sqlType = dbColumns[i].getColumnType();
            String sqlTypeString = dbColumns[i].getColumnTypeName();
            DataType dataType = typeConverterUtil.getDefaultDataType(sqlType);
            TableRowData element = new TableRowData(name,sqlTypeString,dataType);
            elements.add(element);
        }

        m_elements = elements;
    }

    private static class TableRowData implements Comparable<TableRowData> {

        private String m_name;

        private String m_sqlType;

        private DataType m_knimeType;

        /**
         * @param name
         * @param sqlType
         * @param knimeType
         */
        public TableRowData(final String name, final String sqlType, final DataType knimeType) {
            super();
            m_name = name;
            m_sqlType = sqlType;
            m_knimeType = knimeType;
        }

        /**
         * @return the name
         */
        public String getName() {
            return m_name;
        }

        /**
         * @return the sqlType
         */
        public String getSqlType() {
            return m_sqlType;
        }

        /**
         * @return the knimeType
         */
        public DataType getKnimeType() {
            return m_knimeType;
        }

        /**
         * @param knimeType the knimeType to set
         */
        public void setKnimeType(final DataType knimeType) {
            m_knimeType = knimeType;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String toString() {
            return "TableRowData [m_name=" + m_name + ", m_sqlType=" + m_sqlType + ", m_knimeType=" + m_knimeType + "]";
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public int compareTo(final TableRowData otherData) {
            return m_name.compareTo(otherData.getName());
        }
    }


}
