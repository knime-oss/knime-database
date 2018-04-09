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
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.util.DataColumnSpecListCellRenderer;
import org.knime.database.DBTableSpec;
import org.knime.database.node.component.sqleditor.completion.AutoCompletable;
import org.knime.database.node.component.sqleditor.completion.CompletionType;

/**
 * The SQL editor's tool-frame fragment to show list of input data columns.
 *
 * @author Viktor Buria
 */
public class DataColumnFragment extends AbstractEditorFragment implements AutoCompletable {

    private final DefaultListModel<DataColumnSpec> m_dataColumnsModel = new DefaultListModel<>();

    private final JList<DataColumnSpec> m_dataColumnsList = new JList<>(m_dataColumnsModel);

    /**
     * Constructor for {@code InputParameters}.
     *
     * @param onValueSelection the function to be called on selecting value and triggered by double-click
     */
    public DataColumnFragment(final Consumer<String> onValueSelection) {
        super(onValueSelection);
    }

    /**
     * Updates data columns model.
     *
     * @param dataTable the {@link DBTableSpec} object
     */
    public void updateDataColumns(final DataTableSpec dataTable) {
        m_dataColumnsModel.clear();

        for (DataColumnSpec colSpec : dataTable) {
            m_dataColumnsModel.addElement(colSpec);
        }
    }

    @Override
    public JPanel createPanel(final Dimension preferredSize) {
        final JPanel dataColumnsPanel = new JPanel(new BorderLayout());
        dataColumnsPanel.setPreferredSize(preferredSize);

        final JLabel knimeColumnsLabel = new JLabel("Column List");
        knimeColumnsLabel.setBorder(EMPTY_BORDER);
        dataColumnsPanel.add(knimeColumnsLabel, BorderLayout.NORTH);

        dataColumnsPanel.add(new JScrollPane(m_dataColumnsList), BorderLayout.CENTER);
        m_dataColumnsList.setCellRenderer(new DataColumnSpecListCellRenderer());
        m_dataColumnsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        m_dataColumnsList.addKeyListener(new KeyAdapter() {
            /** {@inheritDoc} */
            @Override
            public void keyTyped(final KeyEvent evt) {
                if (evt.getKeyChar() == KeyEvent.VK_ENTER) {
                    onSelectionInColumnList();
                }
            }

        });
        m_dataColumnsList.addMouseListener(new MouseAdapter() {
            /** {@inheritDoc} */
            @Override
            public void mouseClicked(final MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    onSelectionInColumnList();
                }
            }
        });
        return dataColumnsPanel;
    }

    private void onSelectionInColumnList() {
        final DataColumnSpec selected = m_dataColumnsList.getSelectedValue();
        if (selected != null) {
            String name = selected.getName().replace("$", "\\$");
            name = "$" + name + "$";

            m_dataColumnsList.clearSelection();

            getOnValueSelection().accept(name);
        }
    }

    @Override
    public Map<CompletionType, Set<Completion>> createAutoCompletions(final CompletionProvider completionProvider) {
        final Set<Completion> completions = new HashSet<>();

        final Enumeration<DataColumnSpec> columnsSpecs = m_dataColumnsModel.elements();
        while (columnsSpecs.hasMoreElements()) {
            final DataColumnSpec columnSpec = columnsSpecs.nextElement();
            String name = columnSpec.getName().replace("$", "\\$");
            final String replacement = "$" + name + "$";
            final String description = "Data Column (" + columnSpec.getType() + ")";
            final ShorthandCompletion completion =
                new ShorthandCompletion(completionProvider, name, replacement, description);
            completion.setIcon(CompletionType.DATA_COLUMN.getIcon());
            completions.add(completion);
        }

        return Collections.singletonMap(CompletionType.DATA_COLUMN, completions);
    }

}
