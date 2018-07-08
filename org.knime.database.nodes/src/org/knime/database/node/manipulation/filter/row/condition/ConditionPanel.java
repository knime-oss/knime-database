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
 *   Jun 11, 2018 (Mor Kalla): created
 */
package org.knime.database.node.manipulation.filter.row.condition;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.ToolTipManager;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

import org.knime.database.agent.rowfilter.LogicalOperator;

/**
 * Condition panel for database row filter node.
 *
 * @author Mor Kalla
 */
public class ConditionPanel extends JPanel {

    private static final long serialVersionUID = 1646576859900309912L;

    private static final String PREFIX_FOR_CONDITION_ELEMENT = "Condition";

    private SettingsModelConditionFilter m_settingsModel;

    private JButton m_addButton = new JButton("Add Condition");

    private JButton m_deleteButton = new JButton("Delete");

    private JButton m_groupButton = new JButton("Group");

    private JButton m_ungroupButton = new JButton("Ungroup");

    private JTree m_tree;

    private JPanel m_detailPanel;

    private final ConditionEditorPanel m_conditionEditorPanel;

    private ConditionElementUI m_selectedConditionElement = null;

    /**
     * Constructs a new {@link ConditionPanel} object.
     *
     * @param settingsModel the {@link SettingsModelConditionFilter} object
     */
    public ConditionPanel(final SettingsModelConditionFilter settingsModel) {

        m_settingsModel = settingsModel;
        m_conditionEditorPanel =
            new ConditionEditorPanel(settingsModel.getConditionFilterRegistry(), getDeleteButtonActionListener());

        setLayout(new GridBagLayout());

        final GridBagConstraints gbc = new GridBagConstraints();

        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(2, 2, 2, 2);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 1;
        gbc.gridheight = 1;
        gbc.weightx = 1;
        gbc.weighty = 1;
        add(getTreePanel(), gbc);

        m_detailPanel = new JPanel(new GridBagLayout());
        m_detailPanel.setPreferredSize(new Dimension(350, 300));
        gbc.gridx++;
        add(m_detailPanel, gbc);

    }

    private JPanel getTreePanel() {
        final JPanel panel = new JPanel(new GridBagLayout());

        final GridBagConstraints gbc = new GridBagConstraints();

        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(2, 2, 2, 2);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 1;
        gbc.weighty = 1;

        final JPanel previewPanel = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.SOUTHWEST;
        final JLabel label = new JLabel("Preview");
        previewPanel.add(label);
        panel.add(previewPanel, c);

        m_tree = new JTree();
        m_tree.setModel(new DefaultTreeModel(m_settingsModel.getRootUI()));
        ToolTipManager.sharedInstance().registerComponent(m_tree);
        m_tree.setToggleClickCount(0);
        m_tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        m_tree.setExpandsSelectedPaths(false);
        m_tree.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        m_tree.setCellRenderer(new ConditionTreeCellRenderer());

        m_tree.addTreeSelectionListener(e -> {
            saveConfiguration();
            final ConditionUI node = (ConditionUI)m_tree.getLastSelectedPathComponent();

            m_deleteButton.setEnabled(node != null);
            m_groupButton.setEnabled(node != null && !node.isGroup());
            m_ungroupButton.setEnabled(node != null && node.isGroup() && !node.isRoot());

            if (node != null) {
                if (m_selectedConditionElement != null) {
                    m_selectedConditionElement.setSelected(false);
                    m_selectedConditionElement = null;
                }

                gbc.fill = GridBagConstraints.BOTH;
                gbc.anchor = GridBagConstraints.NORTHWEST;
                gbc.insets = new Insets(2, 2, 2, 2);

                if (node.isGroup()) {
                    m_detailPanel.removeAll();
                    m_detailPanel
                        .add(new ConditionGroupEditorPanel((ConditionGroupUI)node, getDeleteButtonActionListener(),
                            getUngroupButtonActionListener(), () -> refreshExpandAndSelect(node)), gbc);
                } else {
                    m_detailPanel.removeAll();
                    m_selectedConditionElement = (ConditionElementUI)node;
                    m_selectedConditionElement.setSelected(true);
                    m_conditionEditorPanel.updatePanel(m_selectedConditionElement, m_settingsModel.getSpec(),
                        m_settingsModel.getConditionFilterRegistry());
                    m_detailPanel.add(m_conditionEditorPanel, gbc);
                }
            } else {
                m_detailPanel.removeAll();
            }
            revalidate();
            repaint();

        });

        gbc.weighty = 10;
        gbc.gridy++;

        final JScrollPane scrollPanel = new JScrollPane(m_tree);
        panel.add(scrollPanel, gbc);

        for (int i = 0; i < m_tree.getRowCount(); i++) {
            m_tree.expandRow(i);
        }

        final JPanel buttons = getButtonsPanel();
        gbc.weighty = 1;
        gbc.gridy++;
        panel.add(buttons, gbc);

        return panel;
    }

    private JPanel getButtonsPanel() {
        final JPanel buttons = new JPanel();
        m_addButton = new JButton("Add Condition");
        m_addButton.addActionListener(getAddButtonActionListener());

        m_groupButton = new JButton("Group");
        m_groupButton.setEnabled(false);
        m_groupButton.addActionListener(getGroupButtonActionListener());

        m_ungroupButton = new JButton("Ungroup");
        m_ungroupButton.setEnabled(false);
        m_ungroupButton.addActionListener(getUngroupButtonActionListener());

        m_deleteButton = new JButton("Delete");
        m_deleteButton.setEnabled(false);
        m_deleteButton.addActionListener(getDeleteButtonActionListener());

        buttons.add(m_addButton);
        buttons.add(m_groupButton);
        buttons.add(m_ungroupButton);
        buttons.add(m_deleteButton);
        return buttons;
    }

