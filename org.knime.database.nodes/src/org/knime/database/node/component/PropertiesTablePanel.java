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
 *   Mar 5, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.component;

import static org.knime.database.node.util.SwingHelper.actionListener;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.Objects;
import java.util.Properties;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Panel for displaying editable {@link Properties} data and allowing the addition and removal or rows.
 *
 * @author Noemi Balassa
 */
public class PropertiesTablePanel extends PreferredHeightPanel {
    /**
     * The different layouts {@link PropertiesTablePanel} instances may have.
     *
     * @author Noemi Balassa
     */
    public enum Layout {
            /**
             * Compact {@link PropertiesTablePanel} {@linkplain Layout layout}. The panel
             * <ul>
             * <li>has no scroll pane,</li>
             * <li>can fill the available width,</li>
             * <li>always has its preferred height.</li>
             * </ul>
             */
            COMPACT,
            /**
             * Stand-alone {@link PropertiesTablePanel} {@linkplain Layout layout}. The panel
             * <ul>
             * <li>has a scroll pane around the table,</li>
             * <li>can fill the available width and height.</li>
             * </ul>
             */
            STANDALONE,
    }

    private static final long serialVersionUID = -923045488099612541L;

    private final JButton m_addButton = new JButton("Add");

    private final Layout m_layout;

    private final JButton m_removeButton = new JButton("Remove");

    private final PropertiesTable m_table;

    private final AbstractPropertiesTableModel<?> m_tableModel;

    /**
     * Constructs a {@link PropertiesTablePanel}.
     *
     * @param tableModel the model of the table within the panel.
     * @param layout the {@linkplain Layout layout} of the panel.
     */
    public PropertiesTablePanel(final AbstractPropertiesTableModel<?> tableModel, final Layout layout) {
        super(new BorderLayout(), true);
        m_layout = Objects.requireNonNull(layout, "layout");
        m_tableModel = Objects.requireNonNull(tableModel, "tableModel");
        m_table = new PropertiesTable(m_tableModel);
        final JPanel buttonPanel = new JPanel(new FlowLayout());
        m_addButton.addActionListener(actionListener(this::addRow));
        buttonPanel.add(m_addButton);
        m_removeButton.addActionListener(actionListener(this::removeRows));
        buttonPanel.add(m_removeButton);
        add(buttonPanel, BorderLayout.SOUTH);
        switch (layout) {
            case COMPACT:
                add(m_table.getTableHeader(), BorderLayout.NORTH);
                add(m_table, BorderLayout.CENTER);
                break;
            case STANDALONE:
                m_table.setFillsViewportHeight(true);
                add(new JScrollPane(m_table), BorderLayout.CENTER);
                break;
            default:
                throw new IllegalArgumentException("layout = " + layout);
        }
    }

    @Override
    public Dimension getMaximumSize() {
        switch (m_layout) {
            case COMPACT:
                return super.getMaximumSize();
            case STANDALONE:
                return getJPanelMaximumSize();
            default:
                throw new IllegalStateException("layout = " + m_layout);
        }
    }

    /**
     * Stops all table cell editors on the panel. If validation prevents stopping an editor then {@code false} is
     * returned.
     *
     * @return {@code true} iff editing was stopped.
     */
    public boolean stopTableCellEditing() {
        return !m_table.isEditing() || m_table.getCellEditor().stopCellEditing();
    }

    /**
     * Gets the {@link AbstractPropertiesTableModel} of this {@link PropertiesTablePanel}.
     *
     * @return the {@link AbstractPropertiesTableModel} instance of this {@link PropertiesTablePanel}.
     */
    protected AbstractPropertiesTableModel<?> getTableModel() {
        return m_tableModel;
    }

    private void addRow() {
        m_tableModel.appendEmptyRow();
        final int lastRow = m_tableModel.getLastRowIndex();
        if (lastRow > -1) {
            selectRow(lastRow);
            m_table.editCellAt(lastRow, 0);
        }
    }

    private void removeRows() {
        final int[] rows = m_table.getSelectedRows();
        if (rows.length > 0) {
            if (m_table.isEditing()) {
                m_table.removeEditor();
            }
            m_tableModel.removeRows(rows);
            // Select the row left in place of the first removed row if it exists.
            final int row = Math.min(rows[0], m_tableModel.getLastRowIndex());
            if (row > -1) {
                selectRow(row);
            }
        }
    }

    private void selectRow(final int row) {
        m_table.requestFocus();
        m_table.changeSelection(row, 0, false, false);
    }
}
