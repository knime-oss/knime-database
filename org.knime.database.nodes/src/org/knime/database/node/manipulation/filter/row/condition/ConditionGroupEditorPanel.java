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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import org.knime.database.agent.rowfilter.LogicalOperator;

/**
 * Panel for edit connection group.
 *
 * @author Mor Kalla
 */
public class ConditionGroupEditorPanel extends JPanel {

    private static final long serialVersionUID = -4020466189584375462L;

    /**
     * Constructs a {@link ConditionGroupEditorPanel} object.
     *
     * @param conditionGroup the selected condition group from the tree
     * @param deleteButtonActionListener the {@link ActionListener} for the delete button
     * @param ungroupButtonActionListener the {@link ActionListener} for the ungroup button
     * @param treeRefresher {@link Runnable} object to refresh the tree
     */
    ConditionGroupEditorPanel(final ConditionGroupUI conditionGroup,
        final ActionListener deleteButtonActionListener, final ActionListener ungroupButtonActionListener,
        final Runnable treeRefresher) {
        setLayout(new GridBagLayout());

        final JLabel label = new JLabel("Edit condition group");

        final GridBagConstraints gbc = new GridBagConstraints();

        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(10, 2, 2, 2);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 1;
        gbc.gridheight = 1;
        gbc.weightx = 1;
        gbc.weighty = 1;

        add(label, gbc);

        gbc.gridx++;

        final JButton ungroupButton = new JButton("Ungroup");
        ungroupButton.setEnabled(!conditionGroup.isRoot());
        ungroupButton.addActionListener(ungroupButtonActionListener);
        add(ungroupButton, gbc);

        final JButton deleteButton = new JButton("Delete");
        deleteButton.addActionListener(deleteButtonActionListener);

        gbc.gridx++;
        add(deleteButton, gbc);

        final JPanel radioButonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        final JRadioButton andButton = new JRadioButton(LogicalOperator.AND.toString());
        final JRadioButton orButton = new JRadioButton(LogicalOperator.OR.toString());

        orButton.addActionListener(e -> {
            conditionGroup.setConnectionOperator(LogicalOperator.OR);
            treeRefresher.run();
        });
        andButton.addActionListener(e -> {
            conditionGroup.setConnectionOperator(LogicalOperator.AND);
            treeRefresher.run();
        });

        final boolean isAnd = conditionGroup.getConnectionOperator() == LogicalOperator.AND;

        final ButtonGroup group = new ButtonGroup();
        group.add(andButton);
        group.add(orButton);

        if (isAnd) {
            andButton.setSelected(true);
        } else {
            orButton.setSelected(true);
        }

        radioButonPanel.add(new JLabel("Connection"));
        radioButonPanel.add(andButton);
        radioButonPanel.add(orButton);

        gbc.gridx = 0;
        gbc.gridwidth = 2;
        gbc.weighty = 50;
        gbc.gridy++;
        add(radioButonPanel, gbc);

    }

}
