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
import org.knime.core.node.util.DataColumnSpecListCellRenderer;
import org.knime.database.DBTableSpec;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.model.DBColumn;
import org.knime.database.node.component.sqleditor.completion.AutoCompletable;
import org.knime.database.node.component.sqleditor.completion.CompletionType;

/**
 * The SQL editor's tool-frame fragment to show the input SQL query column list.
 *
 * @author Viktor Buria
 */
public class DBColumnFragment extends AbstractEditorFragment implements AutoCompletable {

    private final DefaultListModel<DBColumn> m_dbColumnsModel = new DefaultListModel<>();

    private final JList<DBColumn> m_dbColumnsList = new JList<>(m_dbColumnsModel);

    private DBSQLDialect m_dialect;

    private DBSQLDialectParameters m_dialectParameters;

    /**
     * Constructor for {@code DBColumns}.
     *
     * @param onValueSelection the function to be called on selecting value and triggered by double-click
     */
    public DBColumnFragment(final Consumer<String> onValueSelection) {
        super(onValueSelection);
    }

    /**
     * Sets the {@code DBSQLDialect} and the {@code DBSQLDialectParameters} objects.
     *
     * @param dialect the {@link DBSQLDialect}
     * @param dialectParameters the {@link DBSQLDialectParameters}
     */
    public void setSQLDialect(final DBSQLDialect dialect, final DBSQLDialectParameters dialectParameters) {
        m_dialect = dialect;
        m_dialectParameters = dialectParameters;
    }

    /**
     * Updates database columns model.
     *
     * @param dbTableSpec the {@link DBTableSpec} object
     */
    public void updateDBColumns(final DBTableSpec dbTableSpec) {
        m_dbColumnsModel.clear();

        if (dbTableSpec != null) {
            for (DBColumn colSpec : dbTableSpec.getColumns()) {
                m_dbColumnsModel.addElement(colSpec);
            }
        }
    }

    @Override
    public JPanel createPanel(final Dimension preferredSize) {
        final JPanel dbColumnsPanel = new JPanel(new BorderLayout());
        dbColumnsPanel.setPreferredSize(preferredSize);

        final JLabel dbColumnsLabel = new JLabel("Database Column List");
        dbColumnsLabel.setBorder(EMPTY_BORDER);
        dbColumnsPanel.add(dbColumnsLabel, BorderLayout.NORTH);

        dbColumnsPanel.add(new JScrollPane(m_dbColumnsList), BorderLayout.CENTER);
        m_dbColumnsList.setCellRenderer(new DataColumnSpecListCellRenderer());
        m_dbColumnsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        m_dbColumnsList.addKeyListener(new KeyAdapter() {
            /** {@inheritDoc} */
            @Override
            public void keyTyped(final KeyEvent evt) {
                if (evt.getKeyChar() == KeyEvent.VK_ENTER) {
                    onSelectionInDatabaseList();
                }
            }

        });
        m_dbColumnsList.addMouseListener(new MouseAdapter() {
            /** {@inheritDoc} */
            @Override
            public void mouseClicked(final MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    onSelectionInDatabaseList();
                }
            }
        });
        return dbColumnsPanel;
    }

    private void onSelectionInDatabaseList() {
        final DBColumn selected = m_dbColumnsList.getSelectedValue();
        if (selected != null) {
            String name = selected.getName();
            if (m_dialect != null) {
                name = m_dialect.delimit(name, m_dialectParameters);
            }

            m_dbColumnsList.clearSelection();

            getOnValueSelection().accept(name);
        }
    }

    @Override
    public Map<CompletionType, Set<Completion>> createAutoCompletions(final CompletionProvider completionProvider) {
        final Set<Completion> completions = new HashSet<>();

        final Enumeration<DBColumn> columnsSpecs = m_dbColumnsModel.elements();
        while (columnsSpecs.hasMoreElements()) {
            final DBColumn columnSpec = columnsSpecs.nextElement();
            final String replacement = m_dialect.delimit(columnSpec.getName(), m_dialectParameters);
            final ShorthandCompletion completion =
                new ShorthandCompletion(completionProvider, columnSpec.getName(), replacement, "( from input port )");
            completion.setIcon(CompletionType.DB_COLUMN.getIcon());
            completions.add(completion);
        }

        return Collections.singletonMap(CompletionType.DB_COLUMN, completions);
    }

}
