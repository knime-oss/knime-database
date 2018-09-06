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
 */
package org.knime.database.node.utility.tablecreator.util;

import java.sql.SQLType;
import java.util.List;

import org.knime.core.data.DataType;
import org.knime.database.agent.ddl.DBCreateTableTypeMapping;

/**
 * Table model for KNIME based mapping panel.
 *
 * @author Mor Kalla
 */
public class KNIMEBasedMappingPanelTableModel extends TableCreatorTableModel {

    private static final long serialVersionUID = -9162709744442352718L;

    private DBCreateTableTypeMapping m_dbCreateTableTypeMapping;

    /**
     * Creates new instances for KNIMEBasedMappingPanelTableModel.
     *
     * @param colNames column names of the table model
     * @param colClasses column classes of the table model
     * @param elements underlying data structure to hold the table model data
     */
    KNIMEBasedMappingPanelTableModel(final String[] colNames, final Class<?>[] colClasses,
        final List<RowElement> elements) {
        super(colNames, colClasses, elements);
    }

    @Override
    protected void setValue(final Object value, final int rowIndex, final int columnIndex) {
        if (value == null) {
            return;
        }
        final KNIMEBasedMappingElement elem = (KNIMEBasedMappingElement)getElement(rowIndex);
        switch (columnIndex) {
            case KNIMEBasedMappingElement.COLUMN_IDX_KNIME_TYPE:
                final DataType knimeType = (DataType)value;
                elem.setKnimeType(knimeType);
                final SQLType sqlType = m_dbCreateTableTypeMapping.getDefaultSQLTypeFromKnimeType(knimeType);
                final SQLTypeUI sqlTypeUI = new SQLTypeUI(sqlType, m_dbCreateTableTypeMapping.getType(sqlType));
                setValueAt(sqlTypeUI, rowIndex, KNIMEBasedMappingElement.COLUMN_IDX_SQL_TYPE);
                break;
            case KNIMEBasedMappingElement.COLUMN_IDX_SQL_TYPE:
                elem.setSqlType((SQLTypeUI)value);
                break;
            case KNIMEBasedMappingElement.COLUMN_IDX_NOT_NULL:
                elem.setNotNull((Boolean)value);
                break;
            default:
                break;
        }
    }

    @Override
    protected boolean isEditable(final int rowIndex, final int columnIndex) {
        return true;
    }

    /**
     * Sets the {@code DBTypeConverterRegistry} object.
     *
     * @param dbCreateTableTypeMapping the {@link DBCreateTableTypeMapping} instance
     */
    public void setDBCreateTableTypeMapping(final DBCreateTableTypeMapping dbCreateTableTypeMapping) {
        m_dbCreateTableTypeMapping = dbCreateTableTypeMapping;
    }

    @Override
    protected Object getValueAtRow(final int rowIndex, final int columnIndex) {
        final KNIMEBasedMappingElement elem = (KNIMEBasedMappingElement)getElement(rowIndex);
        switch (columnIndex) {
            case KNIMEBasedMappingElement.COLUMN_IDX_KNIME_TYPE:
                return elem.getKnimeType();
            case KNIMEBasedMappingElement.COLUMN_IDX_SQL_TYPE:
                return elem.getSqlType();
            case KNIMEBasedMappingElement.COLUMN_IDX_NOT_NULL:
                return elem.isNotNull();
            default:
                return null;
        }
    }

}
