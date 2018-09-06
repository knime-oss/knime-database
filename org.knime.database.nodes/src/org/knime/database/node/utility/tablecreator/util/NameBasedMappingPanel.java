/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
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

import java.awt.event.ActionEvent;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.table.TableColumnModel;

import org.knime.base.data.aggregation.dialogutil.BooleanCellRenderer;
import org.knime.database.agent.ddl.DBCreateTableTypeMapping;

/**
 * Panel used to map columns to SQL data types based on the name of the columns.
 *
 * @author Mor Kalla
 */
public class NameBasedMappingPanel extends AbstractTablePanel {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_TITLE = "Name-Based SQL Type Mapping";

    private static final int REGEX_SIZE = 45;

    private static final int NOT_NULL_SIZE = 60;

    private SQLTypeCellEditor m_sqlTypeEditor;

    private DBCreateTableTypeMapping m_dbCreateTableTypeMapping;

    /**
     * Creates a new instance of NameBasedMappingPanel.
     *
     * @param key key used to store settings to NodeSettingsWO
     * @param config {@link DBTableCreatorConfiguration} to store all of the settings
     */
    public NameBasedMappingPanel(final String key, final DBTableCreatorConfiguration config) {
        this(key, config, null, null, null);
    }

    /**
     * Creates a new instance of NameBasedMappingPanel.
     *
     * @param key key used to store settings to NodeSettingsWO
     * @param config {@link DBTableCreatorConfiguration} to store all of the settings
     * @param addButtonText text of the add button
     * @param removeButtonText text of the remove button
     * @param removeAllButtonText text of the removeAll button
     */
    public NameBasedMappingPanel(final String key, final DBTableCreatorConfiguration config, final String addButtonText,
        final String removeButtonText, final String removeAllButtonText) {
        super(key, DEFAULT_TITLE, config, createTableModel(key, config), addButtonText, removeButtonText,
            removeAllButtonText);
    }

    private static NamedBasedPanelTableModel createTableModel(final String key,
        final DBTableCreatorConfiguration config) {
        return new NamedBasedPanelTableModel(NameBasedMappingElement.COLUMN_NAMES,
            NameBasedMappingElement.COLUMN_CLASSES, config.getRowElements(key));
    }

    @Override
    protected void adaptTableColumnModel(final TableColumnModel columnModel) {

        final SQLTypeEditorContainer sqlTypeEditorContainer = getConfig().getSQLTypeEditorContainer();
        m_sqlTypeEditor = sqlTypeEditorContainer.getSqlTypeCellEditor(DBTableCreatorConfiguration.CFG_COLUMNS_SETTINGS,
            SQLTypeCellEditor.NO_RELATED_COLUMN);

        // Adapts column "SQL Type"
        columnModel.getColumn(NameBasedMappingElement.COLUMN_IDX_SQL_TYPE).setCellEditor(m_sqlTypeEditor);

        // Adapts column "Regex"
        int colIdx = NameBasedMappingElement.COLUMN_IDX_REGEX;
        columnModel.getColumn(colIdx)
            .setCellRenderer(new BooleanCellRenderer("Tick if the pattern is a regular expression"));
        columnModel.getColumn(colIdx).setMinWidth(REGEX_SIZE);
        columnModel.getColumn(colIdx).setMaxWidth(REGEX_SIZE);

        // Adapts column "Not Null"
        colIdx = NameBasedMappingElement.COLUMN_IDX_NOT_NULL;
        columnModel.getColumn(colIdx)
            .setCellRenderer(new BooleanCellRenderer("Tick if the columns that match the pattern should be not null"));
        columnModel.getColumn(colIdx).setMinWidth(NOT_NULL_SIZE);
        columnModel.getColumn(colIdx).setMaxWidth(NOT_NULL_SIZE);

    }

    @Override
    protected RowElement createRowElement() {
        final SQLType defaultType = m_dbCreateTableTypeMapping.getDefaultType();
        final String defaultTypeString = m_dbCreateTableTypeMapping.getType(defaultType);

        return new NameBasedMappingElement(NameBasedMappingElement.DEFAULT_NAME_PATTERN,
            NameBasedMappingElement.DEFAULT_IS_REGEX, new SQLTypeUI(defaultType, defaultTypeString),
            NameBasedMappingElement.DEFAULT_NOT_NULL);
    }

    @Override
    public void onLoadAndSetDBCreateTableTypeMapping(final DBCreateTableTypeMapping dbCreateTableTypeMapping,
        final String dbType) {
        m_dbCreateTableTypeMapping = dbCreateTableTypeMapping;
        super.onLoadAndSetDBCreateTableTypeMapping(dbCreateTableTypeMapping, dbType);
    }

    @Override
    protected void createTablePopupMenu(final JPopupMenu menu) {
        createNoRowSelectedMenu(menu);
        menu.addSeparator();
        createToggleRegexMenu(menu);
        createToggleNotNullMenu(menu);
        menu.addSeparator();
        createSetToTypeMenu(menu);
        createSetToNewTypeMenu(menu);
    }

