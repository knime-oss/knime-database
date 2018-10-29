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
 *   Jun 13, 2018 (Viktor Buria): created
 */
package org.knime.database.agent.rowfilter.panel;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.border.Border;

import org.knime.core.node.rowfilter.ValidationResult.OperandError;

/**
 * Simple combo box component for database panels.
 *
 * @author Viktor Buria
 */
public class DBComboBox extends JComboBox<String> {

    private static final long serialVersionUID = 544349292381687855L;

    private final Color m_originalTextColor;

    private final Border m_originalBorder;

    private final ItemListener m_selectItemListener;

    /**
     * Constructs a {@link DBComboBox} object.
     *
     * @param comboBoxWidth the combo box preferred width
     * @param onValueChange the {@link Runnable} triggered by any value change event.
     */
    public DBComboBox(final int comboBoxWidth, final Runnable onValueChange) {
        setEditable(true);
        setPreferredSize(new Dimension(comboBoxWidth, getPreferredSize().height));

        final JTextField text = (JTextField)getEditor().getEditorComponent();
        m_originalTextColor = text.getForeground();
        m_originalBorder = text.getBorder();

        getEditor().getEditorComponent().addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(final KeyEvent event) {
                //if (event.getKeyChar() == KeyEvent.VK_ENTER) {
                onValueChange.run();
                //}
            }
        });

        m_selectItemListener = event -> {
            if (event.getStateChange() == ItemEvent.SELECTED) {
                onValueChange.run();
            }
        };
    }

    /**
     * Gets combo box value.
     *
     * @return the current value
     */
    public String getValue() {
        return getEditor().getItem().toString();
    }

    /**
     * Sets combo box value.
     *
     * @param value the new value
     */
    public void setValue(final String value) {
        getEditor().setItem(value == null ? "" : value);
    }

    /**
     * Sets values to combo box.
     *
     * @param values the {@link List} of given values
     */
    public void fillComboBox(final List<String> values) {
        final String currentValue = getEditor().getItem().toString();

        removeItemListener(m_selectItemListener);

        removeAllItems();

        values.forEach(this::addItem);

        setSelectedIndex(-1);

        addItemListener(m_selectItemListener);

        getEditor().setItem(currentValue);
    }

    /**
     * Sets the current combo-box value validation errors.
     *
     * @param errors the list of {@link OperandError} objects.
     */
    public void setErrors(final List<OperandError> errors) {
        final JTextField text = (JTextField)getEditor().getEditorComponent();

        if (errors == null || errors.isEmpty()) {
            text.setForeground(m_originalTextColor);
            text.setBorder(m_originalBorder);

        } else {
            text.setForeground(Color.RED);
            text.setBorder(BorderFactory.createLineBorder(Color.RED));
        }
    }

}
