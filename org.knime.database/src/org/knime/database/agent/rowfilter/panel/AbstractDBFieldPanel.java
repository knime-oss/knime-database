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

import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JPanel;

import org.knime.core.node.rowfilter.OperatorPanel;

/**
 * Abstract database operator panel.
 *
 * @author Viktor Buria
 */
public abstract class AbstractDBFieldPanel extends JPanel implements OperatorPanel {

    private static final long serialVersionUID = 6582967598093676761L;

    private Consumer<String[]> m_onChangeConsumer;

    private final KeyAdapter m_keyReleasedAdapter;

    private final ItemListener m_selectItemListener;

    /**
     * Constructs a {@link AbstractDBFieldPanel} object.
     */
    public AbstractDBFieldPanel() {

        m_keyReleasedAdapter = new KeyAdapter() {
            @Override
            public void keyReleased(final KeyEvent event) {
                //if (event.getKeyChar() == KeyEvent.VK_ENTER) {
                m_onChangeConsumer.accept(getValues());
                //}
            }
        };

        m_selectItemListener = event -> {
            if (event.getStateChange() == ItemEvent.SELECTED) {
                m_onChangeConsumer.accept(getValues());
            }
        };
    }

    @Override
    public JPanel getPanel() {
        return this;
    }

    @Override
    public void setOnValuesChanged(final Consumer<String[]> consumer) {
        m_onChangeConsumer = consumer;
    }

    /**
     * Registers combo-box events to trigger a validation process.
     *
     * @param comboBox the {@link DBComboBox} object
     */
    protected void addValidationTrigger(final DBComboBox comboBox) {
        comboBox.getEditor().getEditorComponent().addKeyListener(m_keyReleasedAdapter);
    }

    /**
     * Fulfills chosen combo-box by given values.
     *
     * @param comboBox the {@link DBComboBox} object
     * @param values the given list of string values
     */
    protected void fillComboBox(final DBComboBox comboBox, final List<String> values) {
        comboBox.removeItemListener(m_selectItemListener);
        comboBox.fillComboBox(values);
        comboBox.addItemListener(m_selectItemListener);
    }

}
