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
package org.knime.database.node.io.reader.util;

import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTable;

import org.knime.core.data.DataType;
import org.knime.database.api.DBSession;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor_Kalla
 */
public class DBReaderTableMouseListener extends MouseAdapter {

    private DBTypeConverterRegistry m_dbTypeConverterRegistry;

    /**
     * {@inheritDoc}
     */
    @Override
    public void mousePressed(final MouseEvent ev) {
        createAndShowContextMenu(ev);
    }

    /**
     * @param dbTypeConverterRegistry - type converter registry from {@link DBSession}
     */
    public void setDbTypeConverterRegistry(final DBTypeConverterRegistry dbTypeConverterRegistry) {
        m_dbTypeConverterRegistry = dbTypeConverterRegistry;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void mouseReleased(final MouseEvent ev) {
        createAndShowContextMenu(ev);
    }

    private void createAndShowContextMenu(final MouseEvent ev) {
        if (ev.isPopupTrigger()) {
            JTable table = (JTable)ev.getSource();
            DBReaderTableModel tableModel = (DBReaderTableModel)table.getModel();
            final JPopupMenu menu = new JPopupMenu();
            menu.add(addSelectAllToMenu(table));
            menu.add(new JPopupMenu.Separator());
            menu.add(createSelectColumnsFromTypeSubMenu(table, tableModel));

            if (table.getSelectedRowCount() != 0) {
                menu.add(createSetColumnTypeMenu(table, tableModel));
            }

            menu.show(ev.getComponent(), ev.getX(), ev.getY());
        }
    }

    private JMenuItem addSelectAllToMenu(final JTable table) {
        final JMenuItem item = new JMenuItem("Select all");
        item.addActionListener(e -> {
            table.selectAll();
        });
        return item;
    }

    private JMenu createSelectColumnsFromTypeSubMenu(final JTable table, final DBReaderTableModel tableModel) {
        final JMenu subMenu = new JMenu("Select columns from type");

        // Store all data types used in the table and their corresponding row indexes
        Map<SQLType, List<Integer>> typeRowIdxMapping = new TreeMap<>();
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            DBReaderTableRow elem = tableModel.getElement(i);
            SQLType type = elem.getSqlType();
            List<Integer> indexes = typeRowIdxMapping.get(type);
            if (indexes == null) {
                indexes = new ArrayList<>();
                indexes.add(i);
                typeRowIdxMapping.put(type, indexes);
            } else {
                indexes.add(i);
            }
        }

        // Create menu items for all used data types and add their ActionListener
        for (Entry<SQLType, List<Integer>> entry : typeRowIdxMapping.entrySet()) {
            final JMenuItem item = new JMenuItem(entry.getKey().getName().toLowerCase());
            item.addActionListener((final ActionEvent e) -> {
                // Select all columns that has the corresponding type
                table.clearSelection();
                for (int idx : entry.getValue()) {
                    table.addRowSelectionInterval(idx, idx);
                }
            });
            subMenu.add(item);
        }

        return subMenu;
    }

    private JMenu createSetColumnTypeMenu(final JTable table, final DBReaderTableModel tableModel) {
        final JMenu subMenu = new JMenu("Set type to");

        List<SQLType> selectedSQLTypes = getSelectedSQLTypes(table, tableModel);
        List<DB2KNIMETypeConverterFactory> converterFactories =
            m_dbTypeConverterRegistry.getAvailableConverterFactories(selectedSQLTypes);

        for (DB2KNIMETypeConverterFactory converter : converterFactories) {
            DataType type = converter.getKNIMEType();
            final JMenuItem item = new JMenuItem(type.toString());
            item.addActionListener((final ActionEvent e) -> {
                for (final int row : table.getSelectedRows()) {
                    tableModel.setValueAt(converter.getID(), row, DBReaderTableModel.COLUMN_KNIME_TYPE_IDX);
                }
            });
            subMenu.add(item);
        }

        return subMenu;
    }

    private List<SQLType> getSelectedSQLTypes(final JTable table, final DBReaderTableModel tableModel) {
        int[] selectedRowsIndexes = table.getSelectedRows();

        List<SQLType> selectedSqlTypes = new ArrayList<>();
        for (int i = 0; i < selectedRowsIndexes.length; i++) {
            SQLType sqlType = tableModel.getElement(selectedRowsIndexes[i]).getSqlType();
            if (!selectedSqlTypes.contains(sqlType)) {
                selectedSqlTypes.add(sqlType);
            }
        }
        return selectedSqlTypes;
    }

}
