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
 *   Mar 25, 2018 (Viktor Buria): created
 */
package org.knime.database.node.component.sqleditor.fragment;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

import org.fife.ui.autocomplete.Completion;
import org.fife.ui.autocomplete.CompletionProvider;
import org.fife.ui.autocomplete.ShorthandCompletion;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.util.FlowVariableListCellRenderer;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.node.component.sqleditor.completion.AutoCompletable;
import org.knime.database.node.component.sqleditor.completion.CompletionType;

/**
 * The SQL editor's tool-frame fragment to show flow variables.
 *
 * @author Viktor Buria
 */
public class FlowVariableFragment extends AbstractEditorFragment implements AutoCompletable {

    private final DefaultListModel<FlowVariable> m_flowVariablesModel = new DefaultListModel<>();

    private final JList<FlowVariable> m_flowVariablesList = new JList<>(m_flowVariablesModel);

    /**
     * Constructor for {@code FlowVariables}.
     *
     * @param onValueSelection the function to be called on selecting value and triggered by double-click
     */
    public FlowVariableFragment(final Consumer<String> onValueSelection) {
        super(onValueSelection);
    }

    /**
     * Updates flow variables.
     *
     * @param flowVariables the collection of {@link FlowVariable}
     */
    public void updateFlowVariables(final Collection<FlowVariable> flowVariables) {
        m_flowVariablesModel.clear();
        for (final FlowVariable var : flowVariables) {
            m_flowVariablesModel.addElement(var);
        }
    }

    @Override
    public JPanel createPanel(final Dimension preferredSize) {
        final JPanel variablesPanel = new JPanel(new BorderLayout());
        variablesPanel.setPreferredSize(preferredSize);

        final JLabel variablesLabel = new JLabel("Flow Variable List");
        variablesLabel.setBorder(EMPTY_BORDER);
        variablesPanel.add(variablesLabel, BorderLayout.NORTH);

        variablesPanel.add(new JScrollPane(m_flowVariablesList), BorderLayout.CENTER);
        m_flowVariablesList.setCellRenderer(new FlowVariableListCellRenderer());
        m_flowVariablesList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        m_flowVariablesList.addKeyListener(new KeyAdapter() {
            /** {@inheritDoc} */
            @Override
            public void keyTyped(final KeyEvent evt) {
                if (evt.getKeyChar() == KeyEvent.VK_ENTER) {
                    onSelectionInFlowVariableList();
                }
            }
        });

        m_flowVariablesList.addMouseListener(new MouseAdapter() {
            /**
             * {@inheritDoc}
             */
            @Override
            public void mouseClicked(final MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    onSelectionInFlowVariableList();
                }
            }
        });
        return variablesPanel;
    }

    private void onSelectionInFlowVariableList() {
        final FlowVariable selected = m_flowVariablesList.getSelectedValue();
        if (selected != null) {
            final String text = FlowVariableResolver.getPlaceHolderForVariable(selected);

            m_flowVariablesList.clearSelection();

            getOnValueSelection().accept(text);
        }
    }

    @Override
    public Map<CompletionType, Set<Completion>> createAutoCompletions(final CompletionProvider completionProvider) {
        final Set<Completion> completions = new HashSet<>();

        final Enumeration<FlowVariable> flowVariables = m_flowVariablesModel.elements();
        while (flowVariables.hasMoreElements()) {
            final FlowVariable flowVariable = flowVariables.nextElement();
            final String replacement = FlowVariableResolver.getPlaceHolderForVariable(flowVariable);
            final String description = "Flow Variable (" + flowVariable.getType() + ")";
            final ShorthandCompletion completion =
                new ShorthandCompletion(completionProvider, flowVariable.getName(), replacement, description);
            completion.setIcon(CompletionType.FLOW_VARIABLE.getIcon());
            completions.add(completion);
        }

        return Collections.singletonMap(CompletionType.FLOW_VARIABLE, completions);
    }

}
