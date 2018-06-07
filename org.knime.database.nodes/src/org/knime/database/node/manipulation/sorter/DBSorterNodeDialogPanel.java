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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.sorter;

import java.awt.Color;
import java.awt.Dimension;
import java.util.List;
import java.util.Vector;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSpinner.NumberEditor;
import javax.swing.SpinnerNumberModel;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.dialect.SortOrder;

/**
 * This panel holds sub panels consisting of {@code DBSortItemPanel}.
 *
 * @see DBSortItemPanel
 * @author Mor Kalla
 */
class DBSorterNodeDialogPanel extends JPanel {

    private static final long serialVersionUID = -1757898824881266019L;

    private static final int DEFAULT_SORT_ITEM_COUNT = 3;

    /**
     * The entry in the JComboBox for not sorting a column.
     */
    public static final DataColumnSpec NOSORT =
        new DataColumnSpecCreator("- DO NOT SORT -", DataType.getType(DataCell.class)).createSpec();

    private Vector<DBSortItemPanel> m_components;

    private DataTableSpec m_spec;

    /**
     * Constructs a new empty JPanel.
     */
    DBSorterNodeDialogPanel() {
        final BoxLayout boxLayout = new BoxLayout(this, BoxLayout.Y_AXIS);
        super.setLayout(boxLayout);
        m_components = new Vector<DBSortItemPanel>();
    }

    /**
     * Updates this panel based on the {@code DataTableSpec}, the list of columns to include and the corresponding
     * sorting order.
     *
     * @param spec the {@link DataTableSpec} from the input port
     * @param sortColumns the columns to sort
     * @param sortOrders the sorting orders
     */
    void update(final DataTableSpec spec, final List<String> sortColumns, final SortOrder[] sortOrders) {

        m_spec = spec;
        super.removeAll();
        m_components.removeAllElements();

        if (spec == null) {
            return;
        }

        addSortItemsToComponents(spec, sortColumns, sortOrders);

        final Box buttonbox = Box.createHorizontalBox();
        buttonbox.setBorder(BorderFactory.createTitledBorder("Add columns"));

        final JSpinner spinner = createSpinner();

        final JButton addSortItemButton = new JButton("new columns");
        addSortItemButton.setEnabled(spinner.isEnabled());
        addSortItemButton.addActionListener(l -> buttonAction(spinner));

        buttonbox.add(spinner);
        buttonbox.add(Box.createHorizontalStrut(10));
        buttonbox.add(addSortItemButton);
        super.add(buttonbox);
        revalidate();
    }

    private void addSortItemsToComponents(final DataTableSpec spec, final List<String> sortColumns,
        final SortOrder[] sortOrders) {
        final Vector<DataColumnSpec> comboValues = getComboBoxValues(spec);

        if (sortColumns == null || sortOrders == null) {
            addDefaultSortItems(spec, comboValues);
        } else {
            loadSortItems(spec, sortColumns, sortOrders, comboValues);
        }
    }

    private void loadSortItems(final DataTableSpec spec, final List<String> sortColumns, final SortOrder[] sortOrders,
        final Vector<DataColumnSpec> comboValues) {
        for (int i = 0; i < sortColumns.size(); i++) {
            final String columnName = sortColumns.get(i);
            final DBSortItemPanel sortItem = getSortItem(spec, sortOrders, i, comboValues, columnName);
            super.add(sortItem);
            m_components.add(sortItem);
        }
    }

    private DBSortItemPanel getSortItem(final DataTableSpec spec, final SortOrder[] sortOrders, final int counter,
        final Vector<DataColumnSpec> values, final String columnName) {
        final int columnIndex = spec.findColumnIndex(columnName);

        if (columnExists(columnIndex)) {
            final DataColumnSpec colspec = spec.getColumnSpec(columnIndex);
            return new DBSortItemPanel(counter, values, colspec, sortOrders[counter]);
        } else if (columnName.equals(NOSORT.getName())) {
            return new DBSortItemPanel(counter, values, NOSORT, sortOrders[counter]);
        } else {
            return new DBSortItemPanel(counter, values, columnName, sortOrders[counter]);
        }
    }

