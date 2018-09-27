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
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.table.TableColumnModel;

import org.knime.core.node.NodeSettingsWO;
import org.knime.database.agent.ddl.DBCreateTableTypeMapping;
import org.knime.database.dialect.DBColumn;

/**
 * Panel used to define column settings for table creator.
 *
 * @author Mor Kalla
 */
public class ColumnsPanel extends AbstractTablePanel {

    private static final long serialVersionUID = 1L;

    /**
     * Default title of this panel.
     */
    static final String DEFAULT_TITLE = "Columns";

    private static final int NOT_NULL_SIZE = 60;

    private SQLTypeCellEditor m_sqlTypeEditor;

    private DBCreateTableTypeMapping m_dbCreateTableTypeMapping;

    /**
     * Creates a new instance of ColumnsPanel.
     *
     * @param key key used to store settings to NodeSettingsWO
     * @param config {@link DBTableCreatorConfiguration} to store all of the settings
     */
    public ColumnsPanel(final String key, final DBTableCreatorConfiguration config) {
        this(key, config, null, null, null);
    }

    /**
     * Creates a new instance of ColumnsPanel.
     *
     * @param key the key used to store settings to {@link NodeSettingsWO}
     * @param config the {@link DBTableCreatorConfiguration} to store all of the settings
     * @param addButtonText the text of the add button
     * @param removeButtonText the text of the remove button
     * @param removeAllButtonText the text of the removeAll button
     */
    public ColumnsPanel(final String key, final DBTableCreatorConfiguration config, final String addButtonText,
        final String removeButtonText, final String removeAllButtonText) {
        super(key, DEFAULT_TITLE, config, createTableModel(key, config), addButtonText, removeButtonText,
            removeAllButtonText);
    }

    private static ColumnsPanelTableModel createTableModel(final String key, final DBTableCreatorConfiguration config) {
        return new ColumnsPanelTableModel(ColumnElement.COLUMN_NAMES, ColumnElement.COLUMN_CLASSES,
            config.getRowElements(key), config);
    }

    @Override
    protected void adaptTableColumnModel(final TableColumnModel columnModel) {
        final SQLTypeEditorContainer sqlTypeEditorContainer = getConfig().getSQLTypeEditorContainer();
        m_sqlTypeEditor = sqlTypeEditorContainer.getSqlTypeCellEditor(getKey(), SQLTypeCellEditor.NO_RELATED_COLUMN);

        // Adapts column "Column Type"
        columnModel.getColumn(ColumnElement.COLUMN_IDX_COLUMN_TYPE).setCellEditor(m_sqlTypeEditor);

        // Adapts column "Column Name"
        columnModel.getColumn(ColumnElement.COLUMN_IDX_COLUMN_NAME).setCellEditor(new NameCellEditor());
        columnModel.getColumn(ColumnElement.COLUMN_IDX_COLUMN_NAME).setCellRenderer(new ColumnNameCellRenderer());

        // Adapts column "Not Null"
        columnModel.getColumn(ColumnElement.COLUMN_IDX_NOT_NULL).setMinWidth(NOT_NULL_SIZE);
        columnModel.getColumn(ColumnElement.COLUMN_IDX_NOT_NULL).setMaxWidth(NOT_NULL_SIZE);

    }

    @Override
    protected void onRemoveAction() {
        final int[] selectedRows = getTable().getSelectedRows();

        if (!columnsInKeys(selectedRows)) {
            super.onRemoveAction();
        } else if (isUserConfirmedKeyDeleting()) {
            removeKeys(selectedRows);
            super.onRemoveAction();
        }
    }

