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

/**
 *
 * @author Mor_Kalla
 */
public class TableCreatorNameBasedKeysPanelTableModel extends TableCreatorTableModel {


    private static final long serialVersionUID = -7682729127945360386L;

    /**
     * @param colNames
     * @param colClasses
     * @param elements
     */
    TableCreatorNameBasedKeysPanelTableModel(final String[] colNames, final Class<?>[] colClasses, final List<RowElement> elements) {
        super(colNames, colClasses, elements);
    }

    @Override
    protected void setValue(final Object aValue, final int rowIndex, final int columnIndex) {
        if (aValue == null) {
            return;
        }
        NameBasedKeysElement elem = (NameBasedKeysElement)getElement(rowIndex);
        switch (columnIndex) {
            case NameBasedKeysElement.NAME_PATTERN_IDX:
                elem.setNamePattern(aValue.toString());
                break;
            case NameBasedKeysElement.REGEX_IDX:
                elem.setRegex((Boolean)aValue);
                break;
            case NameBasedKeysElement.KEY_NAME_IDX:
                elem.setKeyName(aValue.toString());
                break;
            case NameBasedKeysElement.PRIMARY_KEY_IDX:
                elem.setPrimaryKey((Boolean)aValue);
                break;
            default:
                break;
        }
    }

    @Override
    protected boolean isEditable(final int rowIndex, final int columnIndex) {
        return true;
    }

    @Override
    protected Object getValueAtRow(final int rowIndex, final int columnIndex) {
        NameBasedKeysElement elem = (NameBasedKeysElement)getElement(rowIndex);
        switch (columnIndex) {
            case NameBasedKeysElement.NAME_PATTERN_IDX:
                return elem.getNamePattern();
            case NameBasedKeysElement.REGEX_IDX:
                return elem.isRegex();
            case NameBasedKeysElement.KEY_NAME_IDX:
                return elem.getKeyName();
            case NameBasedKeysElement.PRIMARY_KEY_IDX:
                return elem.isPrimaryKey();
            default:
                return null;
        }
    }

}
