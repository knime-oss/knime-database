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

import java.awt.event.ActionEvent;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.table.TableColumnModel;

import org.knime.base.data.aggregation.dialogutil.BooleanCellRenderer;

/**
 * Panel used to define key based on the name of the columns.
 *
 * @author Mor Kalla
 */
@Deprecated
public class NameBasedKeysPanel extends AbstractTablePanel {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_TITLE = "Dynamic Keys Settings";

    private static final int REGEX_SIZE = 45;

    private static final int PRIMARY_KEY_SIZE = 80;

    /**
     * Creates a new instance of NameBasedKeysPanel.
     *
     * @param key key used to store settings to NodeSettingsWO
     * @param config {@link DBTableCreatorConfiguration} to store all of the settings
     */
    public NameBasedKeysPanel(final String key, final DBTableCreatorConfiguration config) {
        this(key, config, null, null, null);
    }

    /**
     * Creates a new instance of NameBasedKeysPanel.
     *
     * @param key key used to store settings to NodeSettingsWO
     * @param config {@link DBTableCreatorConfiguration} to store all of the settings
     * @param addButtonText text of the add button
     * @param removeButtonText text of the remove button
     * @param removeAllButtonText text of the removeAll button
     */
    public NameBasedKeysPanel(final String key, final DBTableCreatorConfiguration config, final String addButtonText,
        final String removeButtonText, final String removeAllButtonText) {
        super(key, DEFAULT_TITLE, config, createTableModel(key, config), addButtonText, removeButtonText,
            removeAllButtonText);
    }

    private static NameBasedKeysPanelTableModel createTableModel(final String key,
        final DBTableCreatorConfiguration config) {
        return new NameBasedKeysPanelTableModel(NameBasedKeysElement.COLUMN_NAMES, NameBasedKeysElement.COLUMN_CLASSES,
            config.getRowElements(key));
    }

    @Override
    protected void adaptTableColumnModel(final TableColumnModel columnModel) {
        // Adapts column "Regex"
        int colIdx = NameBasedKeysElement.COLUMN_IDX_REGEX;
        columnModel.getColumn(colIdx)
            .setCellRenderer(new BooleanCellRenderer("Tick if the pattern is a regular expression"));
        columnModel.getColumn(colIdx).setMinWidth(REGEX_SIZE);
        columnModel.getColumn(colIdx).setMaxWidth(REGEX_SIZE);

        // Adapts column "Key Name"
        colIdx = NameBasedKeysElement.COLUMN_IDX_KEY_NAME;
        columnModel.getColumn(colIdx).setCellEditor(new NameCellEditor());

        // Adapts column "Primary Key"
        colIdx = NameBasedKeysElement.COLUMN_IDX_PRIMARY_KEY;
        columnModel.getColumn(colIdx).setCellEditor(new RadioButtonCellEditor());
        columnModel.getColumn(colIdx).setCellRenderer(new RadioButtonCellRenderer());
        columnModel.getColumn(colIdx).setMinWidth(PRIMARY_KEY_SIZE);
        columnModel.getColumn(colIdx).setMaxWidth(PRIMARY_KEY_SIZE);
    }

    @Override
    protected RowElement createRowElement() {
        return new NameBasedKeysElement(getNewIdentifierForColumn(NameBasedKeysElement.COLUMN_IDX_KEY_NAME));
    }

    @Override
    protected void createTablePopupMenu(final JPopupMenu menu) {
        menu.addSeparator();
        createToggleRegexMenu(menu);
        if (getTable().getSelectedRowCount() == 1) {
            createSetAsPrimaryKeyMenu(menu);
        }
    }

    @Override
    protected void createNoRowSelectedMenu(final JPopupMenu menu) {
        //overwrite if necessary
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
                final NameBasedKeysElement elem = (NameBasedKeysElement)getTableModel().getElement(row);
                getTableModel().setValueAt(Boolean.valueOf(!elem.isRegex()), row,
                    NameBasedKeysElement.COLUMN_IDX_REGEX);
            }
        });

        menu.add(item);
    }

    /**
     * Creates table pop up menu item to toggle primary key options for all selected items.
     *
     * @param menu the parent table pop up menu to attach the menu item
     */
    private void createSetAsPrimaryKeyMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("Toggle primary key option");
        item.addActionListener((final ActionEvent e) -> {
            togglePrimaryKey(getTable().getSelectedRow());
        });
        menu.add(item);
    }

}
