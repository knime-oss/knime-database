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
 *   Jun 12, 2018 (Mor Kalla): created
 */
package org.knime.database.node.manipulation.filter.row.condition;

import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.database.agent.rowfilter.filter.factory.ConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.panel.UpdatableConditionFilterPanel;
import org.knime.database.agent.rowfilter.filter.registry.ConditionFilterRegistry;

/**
 * Panel for edit condition.
 *
 * @author Mor Kalla
 */
public class ConditionEditorPanel extends JPanel {

    private static final long serialVersionUID = 419700229649678386L;

    private ConditionElementUI m_condition;

    private DataTableSpec m_spec;

    private ConditionFilterRegistry m_conditionFilterRegistry;

    private JComboBox<DataColumnSpec> m_fieldNameComboBox = new JComboBox<>();

    private JComboBox<ConditionFilterFactory> m_filterOperatorComboBox = new JComboBox<>();

    private boolean m_isLoadingPhase = false;

    private final JPanel m_filterInputPanel;

    private UpdatableConditionFilterPanel m_updatablePanel;

    /**
     * Constructs a {@link ConditionEditorPanel} object.
     *
     * @param conditionFilterRegistry {@link ConditionFilterRegistry} object
     * @param deleteActionListener {@link ActionListener} for delete action
     */
    ConditionEditorPanel(final ConditionFilterRegistry conditionFilterRegistry,
        final ActionListener deleteActionListener) {
        setLayout(new GridBagLayout());

        m_conditionFilterRegistry = conditionFilterRegistry;

        final JLabel label = new JLabel("Edit condition");

        final GridBagConstraints gbc = new GridBagConstraints();

        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(10, 2, 2, 2);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;

        add(label, gbc);

        gbc.gridx++;
        final JButton deleteButton = new JButton("Delete");
        deleteButton.addActionListener(deleteActionListener);

        gbc.gridx++;
        add(deleteButton, gbc);

        m_fieldNameComboBox.setRenderer(new ConditionFieldNameComboBoxCellRenderer());
        m_fieldNameComboBox.setFont((new Font(m_fieldNameComboBox.getFont().getName(), Font.PLAIN, 13)));
        m_filterOperatorComboBox.setRenderer(new ConditionFilterComboBoxCellRenderer());
        m_filterOperatorComboBox.setFont((new Font(m_filterOperatorComboBox.getFont().getName(), Font.PLAIN, 13)));

        m_filterInputPanel = new JPanel(new GridLayout(1, 1, 0, 0));
        final JPanel logicPanel = getLogicPanel();

        gbc.weighty = 50;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 3;
        add(logicPanel, gbc);

        m_fieldNameComboBox.addActionListener(e -> {

            if (!m_isLoadingPhase) {
                final DataColumnSpec selectedValue = (DataColumnSpec)m_fieldNameComboBox.getSelectedItem();

                if (selectedValue != null) {
                    m_condition.setDataType(selectedValue.getType());
                    m_condition.setFieldName(selectedValue.getName());

                    m_filterOperatorComboBox.removeAllItems();
                    final List<ConditionFilterFactory> newFilters =
                        m_conditionFilterRegistry.getTypeConditionFilterFactories(selectedValue.getType());
                    newFilters.stream().forEach(m_filterOperatorComboBox::addItem);
                    m_filterOperatorComboBox.setSelectedItem(newFilters.get(0));
                } else {
                    resetValues();
                }
            }
        });

        m_filterOperatorComboBox.addActionListener(e -> {

            if (!m_isLoadingPhase) {
                final ConditionFilterFactory selectedValue =
                    (ConditionFilterFactory)m_filterOperatorComboBox.getSelectedItem();
                if (selectedValue != null) {
                    m_condition.setConditionFilter(selectedValue);
                    m_updatablePanel = selectedValue.getPanel();
                    m_condition.setFilterValueModel(selectedValue.getFilterValueModel());
                    m_updatablePanel.updateValueModel(selectedValue.getFilterValueModel());
                    m_filterInputPanel.removeAll();
                    m_filterInputPanel.add((JPanel)m_updatablePanel);
                    m_filterInputPanel.revalidate();
                    m_filterInputPanel.repaint();
                }
            }
        });

    }

