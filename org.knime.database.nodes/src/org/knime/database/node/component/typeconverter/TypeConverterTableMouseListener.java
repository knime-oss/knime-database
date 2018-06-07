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

import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTable;

/**
 * Type Converter pop-up menu implementation
 *
 * @author Viktor Buria
 */
class TypeConverterTableMouseListener<T, CT> extends MouseAdapter {

    private TypeConverterHelper<T, CT> m_typeConverterHelper;

    /**
     * Constructor
     *
     * @param typeConverterHelper a helper interface to provide an implementation of type specific operations
     */
    TypeConverterTableMouseListener(final TypeConverterHelper<T, CT> typeConverterHelper) {
        m_typeConverterHelper = typeConverterHelper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void mousePressed(final MouseEvent ev) {
        createAndShowContextMenu(ev);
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
            final JTable table = (JTable)ev.getSource();
            @SuppressWarnings("unchecked")
            final TypeConverterTableModel<T> tableModel = (TypeConverterTableModel<T>)table.getModel();

            final JPopupMenu menu = new JPopupMenu();
            menu.add(addSelectAllToMenu(table));
            menu.add(new JPopupMenu.Separator());
            menu.add(createSelectColumnsFromTypeSubMenu(table, tableModel));

            if (table.getSelectedRowCount() != 0) {
                menu.add(m_typeConverterHelper.fillConvertToTypeMenu(new JMenu("Set type to"), table, tableModel));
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

    private JMenu createSelectColumnsFromTypeSubMenu(final JTable table, final TypeConverterTableModel<T> tableModel) {
        final JMenu subMenu = new JMenu("Select columns from type");

        // Store all data types used in the table and their corresponding row indexes
        final Map<String, List<Integer>> typeRowIdxMapping = new TreeMap<>();
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            final String typeName = tableModel.getElement(i).getType().getName();

            List<Integer> indexes = typeRowIdxMapping.get(typeName);
            if (indexes == null) {
                indexes = new ArrayList<>();
                indexes.add(i);
                typeRowIdxMapping.put(typeName, indexes);
            } else {
                indexes.add(i);
            }
        }

        // Create menu items for all used data types and add their ActionListener
        for (Entry<String, List<Integer>> entry : typeRowIdxMapping.entrySet()) {
            final JMenuItem item = new JMenuItem(entry.getKey().toLowerCase());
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

}
