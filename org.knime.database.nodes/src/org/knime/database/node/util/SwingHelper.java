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
 *   Feb 21, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.util;

import java.awt.event.ActionListener;
import java.util.Optional;
import java.util.function.Predicate;

import javax.swing.ComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;

/**
 * Static utility methods for working with Swing.
 *
 * @author Noemi Balassa
 */
public final class SwingHelper {
    /**
     * Creates an {@link ActionListener} that executes a method without any parameters.
     *
     * @param method the method to execute when an event is received.
     * @return an {@link ActionListener}.
     */
    public static ActionListener actionListener(final Runnable method) {
        return event -> method.run();
    }

    /**
     * Change a visibility of the given Swing components.
     *
     * @param visible the visibility state to change
     * @param components the array of {@linkplain JComponent Swing components}
     */
    public static void setVisible(final boolean visible, final JComponent... components) {
        for (JComponent component : components) {
            component.setVisible(visible);
        }
    }

    /**
     * Marks the fist item of the given combo box as the selected value.
     *
     * @param <T> the type of elements in the combo box
     * @param comboBox the {@link JComboBox} object
     */
    public static <T> void selectFirstItem(final JComboBox<T> comboBox) {
        if (comboBox.getModel().getSize() > 0) {
            comboBox.setSelectedIndex(0);
        }
    }

    /**
     * Gets the selected item of the given combo box.
     *
     * @param <T> the type of elements in the combo box
     * @param comboBox the {@link JComboBox} object
     * @return the selected item
     */
    public static <T> T getSelectedItem(final JComboBox<T> comboBox) {
        return comboBox.getItemAt(comboBox.getSelectedIndex());
    }

    /**
     * Finds the first item within the combo box model that is accepted by the predicate.
     *
     * @param <T> a type of elements in the combo box
     * @param model the given {@link ComboBoxModel} object
     * @param predicate the condition for test items from the {@linkplain ComboBoxModel combo box model}
     * @return the {@link Optional} with the found item if any
     */
    public static <T> Optional<T> findComboBoxModelItem(final ComboBoxModel<T> model, final Predicate<T> predicate) {
        for (int size = model.getSize(), i = 0; i < size; i++) {
            final T item = model.getElementAt(i);
            if (predicate.test(item)) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    private SwingHelper() {
        throw new UnsupportedOperationException();
    }
}