    /**
     * Checks whether the columns in the given rows are used in keys definition.
     *
     * @param rows the selected rows in table
     * @return true if the columns in the selected rows are used in keys definition, otherwise false
     */
    private boolean columnsInKeys(final int[] rows) {
        for (int row : rows) {
            final ColumnElement elem = (ColumnElement)getTableModel().getElement(row);
            if (columnInKeys(elem.getDBColumn())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Helper method to check whether the given column is used as Key.
     *
     * @param column the column to check
     * @return true if the column is used as key, otherwise false
     */
    private boolean columnInKeys(final DBColumn column) {
        final List<RowElement> keyElems = getConfig().getRowElements(DBTableCreatorConfiguration.CFG_KEYS_SETTINGS);
        for (RowElement elem : keyElems) {
            if (((KeyElement)elem).getColumns().contains(column)) {
                return true;
            }
        }
        return false;
    }

    private boolean isUserConfirmedKeyDeleting() {
        final int answer = JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(getTable()),
            "Do you really want to remove the selected columns? \n"
                + "All keys that are associated with those columns will also be removed.",
            "Remove Columns Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }

    private void removeKeys(final int[] selectedRows) {
        final List<DBColumn> keysToRemove = IntStream.of(selectedRows)
            .mapToObj(rowIdx -> ((ColumnElement)getTableModel().getElement(rowIdx)).getDBColumn())
            .collect(Collectors.toList());
        removeKeysWithColumns(keysToRemove);
    }

    /**
     * Removes all keys that contain at least one column from the column collections.
     *
     * @param columns the {@link DBColumn}
     */
    void removeKeysWithColumns(final Collection<DBColumn> columns) {
        final List<RowElement> keysToRemove = new LinkedList<>();
        final List<RowElement> keyElems = getConfig().getRowElements(DBTableCreatorConfiguration.CFG_KEYS_SETTINGS);
        for (RowElement elem : keyElems) {
            for (DBColumn col : ((KeyElement)elem).getColumns()) {
                if (columns.contains(col)) {
                    keysToRemove.add(elem);
                }
            }
        }
        keyElems.removeAll(keysToRemove);
    }

    @Override
    protected void onRemoveAllAction() {
        final List<RowElement> keysElement = getConfig().getRowElements(DBTableCreatorConfiguration.CFG_KEYS_SETTINGS);
        if (keysElement.isEmpty()) {
            super.onRemoveAllAction();
        } else if (isUserConfirmedAllKeysDeleting()) {
            keysElement.clear();
            super.onRemoveAllAction();
        }
    }

    private boolean isUserConfirmedAllKeysDeleting() {
        final int answer = JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(getTable()),
            "Do you really want to remove all columns? \n" + "All keys will also be removed.",
            "Remove Columns Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }

    @Override
    protected RowElement createRowElement() {

        final SQLType sqlType = m_dbCreateTableTypeMapping.getDefaultType();
        final String sqlTypeString = m_dbCreateTableTypeMapping.getType(sqlType);

        return new ColumnElement(getNewIdentifierForColumn(ColumnElement.COLUMN_IDX_COLUMN_NAME),
            new SQLTypeUI(sqlType, sqlTypeString));
    }

    @Override
    public void onLoad() {
        if (getConfig().useDynamicSettings()) {
            setEnabledAddButton(false);
            setEnabledRemoveButton(false);
        } else {
            super.onLoad();
        }
    }

    @Override
    public void onLoadAndSetDBCreateTableTypeMapping(final DBCreateTableTypeMapping dbCreateTableTypeMapping,
        final String dbType) {
        m_dbCreateTableTypeMapping = dbCreateTableTypeMapping;
        super.onLoadAndSetDBCreateTableTypeMapping(dbCreateTableTypeMapping, dbType);
    }

    @Override
    protected void createNoRowAvailableMenu(final JPopupMenu menu) {
        super.createNoRowAvailableMenu(menu);
    }

    @Override
    protected void createTablePopupMenu(final JPopupMenu menu) {
        createNoRowSelectedMenu(menu);
        menu.addSeparator();
        createToggleNotNullMenu(menu);
        menu.addSeparator();
        createSetColumnTypeMenu(menu);
        createSetToNewTypeMenu(menu);
    }

    @Override
    protected void createNoRowSelectedMenu(final JPopupMenu menu) {
        createSelectColumnsFromTypeMenu(menu);
    }

    /**
     * Create pop up menu to select all items from the specified type.
     *
     * @param menu the parent pop up menu to attach the menu items
     */
    private void createSelectColumnsFromTypeMenu(final JPopupMenu menu) {
        final JMenu subMenu = new JMenu("Select columns from type");
        menu.add(subMenu);

        // Store all data types used in the table and their corresponding row indices
        final Map<String, List<Integer>> typeRowIdxMapping = new TreeMap<>();
        for (int i = 0; i < getTableModel().getRowCount(); i++) {
            final ColumnElement elem = (ColumnElement)getTableModel().getElement(i);
            final String type = elem.getSqlType().toString();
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
        for (Entry<String, List<Integer>> entry : typeRowIdxMapping.entrySet()) {
            final JMenuItem item = new JMenuItem(entry.getKey());
            item.addActionListener((final ActionEvent e) -> {
                // Select all columns that has the corresponding type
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
                final ColumnElement elem = (ColumnElement)getTableModel().getElement(row);
                getTableModel().setValueAt(!elem.isNotNull(), row, ColumnElement.COLUMN_IDX_NOT_NULL);
            }
        });

        menu.add(item);
    }

    /**
     * Creates pop up menu to set all selected items to the specified type.
     *
     * @param menu the parent pop up menu to attach the menu items
     */
    private void createSetColumnTypeMenu(final JPopupMenu menu) {
        final JMenu subMenu = new JMenu("Set type to");
        menu.add(subMenu);
        for (int i = 0; i < m_sqlTypeEditor.getSize(); i++) {
            final SQLTypeUI type = m_sqlTypeEditor.getElementAt(i);
            final JMenuItem item = new JMenuItem(type.toString());
            item.addActionListener((final ActionEvent e) -> {
                for (final int row : getTable().getSelectedRows()) {
                    getTableModel().setValueAt(type, row, ColumnElement.COLUMN_IDX_COLUMN_TYPE);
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
                    getTableModel().setValueAt(newType, row, ColumnElement.COLUMN_IDX_COLUMN_TYPE);
                }
            }
        });
        menu.add(item);
    }

}