    private void addDefaultSortItems(final DataTableSpec spec, final Vector<DataColumnSpec> comboValues) {
        for (int i = 0; i < DEFAULT_SORT_ITEM_COUNT && i < spec.getNumColumns(); i++) {
            final DataColumnSpec selected = (i == 0) ? comboValues.get(i + 1) : comboValues.get(0);
            final DBSortItemPanel sortItem = new DBSortItemPanel(i, comboValues, selected, SortOrder.ASCENDING);
            super.add(sortItem);
            m_components.add(sortItem);
        }
    }

    private Vector<DataColumnSpec> getComboBoxValues(final DataTableSpec spec) {
        final Vector<DataColumnSpec> values = new Vector<DataColumnSpec>();
        values.add(NOSORT);
        spec.stream().forEach(values::add);
        return values;
    }

    private JSpinner createSpinner() {
        final int maxColumnsToAdd = m_spec.getNumColumns() - m_components.size();

        final JSpinner spinner = new JSpinner();
        final SpinnerNumberModel spinnerNumberModel;
        if (maxColumnsToAdd == 0) {
            spinnerNumberModel = new SpinnerNumberModel(0, 0, maxColumnsToAdd, 1);
            spinner.setEnabled(false);
        } else {
            spinnerNumberModel = new SpinnerNumberModel(1, 1, maxColumnsToAdd, 1);
        }
        spinner.setModel(spinnerNumberModel);

        spinner.setMaximumSize(new Dimension(50, 25));
        spinner.setPreferredSize(new Dimension(50, 25));

        final NumberEditor numberEditor = (NumberEditor)spinner.getEditor();
        final JFormattedTextField spinnerTextfield = numberEditor.getTextField();
        // workaround to ensure same background color
        final Color backColor = spinnerTextfield.getBackground();
        // when spinner's text field is editable false
        spinnerTextfield.setEditable(false);
        spinnerTextfield.setBackground(backColor);

        return spinner;
    }

    private void buttonAction(final JSpinner spinner) {
        final List<String> columns =
            m_components.stream().map(DBSortItemPanel::getColumnText).collect(Collectors.toList());
        final List<SortOrder> sortOrders =
            m_components.stream().map(DBSortItemPanel::getSortOrder).collect(Collectors.toList());

        final String spinnerValue = spinner.getValue().toString();
        final int newSize = Integer.parseInt(spinnerValue);

        IntStream.range(0, newSize).forEach(i -> {
            columns.add(NOSORT.getName());
            sortOrders.add(SortOrder.ASCENDING);
        });

        final SortOrder[] orderArray = sortOrders.stream().toArray(SortOrder[]::new);

        update(m_spec, columns, orderArray);
    }

    private static boolean columnExists(final int columnIndex) {
        return columnIndex != -1;
    }

    /**
     * Tests if user selections are valid and throws an exception if not.
     *
     * @throws InvalidSettingsException if user selection is not valid
     */
    public void checkValid() throws InvalidSettingsException {
        for (DBSortItemPanel sortItem : m_components) {
            if (!sortItem.isColumnSelected()) {
                throw new InvalidSettingsException(
                    "There are invalid column selections (highlighted with a red border).");
            }
        }
    }

    /**
     * Returns all selected columns from UI.
     *
     * @return a list of all columns from the include list
     */
    public List<String> getSelectedColumns() {
        return m_components.stream().filter(DBSortItemPanel::isColumnSelected).map(i -> i.getSelectedColumn())
            .filter(c -> !NOSORT.equals(c)).map(c -> c.getName()).collect(Collectors.toList());
    }

    /**
     * Returns the sort orders from UI.
     *
     * @return a list of sort orders
     */
    public SortOrder[] getSortOrders() {
        return m_components.stream().filter(DBSortItemPanel::isColumnSelected)
            .filter(i -> !NOSORT.equals(i.getSelectedColumn())).map(i -> i.getSortOrder()).toArray(SortOrder[]::new);
    }

}
