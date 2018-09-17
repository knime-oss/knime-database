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
 *   Jun 13, 2018 (Mor Kalla): created
 */
package org.knime.core.node.rowfilter.panel;

import java.util.function.Consumer;

import javax.swing.JPanel;
import javax.swing.JTextField;

import org.knime.core.node.rowfilter.OperatorPanel;
import org.knime.core.node.rowfilter.OperatorPanelParameters;

/**
 * Default panel for condition filters.
 *
 * @author Viktor Buria
 */
public class TwoFieldsPanel extends JPanel implements OperatorPanel {

    private static final long serialVersionUID = 5055834940172974499L;

    private static final int DEFAULT_TEXT_FIELD_SIZE = 8;

    private JTextField m_firstText = new JTextField();

    private JTextField m_secondText = new JTextField();

    private Consumer<String[]> m_onChangedConsumer;

    /**
     * Constructs a {@link TwoFieldsPanel} object.
     */
    public TwoFieldsPanel() {
        m_firstText.setColumns(DEFAULT_TEXT_FIELD_SIZE);
        m_secondText.setColumns(DEFAULT_TEXT_FIELD_SIZE);
        add(m_firstText);
        add(m_secondText);

        final TextFieldChangedListener anyChangeListener = new TextFieldChangedListener(() -> {
            if (m_onChangedConsumer != null) {
                m_onChangedConsumer.accept(getValues());
            }
        });
        m_firstText.getDocument().addDocumentListener(anyChangeListener);
        m_secondText.getDocument().addDocumentListener(anyChangeListener);
    }

    @Override
    public void init(final OperatorPanelParameters parameters) {
        setValues(parameters.getValues());
    }

    @Override
    public JPanel getPanel() {
        return this;
    }

    @Override
    public String[] getValues() {
        return new String[]{m_firstText.getText(), m_secondText.getText()};
    }

    @Override
    public void setOnValuesChanged(final Consumer<String[]> consumer) {
        m_onChangedConsumer = consumer;
    }

    private void setValues(final String[] values) {
        if (values == null || values.length == 0) {
            m_firstText.setText("");
            m_secondText.setText("");
        } else {
            m_firstText.setText(values[0]);
            if (values.length > 1) {
                m_secondText.setText(values[1]);
            }
        }
    }

}
