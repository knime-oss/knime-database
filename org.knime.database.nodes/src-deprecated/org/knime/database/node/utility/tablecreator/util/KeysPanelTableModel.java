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

package org.knime.database.node.utility.tablecreator.util;

import java.util.List;
import java.util.Set;

/**
 * Table model for keys panel.
 *
 * @author Mor Kalla
 */
@Deprecated
public class KeysPanelTableModel extends TableCreatorTableModel {

    private final DBTableCreatorConfiguration m_config;

    private static final long serialVersionUID = -7732321107684604998L;

    /**
     * Creates new instances for KeysPanelTableModel.
     *
     * @param colNames column names of the table model
     * @param colClasses column classes of the table model
     * @param elements underlying data structure to hold the table model data
     * @param config the {@link DBTableCreatorConfiguration} object to store settings
     */
    KeysPanelTableModel(final String[] colNames, final Class<?>[] colClasses, final List<RowElement> elements,
        final DBTableCreatorConfiguration config) {
        super(colNames, colClasses, elements);
        m_config = config;
    }

    @SuppressWarnings("unchecked")
    @Override
    protected void setValue(final Object value, final int rowIndex, final int columnIndex) {
        if (value == null) {
            return;
        }

        final KeyElement elem = (KeyElement)getElement(rowIndex);
        switch (columnIndex) {
            case KeyElement.COLUMN_IDX_KEY_NAME:
                elem.setName(value.toString());
                break;
            case KeyElement.COLUMN_IDX_KEY_COLUMNS:
                elem.setColumnElements((Set<ColumnElement>)value);
                break;
            case KeyElement.COLUMN_IDX_PRIMARY_KEY:
                elem.setPrimaryKey((Boolean)value);
                break;
            default:
                break;
        }

    }

    @Override
    protected boolean isEditable(final int rowIndex, final int columnIndex) {
        return !m_config.useDynamicSettings()
            && (columnIndex == KeyElement.COLUMN_IDX_KEY_NAME || columnIndex == KeyElement.COLUMN_IDX_PRIMARY_KEY);
    }

    @Override
    protected Object getValueAtRow(final int rowIndex, final int columnIndex) {
        final KeyElement elem = (KeyElement)getElement(rowIndex);
        switch (columnIndex) {
            case KeyElement.COLUMN_IDX_KEY_NAME:
                return elem.getName();
            case KeyElement.COLUMN_IDX_KEY_COLUMNS:
                return elem.getColumnsString();
            case KeyElement.COLUMN_IDX_PRIMARY_KEY:
                return elem.isPrimaryKey();
            default:
                break;
        }
        return null;
    }

}
