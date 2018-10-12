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
 * ---------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.joiner;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentStringSelection;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.ColumnPairsSelectionPanel;
import org.knime.core.node.util.filter.column.DataColumnSpecFilterPanel;
import org.knime.database.agent.joiner.DuplicateHandling;
import org.knime.database.agent.joiner.JoinType;
import org.knime.database.agent.joiner.TableIdentifier;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * This is the dialog for the database joiner node.
 *
 * @author Mor Kalla
 */
final class DBJoinerNodeDialog extends NodeDialogPane {

    private final DBJoinerConfig m_config = new DBJoinerConfig();

    private final DialogComponentStringSelection m_joinMode =
        new DialogComponentStringSelection(m_config.getJoinMode(), "Join mode  ", JoinType.getLabels());

    private final JRadioButton m_dontExecute = new JRadioButton("Don't execute");

    private final JRadioButton m_filterDuplicates = new JRadioButton("Filter duplicates");

    private final JRadioButton m_appendSuffixAutomatic = new JRadioButton("Append suffix (automatic)");

    private final JRadioButton m_appendSuffix = new JRadioButton("Append custom suffix:");

    private final JTextField m_suffix = new JTextField();

    private ColumnPairsSelectionPanel m_columnPairs;

    private DataColumnSpecFilterPanel m_leftColumnsPanel = new DataColumnSpecFilterPanel();

    private DataColumnSpecFilterPanel m_rightColumnsPanel = new DataColumnSpecFilterPanel();

    private DialogComponentBoolean m_removeLeftJoinCols = new DialogComponentBoolean(
        m_config.getFilterLeftJoinOnColumns(), "Remove joining columns from top input ('left' table)");

    private DialogComponentBoolean m_removeRightJoinCols = new DialogComponentBoolean(
        m_config.getFilterRightJoinOnColumns(), "Remove joining columns from bottom input ('right' table)");

    private JRadioButton m_matchAllButton = new JRadioButton("Match all of the following");

    private JRadioButton m_matchAnyButton = new JRadioButton("Match any of the following");

    /**
     * Constructor for DBJoinerNodeDialog.
     */
    DBJoinerNodeDialog() {
        addTab("Joiner Settings", createJoinerSettingsTab());
        addTab("Column Selection", createColumnSelectionTab());
    }

    private JPanel createJoinerSettingsTab() {
        final JPanel p = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(2, 2, 2, 2);
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 1;
        c.weighty = 0;
        p.add(createJoinModeUIControls(), c);
        c.gridy++;
        c.weightx = 1;
        c.weighty = 1;
        p.add(createJoinPredicateUIControls(), c);
        c.weightx = 0;
        c.weighty = 0;
        c.gridy++;
        c.weightx = 100;
        c.weighty = 100;
        c.fill = GridBagConstraints.BOTH;
        p.setPreferredSize(new Dimension(700, 600));
        p.add(new JPanel(), c);
        return p;
    }

    private JPanel createJoinPredicateUIControls() {
        final JPanel p = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(2, 2, 2, 2);
        c.gridx = 0;
        c.gridy = 0;
        final JPanel matchButtonPanel = new JPanel(new FlowLayout());
        matchButtonPanel.add(m_matchAllButton);
        matchButtonPanel.add(m_matchAnyButton);
        p.add(matchButtonPanel, c);
        final ButtonGroup group = new ButtonGroup();
        group.add(m_matchAllButton);
        group.add(m_matchAnyButton);
        c.gridx = 0;
        c.gridy++;
        c.gridwidth = 3;
        c.weightx = 1;
        c.weighty = 1;
        m_columnPairs = new ColumnPairsSelectionPanel(false) {
            private static final long serialVersionUID = 1738914698074362596L;

            @SuppressWarnings("rawtypes")
            @Override
            protected void initComboBox(final DataTableSpec spec, final JComboBox comboBox, final String selected) {
                super.initComboBox(spec, comboBox, selected);
                if (selected == null && comboBox.getModel().getSize() > 0) {
                    comboBox.setSelectedIndex(0);
                }
            }
        };
        final JScrollPane scrollPane = new JScrollPane(m_columnPairs);
        m_columnPairs.setBackground(Color.white);
        final Component header = m_columnPairs.getHeaderView();
        header.setPreferredSize(new Dimension(300, 20));
        scrollPane.setColumnHeaderView(header);
        scrollPane.setPreferredSize(new Dimension(300, 200));
        scrollPane.setMinimumSize(new Dimension(300, 100));
        p.add(scrollPane, c);
        p.setBorder(BorderFactory.createTitledBorder("Joining Columns"));
        return p;
    }

