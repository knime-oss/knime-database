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
package org.knime.database.agent.rowfilter.panel;

import java.awt.Dimension;
import java.util.List;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;

import org.knime.core.node.ExecutionMonitor;

/**
 * UI component to display a combo box element followed by the "fetch" button.
 * <p>
 * Possible values could be uploaded to the combo box component by pressing the "fetch" button.
 * </p>
 *
 * @author Viktor Buria
 */
public class DBPanelComboBox {

    private static final Icon ICON_FETCH = DBIcons.FETCH_VALUES.get();

    private static final Icon ICON_CANCEL_FETCHING = DBIcons.FETCH_STOP.get();

    private static final Icon ICON_FETCHING_NOT_POSSIBLE = DBIcons.FETCH_NOT_POSSIBLE.get();

    private static final int FETCH_BUTTON_WIDTH = ICON_FETCH.getIconWidth() + 10;

    private static final int FETCH_BUTTON_HEIGHT = ICON_FETCH.getIconHeight() + 8;

    private final JPanel m_panel;

    private final JComboBox<String> m_comboBox;

    private final JButton m_fetchButton;

    private Supplier<PossibleValues> m_possibleValuesSupplier;

    /**
     * Constructs a {@link DBPanelComboBox} object.
     *
     * @param comboBoxWidth the combo box preferred width
     */
    public DBPanelComboBox(final int comboBoxWidth) {
        m_panel = new JPanel();
        m_panel.setBorder(BorderFactory.createEmptyBorder());

        m_comboBox = new JComboBox<>();
        m_comboBox.setEditable(true);
        m_comboBox.setPreferredSize(new Dimension(comboBoxWidth, m_comboBox.getPreferredSize().height));
        m_panel.add(m_comboBox);

        final ExecutionMonitor exec = new ExecutionMonitor();

        m_fetchButton = new JButton();
        m_fetchButton.setPreferredSize(new Dimension(FETCH_BUTTON_WIDTH, FETCH_BUTTON_HEIGHT));
        setReadyToFetch();
        m_fetchButton.addActionListener(e -> {
            if (m_fetchButton.getIcon() == ICON_CANCEL_FETCHING) {
                exec.getProgressMonitor().setExecuteCanceled();
            } else {
                exec.getProgressMonitor().reset();
                setReadyToCancel();

                final Thread worker = new Thread(() -> {
                    final PossibleValues values = m_possibleValuesSupplier.get();

                    if (values.hasError()) {
                        setErrorHappens(values.getErrorMessage());

                    } else if (values.isCanceled()) {
                        setReadyToFetch();

                    } else {
                        values.getValues().ifPresent(v -> fillComboBox(v));
                        setReadyToFetch();
                    }
                });
                worker.start();
            }
        });
        m_panel.add(m_fetchButton);
    }

    private void setReadyToFetch() {
        m_fetchButton.setIcon(ICON_FETCH);
        m_fetchButton.setToolTipText("Fetch possible values");
    }

    private void setReadyToCancel() {
        m_fetchButton.setIcon(ICON_CANCEL_FETCHING);
        m_fetchButton.setToolTipText("Cancel fetching");
    }

    private void setErrorHappens(final String errorMessage) {
        m_fetchButton.setIcon(ICON_FETCHING_NOT_POSSIBLE);
        m_fetchButton.setToolTipText("Can't fetch: " + errorMessage);
    }

    /**
     * Adds combo box component to the provided panel.
     *
     * @param panel the {@link JPanel}
     */
    public void addToPanel(final JPanel panel) {
        panel.add(m_comboBox);
        panel.add(m_fetchButton);
    }

    /**
     * Gets combo box value.
     *
     * @return the current value
     */
    public String getValue() {
        return m_comboBox.getEditor().getItem().toString();
    }

    /**
     * Sets combo box value.
     *
     * @param value the new value
     */
    public void setValue(final String value) {
        m_comboBox.getEditor().setItem(value == null ? "" : value);
    }

    /**
     * Sets lambda function to get possible combo box values.
     *
     * @param possibleValuesSupplier the {@link Supplier}
     */
    public void setPossibleValuesSupplier(final Supplier<PossibleValues> possibleValuesSupplier) {
        m_possibleValuesSupplier = possibleValuesSupplier;
    }

    /**
     * Sets possible values to combo box.
     *
     * @param values the {@link List} of given values
     */
    public void fillComboBox(final List<String> values) {
        final String currentValue = m_comboBox.getEditor().getItem().toString();

        m_comboBox.removeAllItems();
        values.forEach(m_comboBox::addItem);

        m_comboBox.getEditor().setItem(currentValue);
    }

}
