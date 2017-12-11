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
 *   2017. nov. 29. (Mor_Kalla): created
 */
package org.knime.database.node.io.writer.util;

import static org.knime.database.node.io.converter.TypeSelectorTableModel.COLUMN_CONVERT_TO_TYPE_IDX;

import java.awt.event.ActionEvent;
import java.sql.SQLType;
import java.util.List;
import java.util.stream.IntStream;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JTable;

import org.knime.core.data.DataType;
import org.knime.database.node.io.converter.TypeSelectorTableMouseListener;
import org.knime.database.node.io.converter.TypeSelectorTableRow;
import org.knime.database.types.KNIME2DBTypeConverterFactory;

/**
 *
 * @author Mor_Kalla
 */
public class DBWriterTableMouseListener extends TypeSelectorTableMouseListener<DBWriterTableModel> {

    @Override
    protected String getTypeName(final DBWriterTableModel tableModel, final int rowId) {
        TypeSelectorTableRow<DataType> row = tableModel.getElement(rowId);
        return row.getType().getName();
    }

    @Override
    protected JMenu fillSetColumnTypeMenu(final JMenu menu, final JTable table, final DBWriterTableModel tableModel) {
        DataType[] selectedSQLTypes = getSelectedDataTypes(table, tableModel);
        List<KNIME2DBTypeConverterFactory> converterFactories =
            m_typeConverterRegistry.getAvailableConverterFactories(selectedSQLTypes);

        for (KNIME2DBTypeConverterFactory converter : converterFactories) {
            SQLType type = converter.getSQLType();
            final JMenuItem item = new JMenuItem(type.toString());
            item.addActionListener((final ActionEvent e) -> {
                for (final int row : table.getSelectedRows()) {
                    tableModel.setValueAt(converter.getID(), row, COLUMN_CONVERT_TO_TYPE_IDX);
                }
            });
            menu.add(item);
        }

        return menu;
    }

    private DataType[] getSelectedDataTypes(final JTable table, final DBWriterTableModel tableModel) {
        int[] selectedRowsIndexes = table.getSelectedRows();

        return IntStream.of(selectedRowsIndexes).mapToObj(rowIndex -> tableModel.getElement(rowIndex).getType())
            .distinct().toArray(DataType[]::new);
    }

}