    private JPanel createJoinModeUIControls() {
        final JPanel p = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(2, 2, 2, 2);
        c.gridx = 0;
        c.gridy = 0;
        p.add(m_joinMode.getComponentPanel(), c);
        p.setBorder(BorderFactory.createTitledBorder("Join Mode"));
        return p;
    }

    private JComponent createColumnSelectionTab() {
        final JPanel p = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(2, 2, 2, 2);
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.gridwidth = 1;
        m_leftColumnsPanel.setBorder(BorderFactory.createTitledBorder(" Top Input ('left' table) "));
        p.add(m_leftColumnsPanel, c);
        c.gridy++;
        m_rightColumnsPanel.setBorder(BorderFactory.createTitledBorder(" Bottom Input ('right' table) "));
        p.add(m_rightColumnsPanel, c);
        c.gridy++;
        p.add(createDuplicateColumnHandlingUIControls(), c);
        return new JScrollPane(p);
    }

    private JPanel createDuplicateColumnHandlingUIControls() {
        final JPanel left = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(2, 2, 2, 2);
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 0;
        c.gridwidth = 1;
        left.add(m_filterDuplicates, c);
        c.gridy++;
        left.add(m_dontExecute, c);
        c.gridy++;
        left.add(m_appendSuffixAutomatic, c);
        c.gridy++;
        left.add(m_appendSuffix, c);
        c.gridx++;
        m_suffix.setPreferredSize(new Dimension(100, m_suffix.getPreferredSize().height));
        left.add(m_suffix, c);
        m_appendSuffix.addChangeListener(e -> m_suffix.setEnabled(m_appendSuffix.isSelected()));

        final ButtonGroup duplicateColGroup = new ButtonGroup();
        duplicateColGroup.add(m_filterDuplicates);
        duplicateColGroup.add(m_dontExecute);
        duplicateColGroup.add(m_appendSuffixAutomatic);
        duplicateColGroup.add(m_appendSuffix);
        left.setBorder(BorderFactory.createTitledBorder("Duplicate Column Handling"));
        final JPanel right = new JPanel(new FlowLayout(FlowLayout.LEFT));
        right.setPreferredSize(new Dimension(100, 80));
        c.gridx = 0;
        c.gridy = 0;
        right.add(m_removeLeftJoinCols.getComponentPanel(), c);
        c.gridy++;
        right.add(m_removeRightJoinCols.getComponentPanel(), c);
        right.setBorder(BorderFactory.createTitledBorder("Joining Columns Handling"));
        final JPanel p = new JPanel(new GridLayout(1, 2));
        p.add(left);
        p.add(right);
        return p;
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBDataPortObjectSpec leftDbPortSpec = DBNodeDialogHelper.asDBDataPortObjectSpec(specs[0]);

        final DBDataPortObjectSpec rightDbPortSpec = DBNodeDialogHelper.asDBDataPortObjectSpec(specs[1]);
        try {
            m_config.loadSettingsInDialog(settings);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }

        final DataTableSpec leftTableSpec = leftDbPortSpec.getData().getKNIMETableSpec();
        final DataTableSpec rightTableSpec = rightDbPortSpec.getData().getKNIMETableSpec();

        //Columns
        m_config.getLeftColumns().loadConfigurationInDialog(settings, leftTableSpec);
        m_leftColumnsPanel.loadConfiguration(m_config.getLeftColumns(), leftTableSpec);
        m_config.getRightColumns().loadConfigurationInDialog(settings, rightTableSpec);
        m_rightColumnsPanel.loadConfiguration(m_config.getRightColumns(), rightTableSpec);

        //Join on columns
        m_columnPairs.updateData(new DataTableSpec[]{leftTableSpec, rightTableSpec},
            m_config.getLeftJoinOnColumns().getStringArrayValue(),
            m_config.getRightJoinOnColumns().getStringArrayValue());

        m_matchAllButton.setSelected(m_config.getAndComposition().getBooleanValue());
        m_matchAnyButton.setSelected(!m_config.getAndComposition().getBooleanValue());

        //Duplicate column handling
        m_suffix.setText(m_config.getCustomSuffix().getStringValue());
        m_filterDuplicates.setSelected(m_config.getDuplicateHandling().equals(DuplicateHandling.FILTER));
        m_dontExecute.setSelected(m_config.getDuplicateHandling().equals(DuplicateHandling.DO_NOT_EXECUTE));
        m_appendSuffixAutomatic
            .setSelected(m_config.getDuplicateHandling().equals(DuplicateHandling.APPEND_SUFFIX_AUTOMATIC));
        m_appendSuffix.setSelected(m_config.getDuplicateHandling().equals(DuplicateHandling.APPEND_SUFFIX));
        m_suffix.setEnabled(m_config.getDuplicateHandling().equals(DuplicateHandling.APPEND_SUFFIX));
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        //Join on columns
        m_config.setAndComposition(m_matchAllButton.isSelected());
        final String[] leftJoinColumns = getJoinOnColumns(TableIdentifier.TABLE_LEFT);
        m_config.getLeftJoinOnColumns().setStringArrayValue(leftJoinColumns);

        final String[] rightJoinColumns = getJoinOnColumns(TableIdentifier.TABLE_RIGHT);
        m_config.getRightJoinOnColumns().setStringArrayValue(rightJoinColumns);

        //Columns
        m_leftColumnsPanel.saveConfiguration(m_config.getLeftColumns());
        m_config.getLeftColumns().saveConfiguration(settings);
        m_rightColumnsPanel.saveConfiguration(m_config.getRightColumns());
        m_config.getRightColumns().saveConfiguration(settings);

        ////Duplicate column handling
        m_config.setCustomSuffix(m_suffix.getText());
        if (m_filterDuplicates.isSelected()) {
            m_config.setDuplicateHandling(DuplicateHandling.FILTER);
        } else if (m_dontExecute.isSelected()) {
            m_config.setDuplicateHandling(DuplicateHandling.DO_NOT_EXECUTE);
        } else if (m_appendSuffixAutomatic.isSelected()) {
            m_config.setDuplicateHandling(DuplicateHandling.APPEND_SUFFIX_AUTOMATIC);
        } else {
            m_config.setDuplicateHandling(DuplicateHandling.APPEND_SUFFIX);
        }
        m_config.saveSettingsTo(settings);
    }

    private String[] getJoinOnColumns(final TableIdentifier tableIdentifier) throws InvalidSettingsException {

        final Object[] joinOnColumns = TableIdentifier.TABLE_LEFT == tableIdentifier
            ? m_columnPairs.getLeftSelectedItems() : m_columnPairs.getRightSelectedItems();
        final String[] joinOnColumnNames = new String[joinOnColumns.length];
        for (int i = 0; i < joinOnColumns.length; i++) {
            if (joinOnColumns[i] == null) {
                throw new InvalidSettingsException(
                    "There are invalid joining columns (highlighted with a red border).");
            }
            joinOnColumnNames[i] = ((DataColumnSpec)joinOnColumns[i]).getName();
        }
        return joinOnColumnNames;
    }
}