    @Override
    protected void createNoRowSelectedMenu(final JPopupMenu menu) {
        createSelectPatternsMapTo(menu);
    }

    /**
     * Creates pop up menu to select all patterns that map to a specified type.
     *
     * @param menu the parent pop up menu to attach the menu items
     */
    private void createSelectPatternsMapTo(final JPopupMenu menu) {
        final JMenu subMenu = new JMenu("Select patterns map to");
        menu.add(subMenu);

        // Store all data types used in the table and their corresponding row indices
        final Map<String, List<Integer>> typeRowIdxMapping = new TreeMap<>();
        for (int i = 0; i < getTableModel().getRowCount(); i++) {
            final NameBasedMappingElement elem = (NameBasedMappingElement)getTableModel().getElement(i);
            //TODO check this
            final String type = elem.getSqlType().toString();
            List<Integer> indices = typeRowIdxMapping.get(type);
            if (indices == null) {
                indices = new ArrayList<>();
                indices.add(i);
                typeRowIdxMapping.put(type, indices);
            } else {
                indices.add(i);
            }
        }

        // Create menu items for all used data types and add their ActionListener
        for (Entry<String, List<Integer>> entry : typeRowIdxMapping.entrySet()) {
            final JMenuItem item = new JMenuItem(entry.getKey());
            item.addActionListener((final ActionEvent e) -> {
                // Select all patterns that map to the specified type
                getTable().clearSelection();
                for (int idx : entry.getValue()) {
                    getTable().addRowSelectionInterval(idx, idx);
                }
            });
            subMenu.add(item);
        }
    }

    /**
     * Creates pop up menu item to toggle not null options for all selected items.
     *
     * @param menu the parent pop up menu to attach the menu item
     */
    private void createToggleNotNullMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("Toggle not null options");
        item.addActionListener((final ActionEvent e) -> {
            for (final int row : getTable().getSelectedRows()) {
                final NameBasedMappingElement elem = (NameBasedMappingElement)getTableModel().getElement(row);
                getTableModel().setValueAt(!elem.isNotNull(), row, NameBasedMappingElement.COLUMN_IDX_NOT_NULL);
            }
        });

        menu.add(item);
    }

    /**
     * Creates pop up menu item to toggle regex options for all selected items.
     *
     * @param menu the parent pop up menu to attach the menu item
     */
    private void createToggleRegexMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("Toggle regex options");
        item.addActionListener((final ActionEvent e) -> {
            for (final int row : getTable().getSelectedRows()) {
                final NameBasedMappingElement elem = (NameBasedMappingElement)getTableModel().getElement(row);
                getTableModel().setValueAt(!elem.isRegex(), row, NameBasedMappingElement.COLUMN_IDX_REGEX);
            }
        });

        menu.add(item);
    }

    /**
     * Creates pop up menu to set all selected items to the specified type.
     *
     * @param menu the parent pop up menu to attach the menu items
     */
    private void createSetToTypeMenu(final JPopupMenu menu) {
        final JMenu subMenu = new JMenu("Set type to");
        menu.add(subMenu);
        for (int i = 0; i < m_sqlTypeEditor.getSize(); i++) {
            final SQLTypeUI type = m_sqlTypeEditor.getElementAt(i);
            final JMenuItem item = new JMenuItem(type.toString());
            item.addActionListener((final ActionEvent e) -> {
                for (final int row : getTable().getSelectedRows()) {
                    getTableModel().setValueAt(type, row, NameBasedMappingElement.COLUMN_IDX_SQL_TYPE);
                }
            });
            subMenu.add(item);
        }

    }

    /**
     * Creates pop up menu to set all selected items to a newly created type.
     *
     * @param menu the parent pop up menu to attach the menu item
     */
    private void createSetToNewTypeMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("Set to a new type");
        item.addActionListener((final ActionEvent e) -> {
            // Shows an input dialog to allow user to input a new type
            String newType =
                JOptionPane.showInputDialog(menu, "Enter a new type: ", "Create New Type", JOptionPane.PLAIN_MESSAGE);

            if (newType == null) {
                // Do nothing, the user click cancel button
            } else if (newType.isEmpty()) {
                // Type cannot be empty, show error dialog
                JOptionPane.showMessageDialog(menu, "Type cannot be empty", "Error: Empty Type",
                    JOptionPane.ERROR_MESSAGE);
            } else { // Everything is okay, set to new type
                newType = newType.trim();
                m_sqlTypeEditor.addElement(new SQLTypeUI(newType));

                for (final int row : getTable().getSelectedRows()) {
                    getTableModel().setValueAt(newType, row, NameBasedMappingElement.COLUMN_IDX_SQL_TYPE);
                }
            }
        });
        menu.add(item);
    }

}
