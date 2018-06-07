/*
 * ------------------------------------------------------------------------
 *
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
 * ---------------------------------------------------------------------
 *
 * History
 *   2018. jan. 17. (Mor Kalla): created
 */
package org.knime.database.node.manipulation.groupby.dialog;

import java.util.Collection;
import java.util.LinkedList;
import java.util.List;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.ListCellRenderer;

import org.knime.base.data.aggregation.dialogutil.AbstractAggregationPanel;
import org.knime.base.data.aggregation.dialogutil.AggregationFunctionRow;
import org.knime.base.data.aggregation.dialogutil.AggregationTableModel;
import org.knime.core.data.DataType;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.database.aggregation.AggregationFunction;
import org.knime.core.node.port.database.aggregation.AggregationFunctionProvider;
import org.knime.database.function.aggregation.DBAggregationFunction;

/**
 * Abstract class for UI aggregation panels.
 *
 * @author Mor Kalla
 * @param <F> the {@link AggregationFunction} the row contains
 * @param <T> the {@link AggregationTableModel} implementation to work with
 * @param <R> the {@link AggregationFunctionRow} implementation to work with
 * @param <L> the class of the list elements the user can choose from
 */
public abstract class AbstractDBAggregationPanel<F extends AggregationFunction,
                                                 T extends DBAggregationTableModel<F, R>,
                                                 R extends AggregationFunctionRow<?>,
                                                 L extends Object>
    extends AbstractAggregationPanel<T, R, L> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractDBAggregationPanel.class);

    /**
     * Constructor for AbstractDBAggregationPanel.
     *
     * @param title the title for the panel
     * @param listTitle the title for list from which the user can choose
     * @param cellRenderer the {@link ListCellRenderer}
     * @param tableTitle the title of the table
     * @param tableModel the table model that extends {@link DBAggregationTableModel}
     */
    protected AbstractDBAggregationPanel(final String title, final String listTitle,
        final ListCellRenderer<? super L> cellRenderer, final String tableTitle, final T tableModel) {
        super(title, listTitle, cellRenderer, tableTitle, tableModel);
    }

    @Override
    protected JPopupMenu createTablePopupMenu() {
        final JPopupMenu menu = new JPopupMenu();
        final JMenuItem invalidRowsMenu = createInvalidRowsSelectionMenu();
        if (invalidRowsMenu != null) {
            menu.add(invalidRowsMenu);
            menu.addSeparator();
        }
        createColumnSelectionMenu(menu);
        menu.addSeparator();
        createAggregationSection(menu);
        return menu;
    }

    /**
     * Defines what should be in the given menu.
     *
     * @param menu the {@link JPopupMenu} to append the column selection section
     */
    protected abstract void createColumnSelectionMenu(JPopupMenu menu);

    /**
     * Adds the type selection to the given menu.
     * <p>
     * This section allows the user to select all rows that are compatible to the chosen data type at once.
     *
     * @param menu the {@link JPopupMenu} to append sub menus
     */
    protected void createSelectColumnsBasedOnType(final JPopupMenu menu) {
        final Collection<DataType> existingTypes = getAllPresentTypes();

        if (isSubMenuNeeded(existingTypes)) {
            addSubMenuForTypes(menu, existingTypes);
        } else {
            addTypesToMenu(menu, existingTypes);
        }

        final Collection<Integer> numericIdxs = getTableModel().getCompatibleRowIndices(DoubleCell.TYPE);
        addSelectBasedOnTypesByIndexesIfAny(menu, numericIdxs, "Select all numerical columns");

        final Collection<Integer> nonNumericIdxs = getTableModel().getNotCompatibleRowIndices(DoubleCell.TYPE);
        addSelectBasedOnTypesByIndexesIfAny(menu, nonNumericIdxs, "Select all non-numerical columns");

    }

    private boolean isSubMenuNeeded(final Collection<DataType> existingTypes) {
        return existingTypes.size() >= 3;
    }

    private void addTypesToMenu(final JPopupMenu menu, final Collection<DataType> existingTypes) {
        for (final DataType type : existingTypes) {
            if (type == DoubleCell.TYPE || type == StringCell.TYPE) {
                continue;
            }
            final JMenuItem selectCompatible = new JMenuItem("Select " + type.toString() + " columns");
            selectCompatible.addActionListener(e -> selectCompatibleRows(type));
            menu.add(selectCompatible);
        }
    }

    private void addSubMenuForTypes(final JPopupMenu menu, final Collection<DataType> existingTypes) {
        final JMenu menuItem = new JMenu("Select all...");
        final JMenuItem supportedMenu = menu.add(menuItem);
        for (final DataType type : existingTypes) {
            if (type == DoubleCell.TYPE) {
                continue;
            }
            final JMenuItem selectCompatible = new JMenuItem(type.toString() + " columns");
            selectCompatible.addActionListener(e -> selectCompatibleRows(type));
            supportedMenu.add(selectCompatible);
        }
    }

    private void addSelectBasedOnTypesByIndexesIfAny(final JPopupMenu menu, final Collection<Integer> indexes,
        final String menuTitle) {

        if (indexes != null && !indexes.isEmpty()) {
            final JMenuItem menuItem = createMenuItemThatSelectAllIndexes(indexes, menuTitle);
            menu.add(menuItem);
        }

    }

    private JMenuItem createMenuItemThatSelectAllIndexes(final Collection<Integer> indexes, final String menuTitle) {
        final JMenuItem menuItem = new JMenuItem(menuTitle);
        menuItem.addActionListener(e -> updateSelection(indexes));
        return menuItem;
    }

    /**
     * Adds select all menu item to the given menu.
     *
     * @param menu the {@link JPopupMenu} to add select all menu item
     */
    protected void addSelectAllMenuItem(final JPopupMenu menu) {
        final JMenuItem selectAll = new JMenuItem("Select all columns");
        selectAll.addActionListener(e -> getTable().selectAll());
        menu.add(selectAll);
    }

    /**
     * Gets all data types with at least one row in the table.
     *
     * @return all {@link DataType}s with at least one row in the table
     */
    protected abstract Collection<DataType> getAllPresentTypes();

    /**
     * Adds the aggregation method section to the given menu.
     * <p>
     * This section allows the user to set an aggregation method for all selected columns.
     *
     * @param menu the {@link JPopupMenu} to append the aggregation section
     */
    protected void createAggregationSection(final JPopupMenu menu) {
        if (getSelectedRows().length <= 0) {
            final JMenuItem noneSelected = new JMenuItem("Select a column to change method");
            noneSelected.setEnabled(false);
            menu.add(noneSelected);
            return;
        }

        final List<DBAggregationFunction> methodList = getAggregationFunctionsForPopUpMenu();

        for (final DBAggregationFunction method : methodList) {
            final JMenuItem methodItem = new JMenuItem(method.getLabel());
            methodItem.setToolTipText(method.getDescription());
            methodItem.addActionListener(e -> changeAggregationMethod(method.getId()));
            menu.add(methodItem);
        }
    }

    /**
     * Gets the aggregation function list.
     *
     * @return the aggregation function list for pop up menu
     */
    protected abstract List<DBAggregationFunction> getAggregationFunctionsForPopUpMenu();

    /**
     * Changes the aggregation method of all selected rows to the method with the given label.
     *
     * @param methodId the label of the aggregation method
     */
    protected void changeAggregationMethod(final String methodId) {

        final int[] selectedRows = getSelectedRows();
        final AggregationFunctionProvider<F> provider = getTableModel().getAggregationFunctionProvider();
        if (provider != null) {
            getTableModel().setAggregationFunction(selectedRows, provider.getFunction(methodId));
            final Collection<Integer> idxs = new LinkedList<>();
            for (final int i : selectedRows) {
                idxs.add(Integer.valueOf(i));
            }
            updateSelection(idxs);
        } else {
            LOGGER.error("Aggregation function provider should not be null");
        }
    }

    /**
     * Selects all rows that are compatible with the given data type.
     *
     * @param type the {@link DataType} to check for compatibility
     */
    protected void selectCompatibleRows(final DataType type) {
        final Collection<Integer> idxs = getTableModel().getCompatibleRowIndices(type);
        updateSelection(idxs);
    }

}
