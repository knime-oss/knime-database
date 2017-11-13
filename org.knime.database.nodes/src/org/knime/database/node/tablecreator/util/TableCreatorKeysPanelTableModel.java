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
 *   2017. nov. 13. (Mor_Kalla): created
 */
package org.knime.database.node.tablecreator.util;

import java.util.List;
import java.util.Set;

/**
 *
 * @author Mor_Kalla
 */
public class TableCreatorKeysPanelTableModel extends TableCreatorTableModel {

    private final DBTableCreatorConfiguration m_config;

    private static final long serialVersionUID = -7732321107684604998L;

    /**
     * @param colNames
     * @param colClasses
     * @param elements
     */
    TableCreatorKeysPanelTableModel(final String[] colNames, final Class<?>[] colClasses,
        final List<RowElement> elements, final DBTableCreatorConfiguration config) {
        super(colNames, colClasses, elements);
        m_config = config;
    }

    @SuppressWarnings("unchecked")
    @Override
    protected void setValue(final Object value, final int rowIndex, final int columnIndex) {
        if (value == null) {
            return;
        }

        KeyElement elem = (KeyElement)getElement(rowIndex);
        switch (columnIndex) {
            case KeyElement.KEY_NAME_IDX:
                elem.setName(value.toString());
                break;
            case KeyElement.KEY_COLUMNS_IDX:
                elem.setColumnElements((Set<ColumnElement>)value);
                break;
            case KeyElement.PRIMARY_KEY_IDX:
                elem.setPrimaryKey((Boolean)value);
                break;
            default:
                break;
        }

    }

    @Override
    protected boolean isEditable(final int rowIndex, final int columnIndex) {
        if (m_config.useDynamicSettings()) {
            return false;
        }
        switch (columnIndex) {
            case KeyElement.KEY_NAME_IDX:
                return true;
            case KeyElement.KEY_COLUMNS_IDX:
                return false;
            case KeyElement.PRIMARY_KEY_IDX:
                return true;
            default:
                return false;
        }
    }

    @Override
    protected Object getValueAtRow(final int rowIndex, final int columnIndex) {
        KeyElement elem = (KeyElement)getElement(rowIndex);
        switch (columnIndex) {
            case KeyElement.KEY_NAME_IDX:
                return elem.getName();
            case KeyElement.KEY_COLUMNS_IDX:
                return elem.getColumnsString();
            case KeyElement.PRIMARY_KEY_IDX:
                return elem.isPrimaryKey();
            default:
                break;
        }
        return null;
    }

}
