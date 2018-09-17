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
package org.knime.core.node.rowfilter.component.editor;

import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.rowfilter.OperatorPanel;
import org.knime.core.node.rowfilter.OperatorPanelParameters;
import org.knime.core.node.rowfilter.OperatorParameters;
import org.knime.core.node.rowfilter.component.model.TreeCondition;
import org.knime.core.node.rowfilter.component.renderer.ColumnNameComboBoxCellRenderer;
import org.knime.core.node.rowfilter.component.renderer.OperatorComboBoxCellRenderer;
import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.core.node.rowfilter.model.Operation;
import org.knime.core.node.rowfilter.model.Operator;
import org.knime.core.node.rowfilter.registry.OperatorKey;

/**
 * Panel for edit condition.
 *
 * @author Viktor Buria
 */
public class ConditionEditorPanel extends JPanel {

    private static final long serialVersionUID = 419700229649678386L;

    private final JButton m_deleteButton;

    private final JComboBox<DataColumnSpec> m_columnNameComboBox = new JComboBox<>();

    private final JComboBox<Operator> m_operatorComboBox = new JComboBox<>();

    private final JPanel m_operandsPanel;

    private final EditorPanelConfig m_config;

    private TreeCondition m_condition;

    private Supplier<String[]> m_operatorPanelValuesSupplier;

    private volatile boolean m_displaying;

    /**
     * Constructs a {@link ConditionEditorPanel} object.
     *
     * @param config the {@link EditorPanelConfig}
     */
    public ConditionEditorPanel(final EditorPanelConfig config) {
        m_config = config;

        setLayout(new GridBagLayout());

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
        //Button "Delete"
        m_deleteButton = new JButton("Delete");
        m_deleteButton.addActionListener(e -> {
            if (m_condition != null) {
                m_condition.delete();
            }
        });

        gbc.gridx++;
        add(m_deleteButton, gbc);

        // Combo-box "Field"
        m_columnNameComboBox.setRenderer(new ColumnNameComboBoxCellRenderer());
        m_columnNameComboBox.setFont((new Font(m_columnNameComboBox.getFont().getName(), Font.PLAIN, 13)));

        // Combo-box "Operator"
        m_operatorComboBox.setRenderer(new OperatorComboBoxCellRenderer());
        m_operatorComboBox.setFont((new Font(m_operatorComboBox.getFont().getName(), Font.PLAIN, 13)));

        // Panel "Filter Input"
        m_operandsPanel = new JPanel(new GridLayout(1, 1, 0, 0));
        final JPanel logicPanel = getLogicPanel();

        gbc.weighty = 50;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 3;
        add(logicPanel, gbc);

        registerActions();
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
        inputPanel.add(m_columnNameComboBox);
        inputPanel.add(m_operatorComboBox);
        inputPanel.add(m_operandsPanel);

        c.gridx++;
        c.insets = new Insets(2, 2, 2, 2);
        c.gridwidth = 20;
        c.weightx = 2;
        logicPanel.add(inputPanel, c);

        return logicPanel;
    }

    private void registerActions() {
        m_columnNameComboBox.addActionListener(e -> {
            if (!m_displaying) {
                final DataColumnSpec selectedValue = (DataColumnSpec)m_columnNameComboBox.getSelectedItem();
                final ColumnSpec columnSpec =
                    selectedValue == null ? null : new ColumnSpec(selectedValue.getName(), selectedValue.getType());
                m_condition.get().setColumnSpec(columnSpec);

                fillOperatorComboBox();

                m_condition.updateView();
            }
        });

        m_operatorComboBox.addActionListener(e -> {
            if (!m_displaying) {
                final Operator operator = (Operator)m_operatorComboBox.getSelectedItem();
                final Operation operation = m_condition.get().getOperation();
                operation.setOperator(operator);

                fillOperatorPanel();

                m_condition.updateView();
            }
        });
    }

    /**
     * Displays a condition object.
     *
     * @param condition the {@linkplain TreeCondition condition}
     */
    public void display(final TreeCondition condition) {
        m_displaying = true;
        try {
            m_condition = Objects.requireNonNull(condition, "condition");

            fillColumnNameComboBox();

            fillOperatorComboBox();

            fillOperatorPanel();

        } finally {
            m_displaying = false;
        }
    }