    private ActionListener getAddButtonActionListener() {
        return e -> {
            saveConfiguration();
            final DefaultTreeModel model = (DefaultTreeModel)m_tree.getModel();
            final ConditionUI root = (ConditionUI)model.getRoot();

            if (root == null) {

                final ConditionUI newRoot = new ConditionElementUI(
                    PREFIX_FOR_CONDITION_ELEMENT + m_settingsModel.increaseAndGetConditionCount());
                m_settingsModel.setRoot(newRoot);
                model.setRoot(newRoot);

                refreshTreeAndExpandRows();

                return;
            }

            if (!root.isGroup()) {
                final ConditionGroupUI newRoot = new ConditionGroupUI(
                    "connection" + m_settingsModel.increaseAndgetConditionGroupCount(), LogicalOperator.AND);
                newRoot.add((ConditionUI)model.getRoot());

                newRoot.add(new ConditionElementUI(
                    PREFIX_FOR_CONDITION_ELEMENT + m_settingsModel.increaseAndGetConditionCount()));
                m_settingsModel.setRoot(newRoot);
                model.setRoot(newRoot);
                refreshExpandAndSelect(newRoot);

            } else {
                final ConditionUI selectedNode = (ConditionUI)m_tree.getLastSelectedPathComponent();
                final ConditionGroupUI node;

                if (selectedNode == null) {
                    node = (ConditionGroupUI)root;
                } else if (!selectedNode.isGroup()) {
                    node = (ConditionGroupUI)selectedNode.getParent();
                } else {
                    node = (ConditionGroupUI)selectedNode;
                }
                node.add(new ConditionElementUI(
                    PREFIX_FOR_CONDITION_ELEMENT + m_settingsModel.increaseAndGetConditionCount()));
                refreshExpandAndSelect(node);
            }

        };
    }

    private ActionListener getGroupButtonActionListener() {
        return e -> {
            saveConfiguration();
            final ConditionUI node = (ConditionUI)m_tree.getLastSelectedPathComponent();

            if (node != null) {
                final ConditionGroupUI newGroup = new ConditionGroupUI(
                    "connection" + m_settingsModel.increaseAndgetConditionGroupCount(), LogicalOperator.AND);

                final ConditionGroupUI parent = (ConditionGroupUI)node.getParent();
                newGroup.add(node);

                if (parent == null) {
                    final DefaultTreeModel model = (DefaultTreeModel)m_tree.getModel();
                    m_settingsModel.setRoot(newGroup);
                    model.setRoot(newGroup);
                } else {
                    parent.add(newGroup);
                    parent.removeCondition(node);
                }

                refreshExpandAndSelect(newGroup);
            }
        };
    }

    private ActionListener getUngroupButtonActionListener() {
        return e -> {
            final ConditionUI node = (ConditionUI)m_tree.getLastSelectedPathComponent();

            if (node != null && node.isGroup()) {

                final ConditionGroupUI parent = (ConditionGroupUI)node.getParent();
                final List<ConditionUI> elements = ((ConditionGroupUI)node).getConditions();
                elements.stream().forEach(parent::add);

                final DefaultTreeModel model = (DefaultTreeModel)m_tree.getModel();

                parent.removeCondition(node);
                model.removeNodeFromParent(node);
                refreshTreeAndExpandRows();
            }
        };
    }

    private ActionListener getDeleteButtonActionListener() {
        return e -> {
            final ConditionUI node = (ConditionUI)m_tree.getLastSelectedPathComponent();
            if (node != null) {
                if (node.isRoot()) {
                    resetTree();
                    m_settingsModel.resetConditionGroupCount();
                } else {
                    removeElementsRecursively(node);
                }
            }
        };
    }

    private void resetTree() {
        m_tree.setModel(new DefaultTreeModel(null));
        m_settingsModel.setRoot(null);
        refreshTreeAndExpandRows();
        m_settingsModel.resetConditionCount();
    }

    private void removeElementsRecursively(final ConditionUI node) {
        ConditionGroupUI parentElement = (ConditionGroupUI)node.getParent();
        final DefaultTreeModel model = ((DefaultTreeModel)m_tree.getModel());
        ConditionUI currentNode = node;
        model.removeNodeFromParent(currentNode);
        parentElement.removeCondition(currentNode);
        while (parentElement.getChildCount() == 0) {
            if (parentElement.isRoot()) {
                resetTree();
                return;
            } else {
                currentNode = parentElement;
                parentElement = (ConditionGroupUI)parentElement.getParent();
                model.removeNodeFromParent(currentNode);
                parentElement.removeCondition(currentNode);
            }
        }
    }

    private void refreshTreeAndExpandRows() {
        refreshExpandAndSelect(null);
    }

    private void refreshExpandAndSelect(final ConditionUI element) {
        final DefaultTreeModel model = (DefaultTreeModel)m_tree.getModel();
        model.reload();

        if (element != null) {
            m_tree.setSelectionPath(new TreePath(element));
        }

        for (int i = 0; i < m_tree.getRowCount(); i++) {
            m_tree.expandRow(i);
        }
    }

    /**
     * Loads the configuration.
     *
     * @param settingsModel the {@link SettingsModelConditionFilter} object
     */
    public void loadConfiguration(final SettingsModelConditionFilter settingsModel) {
        m_settingsModel = settingsModel;
        m_tree.setModel(new DefaultTreeModel(settingsModel.getRootUI()));
        refreshTreeAndExpandRows();
    }

    /**
     * Saves the configuration.
     */
    public void saveConfiguration() {
        m_conditionEditorPanel.saveConditionValueToModel();
    }

}
