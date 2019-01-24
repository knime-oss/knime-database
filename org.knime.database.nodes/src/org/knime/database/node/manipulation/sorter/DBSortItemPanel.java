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

package org.knime.database.node.manipulation.sorter;

import java.awt.Dimension;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.border.Border;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataType;
import org.knime.core.node.util.ColumnComboBoxRenderer;
import org.knime.database.dialect.SortOrder;

/**
 * This class represents a JPanel with a JComboBox and two JRadioButtons for database sorter node UI.
 *
 * @author Mor Kalla
 */
public class DBSortItemPanel extends JPanel {

    private static final long serialVersionUID = 1662885117523675833L;

    private final int m_id;

    private final JComboBox<DataColumnSpec> m_combo;

    private final JRadioButton m_radioButtonASC = new JRadioButton("Ascending");

    private final JRadioButton m_radioButtonDESC = new JRadioButton("Descending");

    /**
     * Constructs a DBSortItemPanel when the previously selected value is not valid anymore.
     *
     * @param id the unique ID of the panel
     * @param columns the columns that the user can choose from
     * @param storedColumnName the name of the column that was stored in the combo box
     * @param sortOrder the order of the sorting
     */
    DBSortItemPanel(final int id, final Vector<DataColumnSpec> columns, final String storedColumnName,
        final SortOrder sortOrder) {
        this(id, columns, new DataColumnSpecCreator(storedColumnName, DataType.getType(DataCell.class)).createSpec(),
            sortOrder);
        setColumnNameForCombobox(storedColumnName);
    }

    private void setColumnNameForCombobox(final String storedColumnName) {
        m_combo.setSelectedIndex(-1);
        final ColumnComboBoxRenderer renderer = (ColumnComboBoxRenderer)m_combo.getRenderer();
        renderer.setDefaultValue(storedColumnName);
    }

    /**
     * Constructs a DBSortItemPanel when the previously selected value is valid.
     *
     * @param id the unique ID of the panel
     * @param columns the columns that the user can choose from
     * @param selectedColumn the selected column
     * @param sortOrder the order of the sorting
     */
    DBSortItemPanel(final int id, final Vector<DataColumnSpec> columns, final DataColumnSpec selectedColumn,
        final SortOrder sortOrder) {

        m_id = id;
        m_combo = createComboBox(columns, selectedColumn);

        super.setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        final JPanel comboPanel = new JPanel();
        comboPanel.setLayout(new BoxLayout(comboPanel, BoxLayout.Y_AXIS));
        comboPanel.add(m_combo);
        comboPanel.add(Box.createVerticalGlue());

        final JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));
        final ButtonGroup group = new ButtonGroup();
        group.add(m_radioButtonASC);
        group.add(m_radioButtonDESC);
        buttonPanel.add(m_radioButtonASC);
        buttonPanel.add(m_radioButtonDESC);
        buttonPanel.add(Box.createVerticalGlue());

        setBorder(id);
        setSortOrder(sortOrder);

        super.add(comboPanel);
        super.add(Box.createHorizontalStrut(20));
        super.add(buttonPanel);
    }

    private JComboBox<DataColumnSpec> createComboBox(final Vector<DataColumnSpec> columns,
        final DataColumnSpec selectedColumn) {
        final JComboBox<DataColumnSpec> comboBox = new JComboBox<DataColumnSpec>(columns);
        final ColumnComboBoxRenderer renderer = new ColumnComboBoxRenderer();
        renderer.attachTo(comboBox);
        comboBox.setLightWeightPopupEnabled(false);
        comboBox.setSelectedItem(selectedColumn);
        comboBox.setMaximumSize(new Dimension(800, 30));
        return comboBox;
    }

    private void setBorder(final int id) {
        final String bordertext = (id == 0) ? "Sort by:" : "Next by:";
        final Border outsideborder = BorderFactory.createTitledBorder(bordertext);
        final Border insideborder = BorderFactory.createEmptyBorder(10, 10, 10, 10);
        final Border compoundBorder = BorderFactory.createCompoundBorder(outsideborder, insideborder);
        setBorder(compoundBorder);
    }

    private void setSortOrder(final SortOrder sortOrder) {
        if (sortOrder == SortOrder.ASCENDING) {
            m_radioButtonASC.setSelected(true);
        } else {
            m_radioButtonDESC.setSelected(true);
        }
    }

    /**
     * Gets the unique Id of the panel.
     *
     * @return the id
     */
    public int getID() {
        return m_id;
    }

    /**
     * The order of the sort item.
     *
     * @return {@code true} for ascending, {@code false} for descending
     */
    public SortOrder getSortOrder() {
        return m_radioButtonASC.isSelected() ? SortOrder.ASCENDING : SortOrder.DESCENDING;
    }

    /**
     * Gets the column that is selected in the JComboBox.
     *
     * @return the selected column
     */
    public DataColumnSpec getSelectedColumn() {
        return (DataColumnSpec)m_combo.getSelectedItem();
    }

    /**
     * Returns true when a valid selection is done for the column field.
     *
     * @return if a selection is done by the user
     */
    public boolean isColumnSelected() {
        return m_combo.getSelectedIndex() >= 0;
    }

    /**
     * Get the text in the column field that is displayed to the user.
     *
     * @return the text of the column field displayed to the user
     */
    public String getColumnText() {
        if (isColumnSelected()) {
            return getSelectedColumn().getName();
        } else {
            final ColumnComboBoxRenderer renderer = (ColumnComboBoxRenderer)m_combo.getRenderer();
            return renderer.getDefaultValue();
        }
    }
}