    private JPanel getLogicPanel() {

        final JPanel logicPanel = new JPanel(new GridBagLayout());
        final JPanel logicLabelPanel = new JPanel();
        final JLabel logicLabel = new JLabel("Logic:");
        logicLabel.setFont(new Font(logicLabel.getFont().getName(), Font.PLAIN, 15));
        logicLabelPanel.add(logicLabel);

        final GridBagConstraints c = new GridBagConstraints();

        c.fill = GridBagConstraints.BOTH;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(0, 0, 0, 0);
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 0;
        c.weighty = 1;
        c.gridwidth = 1;

        logicPanel.add(logicLabelPanel, c);
        final JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        inputPanel.add(m_fieldNameComboBox);
        inputPanel.add(m_filterOperatorComboBox);
        inputPanel.add(m_filterInputPanel);

        c.gridx++;
        c.insets = new Insets(2, 2, 2, 2);
        c.gridwidth = 20;
        c.weightx = 2;
        logicPanel.add(inputPanel, c);

        return logicPanel;
    }

    private void resetValues() {
        m_condition.setDataType(null);
        m_condition.setFieldName(null);
        m_filterOperatorComboBox.removeAllItems();
        m_filterOperatorComboBox.addItem(null);
        m_condition.setConditionFilter(null);
        m_condition.setFilterValueModel(null);
        m_filterInputPanel.removeAll();
    }

    /**
     * Updates parameters for the panel.
     *
     * @param condition the {@link ConditionElementUI} object which was selected
     * @param spec {@link DataTableSpec} object from the node
     * @param conditionFilterRegistry the {@link ConditionFilterRegistry} object
     */
    public void updatePanel(final ConditionElementUI condition, final DataTableSpec spec,
        final ConditionFilterRegistry conditionFilterRegistry) {
        m_isLoadingPhase = true;
        m_conditionFilterRegistry = conditionFilterRegistry;

        saveConditionValueToModel();

        m_spec = spec;
        m_condition = condition;
        fillFieldNameComboBoxAndSelectValue();
        setSelectedItemForFilterOperator();
        m_filterInputPanel.removeAll();
        refreshInputPanel();
        m_isLoadingPhase = false;
    }

    /**
     * Saves the current condition value to the model.
     */
    public void saveConditionValueToModel() {
        if (m_condition != null && m_updatablePanel != null) {
            m_condition.setFilterValueModel(m_updatablePanel.getValueModel());
        }
    }

    private void fillFieldNameComboBoxAndSelectValue() {
        m_fieldNameComboBox.removeAllItems();
        m_fieldNameComboBox.addItem(null);
        if (m_spec != null) {
            m_spec.stream().forEach(m_fieldNameComboBox::addItem);
            setSelectedItemForFieldName();
        } else {
            final String fieldName = m_condition.getFieldName();
            final DataType dataType = m_condition.getDataType();
            if (fieldName != null && dataType != null) {
                final DataColumnSpec spec = new DataColumnSpecCreator(fieldName, dataType).createSpec();
                m_fieldNameComboBox.addItem(spec);
                m_fieldNameComboBox.setSelectedItem(spec);
            }
        }
    }

    private void setSelectedItemForFieldName() {

        final String fieldName = m_condition.getFieldName();
        final DataType type = m_condition.getDataType();

        if (fieldName != null && type != null) {
            for (int i = 0; i < m_spec.getNumColumns(); i++) {
                final DataColumnSpec columnSpec = m_spec.getColumnSpec(i);
                if (fieldName.equals(columnSpec.getName()) && type == columnSpec.getType()) {
                    m_fieldNameComboBox.setSelectedItem(columnSpec);
                    break;
                }
            }
        }
    }

    private void setSelectedItemForFilterOperator() {

        m_filterOperatorComboBox.removeAllItems();
        if (m_fieldNameComboBox.getSelectedItem() == null) {
            m_filterOperatorComboBox.addItem(null);
        } else {
            final DataColumnSpec selectedValue = (DataColumnSpec)m_fieldNameComboBox.getSelectedItem();
            if (selectedValue != null) {
                final List<ConditionFilterFactory> filterValues =
                    m_conditionFilterRegistry.getTypeConditionFilterFactories(selectedValue.getType());
                filterValues.stream().forEach(m_filterOperatorComboBox::addItem);
                filterValues.stream().filter(p -> p.equals(m_condition.getConditionFilter()))
                    .forEach(m_filterOperatorComboBox::setSelectedItem);
            }
        }
    }

    private void refreshInputPanel() {
        m_filterInputPanel.removeAll();
        final ConditionFilterFactory factory = m_condition.getConditionFilter();
        if (factory != null) {
            m_updatablePanel = factory.getPanel();
            m_updatablePanel.updateValueModel(m_condition.getFilterValueModel());
            m_filterInputPanel.add((JPanel)m_updatablePanel);
        }
    }

}