    /**
     * Save resent changes to a domain model.
     */
    public void saveChanges() {
        if (m_condition != null && m_operatorPanelValuesSupplier != null) {

            final Operation operation = m_condition.get().getOperation();
            operation.setValues(m_operatorPanelValuesSupplier.get());

            m_condition.updateView();
        }
    }

    private void fillColumnNameComboBox() {
        m_columnNameComboBox.removeAllItems();
        m_columnNameComboBox.addItem(null);
        final DataTableSpec tableSpec = m_config.getDataTableSpec();
        if (tableSpec != null) {
            tableSpec.stream().forEach(m_columnNameComboBox::addItem);
            setSelectedItemForFieldName();
        } else {
            final ColumnSpec conditionSpec = m_condition.get().getColumnSpec();
            if (conditionSpec != null) {
                final String fieldName = conditionSpec.getName();
                final DataType dataType = conditionSpec.getType();
                if (fieldName != null && dataType != null) {
                    final DataColumnSpec spec = new DataColumnSpecCreator(fieldName, dataType).createSpec();
                    m_columnNameComboBox.addItem(spec);
                    m_columnNameComboBox.setSelectedItem(spec);
                }
            }
        }
    }

    private void setSelectedItemForFieldName() {
        final ColumnSpec conditionSpec = m_condition.get().getColumnSpec();
        if (conditionSpec == null) {
            return;
        }

        final String fieldName = conditionSpec.getName();
        final DataType type = conditionSpec.getType();

        if (fieldName != null && type != null) {
            final DataTableSpec tableSpec = m_config.getDataTableSpec();
            for (int i = 0; i < tableSpec.getNumColumns(); i++) {
                final DataColumnSpec columnSpec = tableSpec.getColumnSpec(i);
                if (fieldName.equals(columnSpec.getName()) && type == columnSpec.getType()) {
                    m_columnNameComboBox.setSelectedItem(columnSpec);
                    break;
                }
            }
        }
    }

    private void fillOperatorComboBox() {
        m_operatorComboBox.removeAllItems();
        if (m_columnNameComboBox.getSelectedItem() == null) {
            m_operatorComboBox.addItem(null);
        } else {
            final DataColumnSpec selectedValue = (DataColumnSpec)m_columnNameComboBox.getSelectedItem();
            if (selectedValue != null) {
                final List<Operator> operators =
                    m_config.getOperatorRegistry().findRegisteredOperators(selectedValue.getType());
                operators.forEach(m_operatorComboBox::addItem);

                final Operation operation = m_condition.get().getOperation();
                if (operation != null) {
                    final Operator operator = operation.getOperator();
                    operators.stream().filter(p -> p.equals(operator)).findFirst()
                        .ifPresent(m_operatorComboBox::setSelectedItem);
                }
            }
        }
    }

    private void fillOperatorPanel() {
        m_operandsPanel.removeAll();

        final Operator operator = (Operator)m_operatorComboBox.getSelectedItem();
        if (operator != null) {

            final ColumnSpec columnSpec = m_condition.get().getColumnSpec();

            final Operation operation = m_condition.get().getOperation();

            final Optional<OperatorPanel> operatorPanel =
                m_config.getOperatorRegistry().findPanel(OperatorKey.key(columnSpec.getType(), operator));

            // If operator panel cannot be found or an operation doesn't have a panel,i.e. IS NULL operator.
            if (!operatorPanel.isPresent()) {
                m_operatorPanelValuesSupplier = null;
                operation.setValues(null);
            }
            // When operator panel exists.
            operatorPanel.ifPresent(panel -> {
                m_operatorPanelValuesSupplier = panel::getValues;

                final OperatorPanelParameters parameters = m_config.getOperatorPanelParameters();
                parameters.setParameters(new OperatorParameters(columnSpec, operator, operation.getValues()));
                panel.init(parameters);

                panel.setOnValuesChanged(values -> {
                    operation.setValues(values);
                    m_condition.updateView();
                });
                m_operandsPanel.add(panel.getPanel());
            });
            m_operandsPanel.revalidate();
            m_operandsPanel.repaint();
        }
    }

}
