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

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashSet;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.session.DBSession;

/**
 * Abstract table panel for table creator node's tabs that implements {@code JPanel}.
 *
 * @author Mor Kalla
 */
abstract class AbstractTablePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractTablePanel.class);

    private static final String TEXT_ADD_BUTTON = "Add";

    private static final String TEXT_REMOVE_BUTTON = "Remove";

    private static final String TEXT_REMOVE_ALL_BUTTON = "Remove All";

    private final String m_key;

    private final String m_title;

    private final JTable m_table;

    private final JButton m_addButton;

    private final JButton m_removeButton;

    private final JButton m_removeAllButton;

    private final TableCreatorTableModel m_tableModel;

    private final DBTableCreatorConfiguration m_config;

    /**
     * Creates a new instance of AbstractTablePanel.
     *
     * @param key the key of the table panel
     * @param title the title of the table panel
     * @param config the {@link DBTableCreatorConfiguration} for the table creator node
     * @param tableModel the {@link TableModel} for the table
     * @param addButtonText the text of the add button
     * @param removeButtonText the text of the remove button
     * @param removeAllButtonText the text of the remove all button
     */
    AbstractTablePanel(final String key, final String title, final DBTableCreatorConfiguration config,
        final TableCreatorTableModel tableModel, final String addButtonText, final String removeButtonText,
        final String removeAllButtonText) {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("Key must not be empty");
        }

        if (title == null || title.isEmpty()) {
            throw new IllegalArgumentException("Title must not be empty");
        }

        setLayout(new BorderLayout());
        m_key = key;
        m_title = title;
        m_config = config;
        m_tableModel = tableModel;
        m_table = new JTable(m_tableModel);
        m_table.setFillsViewportHeight(true);
        m_table.getTableHeader().setReorderingAllowed(false);

        m_table.addMouseListener(new TableListener());
        final JScrollPane scrollPane = new JScrollPane(m_table);

        final JPanel buttonsPanel = new JPanel(new FlowLayout());
        m_addButton = new JButton(StringUtils.defaultIfBlank(addButtonText, TEXT_ADD_BUTTON));
        m_addButton.addActionListener((final ActionEvent e) -> {
            onAdd();
        });

        m_removeButton = new JButton(StringUtils.defaultIfBlank(removeButtonText, TEXT_REMOVE_BUTTON));
        m_removeButton.addActionListener((final ActionEvent e) -> {
            onRemove();
        });

        m_removeAllButton = new JButton(StringUtils.defaultIfBlank(removeAllButtonText, TEXT_REMOVE_ALL_BUTTON));
        m_removeAllButton.addActionListener((final ActionEvent e) -> {
            onRemoveAll();
        });

        buttonsPanel.add(m_addButton);
        buttonsPanel.add(m_removeButton);
        buttonsPanel.add(m_removeAllButton);

        add(scrollPane, BorderLayout.CENTER);
        add(buttonsPanel, BorderLayout.SOUTH);

        adaptTableColumnModel(getTable().getColumnModel());

    }

    /**
     * Revalidates table.
     */
    public void revalidateTable() {
        m_table.revalidate();
    }

    /**
     * Gets the key of this panel.
     *
     * @return the key of this table panel
     */
    protected String getKey() {
        return m_key;
    }

    /**
     * Gets the title of this panel.
     *
     * @return the title of this panel
     */
    public String getTitle() {
        return m_title;
    }

    /**
     * Gets the configuration of the table creator node.
     *
     * @return the configuration
     */
    protected DBTableCreatorConfiguration getConfig() {
        return m_config;
    }

    /**
     * Gets the panel's table.
     *
     * @return the underlying {@link JTable} component
     */
    protected JTable getTable() {
        return m_table;
    }

    /**
     * Gets the table model.
     *
     * @return the {@link TableModel} object
     */
    protected TableCreatorTableModel getTableModel() {
        return m_tableModel;
    }

    /**
     * Returns a new identifier of the given column.
     *
     * @param columnIndex index of the column
     * @return a new identifier of the given column
     */
    protected String getNewIdentifierForColumn(final int columnIndex) {

        final Set<String> nameHash = new HashSet<>();
        for (int idx = 0; idx < getTableModel().getRowCount(); idx++) {
            final String name = getTableModel().getValueAt(idx, columnIndex).toString();
            nameHash.add(name);
        }

        int idx = 1;
        final String prefix = DBTableCreatorConfiguration.getPrefix(m_key);
        String newIdentifier = prefix + idx;
        while (!nameHash.add(newIdentifier)) {
            newIdentifier = prefix + (++idx);
        }

        return newIdentifier;
    }

    /**
     * Stop all cell editing of the table.
     *
     * @throws InvalidSettingsException if the settings are invalid
     */
    protected void stopCellEditing() throws InvalidSettingsException {
        if (getTable().isEditing() && getTable().getCellEditor() != null) {
            final boolean success = getTable().getCellEditor().stopCellEditing();
            if (!success) {
                throw new InvalidSettingsException("Some settings are invalid. Please check it again.");
            }
        }
    }

    /**
     * Adds a new row element to the table.
     *
     * @param element the element to add
     */
    protected void addRowElement(final RowElement element) {
        if (element == null) {
            return;
        }

        getTableModel().add(element);
        highlightRow(getTableModel().getRowCount() - 1);

        if (!isEnabledRemoveButton()) {
            setEnabledRemoveButton(true);
        }
    }

    /**
     * Highlights the row on the given index.
     *
     * @param index index of the row to highlight
     */
    private void highlightRow(final int index) {
        if (index > -1) {
            final ListSelectionModel selectionModel = getTable().getSelectionModel();
            if (selectionModel != null) {
                selectionModel.setSelectionInterval(index, index);
                getTable().scrollRectToVisible(new Rectangle(getTable().getCellRect(index, 0, true)));
            }
        }
    }

    /**
     * Invokes actions if the add button is clicked.
     */
    private void onAdd() {
        try {
            stopCellEditing();
        } catch (InvalidSettingsException ex) {
            LOGGER.debug(ex.getMessage());
        }

        onAddAction();
    }

    /**
     * Invokes actions if the add button is clicked. Subclass should override this method if another action is needed.
     */
    protected void onAddAction() {
        final RowElement elem = createRowElement();
        addRowElement(elem);
    }

    /**
     * Invokes actions if the remove button is clicked.
     */
    private void onRemove() {
        try {
            stopCellEditing();
        } catch (InvalidSettingsException ex) {
            LOGGER.debug(ex.getMessage());
        }

        onRemoveAction();
    }

    /**
     * Invokes actions if the remove button is clicked. Subclass should override this method if another action is
     * needed.
     */
    protected void onRemoveAction() {
        final int[] selectedRows = getTable().getSelectedRows();
        getTableModel().remove(selectedRows);
        if (getTableModel().isEmpty()) {
            setEnabledRemoveButton(false);
        } else if (selectedRows.length == 1) {
            final int idx = selectedRows[0];
            if (idx == 0) {
                highlightRow(idx);
            } else {
                highlightRow(idx - 1);
            }
        } else {
            highlightRow(getTableModel().getRowCount() - 1);
        }
    }

    /**
     * Invokes actions if the removeAll button is clicked.
     */
    private void onRemoveAll() {
        try {
            stopCellEditing();
        } catch (InvalidSettingsException ex) {
            LOGGER.debug(ex.getMessage());
        }

        onRemoveAllAction();
    }

    /**
     * Invokes actions if the removeAll button is clicked. Subclass should override this method if another action is
     * needed.
     */
    protected void onRemoveAllAction() {
        getTableModel().removeAll();
        setEnabledRemoveButton(false);
    }

    /**
     * Enables or disables the add button.
     *
     * @param isEnabled <code>true</code> if the add button should be enabled, otherwise <code>false</code>
     */
    public void setEnabledAddButton(final boolean isEnabled) {
        m_addButton.setEnabled(isEnabled);
    }

    /**
     * Enables or disables the remove and removeAll button.
     *
     * @param isEnabled <code>true</code> if the remove and removeAll button should be enabled, otherwise
     *            <code>false</code>
     */
    public void setEnabledRemoveButton(final boolean isEnabled) {
        m_removeButton.setEnabled(isEnabled);
        m_removeAllButton.setEnabled(isEnabled);
    }

    /**
     * Sets the tooltip text for add and remove buttons.
     *
     * @param text the text of the tooltip
     */
    public void addTooltipForButtons(final String text) {
        m_addButton.setToolTipText(text);
        m_removeButton.setToolTipText(text);
        m_removeAllButton.setToolTipText(text);
    }

    /**
     * Removes the tooltip for add and remove buttons.
     */
    public void removeTooltipFromButtons() {
        m_addButton.setToolTipText(null);
        m_removeButton.setToolTipText(null);
        m_removeAllButton.setToolTipText(null);
    }

    /**
     * Gets {@code true} if the add button is enabled.
     *
     * @return {@code true} if the add button is enabled, otherwise {@code false}
     */
    protected boolean isEnabledAddButton() {
        return m_addButton.isEnabled();
    }

    /**
     * Gets {@code true} if the remove button is enabled.
     *
     * @return {@code true} if the remove and removeAll button is enabled, otherwise {@code false}
     */
    protected boolean isEnabledRemoveButton() {
        return m_removeButton.isEnabled() && m_removeAllButton.isEnabled();
    }

    /**
     * Returns true it the table is empty.
     *
     * @return true if the table is empty, otherwise false
     */
    protected boolean isEmpty() {
        return getTableModel().isEmpty();
    }

    /**
     * Returns the number of rows in the table.
     *
     * @return the number of rows in the table
     */
    protected int getRowCount() {
        return getTableModel().getRowCount();
    }

    /**
     * Adapts the table column model.
     *
     * @param columnModel the column model to adapt
     */
    protected abstract void adaptTableColumnModel(TableColumnModel columnModel);

    /**
     * Creates a new row element.
     *
     * @return a new row element
     */
    protected abstract RowElement createRowElement();

    /**
     * Invokes actions if the table is clicked.
     *
     * @param ev the {@link MouseEvent} for the on click event
     */
    protected void onClick(final MouseEvent ev) {

    }

    /**
     * Creates menu items for the given pop up menu.
     *
     * @param menu the pop up menu to be created
     */
    protected abstract void createTablePopupMenu(JPopupMenu menu);

    /**
     * Creates menu items for the given pop up menu if no row is selected.
     *
     * @param menu the pop up menu to attach the menu items
     */
    protected abstract void createNoRowSelectedMenu(JPopupMenu menu);

    /**
     * Actions invoked during load.
     */
    public void onLoad() {
        if (getTableModel().isEmpty()) {
            setEnabledRemoveButton(false);
        } else {
            setEnabledRemoveButton(true);
        }
    }

    /**
     * Actions invoked during load with @{DBTypeConverterRegistry}.
     *
     * @param dbTypeConverterRegistry the {@link DBTypeConverterRegistry} instance
     * @param dbType the name of the database type from {@link DBSession}
     *
     */
    public void onLoadAndSetDBTypeConverterRegistry(final DBTypeConverterRegistry dbTypeConverterRegistry,
        final String dbType) {
        getConfig().getSQLTypeEditorContainer().loadSettingsForSqlEditor(dbTypeConverterRegistry, dbType);
        onLoad();
    }

    /**
     * Actions invoked during save.
     *
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void onSave() throws InvalidSettingsException {
        stopCellEditing();
        getConfig().getSQLTypeEditorContainer().saveSettingsForSqlEditor();
    }

    /**
     * Creates pop up menu item to select all columns in the table.
     *
     * @param menu the pop up menu to attach the menu items
     */
    private JPopupMenu addSelectAllToMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("Select all");
        item.addActionListener(e -> {
            getTable().selectAll();
        });
        menu.add(item);
        return menu;
    }

    /**
     * Creates pop up menu item if no row is available.
     *
     * @param menu the pop up menu to attach the menu items
     */
    protected void createNoRowAvailableMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("No row is available");
        item.setEnabled(false);
        menu.add(item);
    }

    /**
     * Creates pop up menu item if not editable.
     *
     * @param menu the pop up menu to attach the menu items
     */
    protected void createNotEditableMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("Not editable");
        item.setEnabled(false);
        menu.add(item);
    }

    /**
     * A listener class to handle user clicks.
     */
    protected class TableListener extends MouseAdapter {

        @Override
        public void mouseClicked(final MouseEvent ev) {
            onClick(ev);
        }

        @Override
        public void mousePressed(final MouseEvent ev) {
            createAndShowContextMenu(ev);
        }

        @Override
        public void mouseReleased(final MouseEvent ev) {
            createAndShowContextMenu(ev);
        }

        /**
         * Shows context menu depending on the data in the table.
         *
         * @param ev a {@link MouseEvent} that triggers the context menu
         */
        private void createAndShowContextMenu(final MouseEvent ev) {
            if (ev.isPopupTrigger()) {
                final JPopupMenu menu = new JPopupMenu();

                if (getConfig().useDynamicSettings()) {
                    createNotEditableMenu(menu);
                } else if (getTableModel().isEmpty()) {
                    createNoRowAvailableMenu(menu);
                } else if (isNoRowSelected()) {
                    addSelectAllToMenu(menu);
                    createNoRowSelectedMenu(menu);
                } else {
                    addSelectAllToMenu(menu);
                    createTablePopupMenu(menu);
                }

                menu.show(ev.getComponent(), ev.getX(), ev.getY());
            }
        }

        private boolean isNoRowSelected() {
            return getTable().getSelectedRowCount() == 0;
        }
    }

    /**
     * A helper method to set a key as primary key and on the same time set other keys as unique. Only one primary key
     * is allowed.
     *
     * @param index the index of the key to set as primary key
     */
    protected void togglePrimaryKey(final int index) {
        if (isPrimaryKeyActive(index)) {
            setPrimaryKeyValueByRowIndex(index, false);
        } else {
            activateSelectedIndexAndDisableOthers(index);
        }
    }

    private Boolean isPrimaryKeyActive(final int index) {
        return (Boolean)getTableModel().getValueAt(index, KeyElement.COLUMN_IDX_PRIMARY_KEY);
    }

    private void activateSelectedIndexAndDisableOthers(final int index) {
        for (int i = 0; i < getTableModel().getRowCount(); i++) {
            final boolean primaryKeyValue = (i == index);
            setPrimaryKeyValueByRowIndex(i, primaryKeyValue);
        }
    }

    private void setPrimaryKeyValueByRowIndex(final int idx, final boolean value) {
        getTableModel().setValueAt(value, idx, KeyElement.COLUMN_IDX_PRIMARY_KEY);
    }

}
