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
 *   May 23, 2018 (Viktor_Buria): created
 */
package org.knime.database.node.component;

import java.awt.BorderLayout;
import java.awt.event.ActionListener;
import java.util.Optional;
import java.util.function.Predicate;

import javax.swing.ComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;

import org.knime.database.node.util.SwingHelper;

/**
 * Dialog component that displays multiple or no choices in a combo box, and an only choice as a label.
 *
 * @param <E> the type of the elements stored in the component
 *
 * @author Viktor Buria
 */
public class SingleItemAsTextComboBox<E> {

    private final JPanel m_panel = new JPanel(new BorderLayout());

    private final JLabel m_label = new JLabel();

    private final JComboBox<E> m_comboBox = new JComboBox<>();

    /**
     * Returns the panel of the component.
     *
     * @return the panel that contains all sub-components of this component.
     */
    public JPanel getComponentPanel() {
        return m_panel;
    }

    /**
     * Adds an {@link ActionListener}.
     *
     * @param listener the {@link ActionListener} that is to be notified
     */
    public void addActionListener(final ActionListener listener) {
        m_comboBox.addActionListener(listener);
    }

    /**
     * Sets the renderer that paints the list items and the item selected from the list in the JComboBox field.
     *
     * @param render the {@link ListCellRenderer} that displays the selected item
     */
    public void setRenderer(final ListCellRenderer<? super E> render) {
        m_comboBox.setRenderer(render);
    }

    /**
     * Sets the data model that the {@link SingleItemAsTextComboBox} uses to obtain the list of items.
     *
     * @param model the {@link ComboBoxModel} that provides the displayed list of items
     */
    public void setModel(final ComboBoxModel<E> model) {
        m_comboBox.setModel(model);
        showComboBoxOrLabel();
    }

    /**
     * Registers the text to display in a tool tip.
     *
     * @param text the string to display; if the text is {@code null}, the tool tip is turned off for this component
     */
    public void setToolTipText(final String text) {
        m_comboBox.setToolTipText(text);
    }

    /**
     * Returns the current selected item.
     * <p>
     * The "unchecked" could be suppressed because the {@link ComboBoxModel} was not exposed and the only way to set a
     * new one is to call the {@link #setModel(ComboBoxModel)} method.
     * </p>
     *
     * @return the current selected Object
     */
    @SuppressWarnings("unchecked")
    public E getSelectedItem() {
        return (E)m_comboBox.getSelectedItem();
    }

    /**
     * Sets the selected item in the combo box display area to the object in the argument.
     *
     * @param item the list object to select; use {@code null} to clear the selection
     */
    public void setSelectedItem(final E item) {
        m_comboBox.setSelectedItem(item);
    }

    /**
     * Selects the first item in the combo box display area.
     */
    public void selectFirstItem() {
        SwingHelper.selectFirstItem(m_comboBox);
    }

    /**
     * Finds the first item within the combo box model that is accepted by the predicate.
     *
     * @param predicate the predicate to evaluate on the combo box items
     * @return an {@link Optional} either with the found item or empty
     */
    public Optional<E> findItem(final Predicate<E> predicate) {
        return SwingHelper.findComboBoxModelItem(m_comboBox.getModel(), predicate);
    }

    private void showComboBoxOrLabel() {
        final boolean singleItem = m_comboBox.getModel().getSize() == 1;
        if (singleItem) {
            m_label.setText(String.valueOf(SwingHelper.getSelectedItem(m_comboBox)));

            m_panel.remove(m_comboBox);
            m_panel.add(m_label, BorderLayout.CENTER);
        } else {
            m_panel.remove(m_label);
            m_panel.add(m_comboBox, BorderLayout.CENTER);
        }
        m_panel.setPreferredSize(m_comboBox.getPreferredSize());
    }

}
