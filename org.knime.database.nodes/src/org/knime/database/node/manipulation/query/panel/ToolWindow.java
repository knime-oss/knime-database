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
 *   11 ���. 2018 �. (viktor): created
 */
package org.knime.database.node.manipulation.query.panel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collection;
import java.util.function.Consumer;

import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;

import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.util.DataColumnSpecListCellRenderer;
import org.knime.core.node.util.FlowVariableListCellRenderer;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBObject;
import org.knime.database.node.component.dbrowser.DBMetadataBrowser;
import org.knime.database.node.component.dbrowser.DBMetadataTreeBrowserPanel;
import org.knime.database.node.component.dbrowser.DBSearchFilterPanel;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedColumnContainerFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionTableAndColumnFilter;

/**
 * The Tool Window for the database meta-data browser and flow variables.
 *
 * @author Viktor Buria
 */
public class ToolWindow {

    private static final EmptyBorder EMPTY_BORDER = new EmptyBorder(5, 5, 5, 5);

    private static final boolean VIEW_ENABLED = true;

    private static final String NO_SEARCH_LABEL = null;

    private final DefaultListModel<DBColumn> m_dbColumnsModel = new DefaultListModel<>();

    private final JList<DBColumn> m_dbColumnsList = new JList<>(m_dbColumnsModel);

    private final DefaultListModel<FlowVariable> m_flowVariablesModel = new DefaultListModel<>();

    private final JList<FlowVariable> m_flowVariablesList = new JList<>(m_flowVariablesModel);

    private final JComponent m_toolWindowPanel;

    private final Consumer<String> m_onValueSelection;

    private final Runnable m_onMetadataRefresh;

    private DBMetadataBrowser m_metadataBrowser;

    private DBSQLDialect m_dialect;

    private DBSQLDialectParameters m_dialectParameters;

    /**
     * Constructor.
     *
     * @param onValueSelection the {@link Consumer} function for the next events: meta-data, flow variable or database
     *            column selection
     * @param onMetadataRefresh the {@link Runnable} function to react on meta-data refresh event.
     */
    public ToolWindow(final Consumer<String> onValueSelection, final Runnable onMetadataRefresh) {
        m_onValueSelection = onValueSelection;
        m_onMetadataRefresh = onMetadataRefresh;

        m_toolWindowPanel = createToolsPanel();
    }

    /**
     * @return the ToolWindow panel
     */
    public JComponent getToolWindowPanel() {
        return m_toolWindowPanel;
    }

    /**
     * Sets the {@link DBSQLDialect} and the {@link DBSQLDialectParameters} objects.
     *
     * @param dialect the {@link DBSQLDialect}
     * @param dialectParameters the {@link DBSQLDialectParameters}
     */
    public void setSQLDialect(final DBSQLDialect dialect, final DBSQLDialectParameters dialectParameters) {
        m_dialect = dialect;
        m_dialectParameters = dialectParameters;
    }

    /**
     * Sets the {@link DBMetadataProvider} object.
     *
     * @param metadataProvider the latest {@link DBMetadataProvider}
     */
    public void setMetadataProvider(final DBMetadataProvider metadataProvider) {
        m_metadataBrowser.setMetadataProvider(metadataProvider);
    }

    /**
     * Updates database columns model.
     *
     * @param dbSpec a {@link DBTableSpec} object
     */
    public void updateDBColumns(final DBTableSpec dbSpec) {
        m_dbColumnsModel.clear();

        if (dbSpec != null) {
            for (DBColumn colSpec : dbSpec.getColumns()) {
                m_dbColumnsModel.addElement(colSpec);
            }
        }
    }

    /**
     * Updates flow variables.
     *
     * @param flowVariables a collection of {@link FlowVariable} objects
     */
    public void updateFlowVariables(final Collection<FlowVariable> flowVariables) {
        m_flowVariablesModel.clear();
        for (final FlowVariable var : flowVariables) {
            m_flowVariablesModel.addElement(var);
        }
    }

    private JComponent createToolsPanel() {

        /* Create flow variables list */
        final JPanel variablesPanel = createFlowVariablesList();

        /* Create database column list */
        final JPanel dbColumnsPanel = createDatabaseColumnList();

        /* Create flow variables and database columns split pane */
        final JSplitPane variablesAndDbColumnsSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        variablesAndDbColumnsSplitPane.setResizeWeight(0.5);
        variablesAndDbColumnsSplitPane.setOneTouchExpandable(true);
        variablesAndDbColumnsSplitPane.setDividerSize(8);
        variablesAndDbColumnsSplitPane.setLeftComponent(variablesPanel);
        variablesAndDbColumnsSplitPane.setRightComponent(dbColumnsPanel);
        variablesAndDbColumnsSplitPane.setDividerLocation(150);

        /* Create meta-data browser */
        final JPanel metadataBrowserPanel = createMetadataBrowserPanel();

        /* Create tools split pane */
        final JSplitPane toolsSplitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        toolsSplitPane.setResizeWeight(0.5);
        toolsSplitPane.setOneTouchExpandable(true);
        toolsSplitPane.setDividerSize(8);
        toolsSplitPane.setTopComponent(metadataBrowserPanel);
        toolsSplitPane.setBottomComponent(variablesAndDbColumnsSplitPane);
        toolsSplitPane.setDividerLocation(250);

        return toolsSplitPane;
    }

    //-------------------------- Meta-data Browser --------------------------//

    private JPanel createMetadataBrowserPanel() {
        final JPanel metadataBrowserPanel = new JPanel(new BorderLayout());
        metadataBrowserPanel.setPreferredSize(new Dimension(200, 150));

        final JLabel dbMetadataBrowserLabel = new JLabel("Database Metadata Browser");
        dbMetadataBrowserLabel.setBorder(EMPTY_BORDER);
        metadataBrowserPanel.add(dbMetadataBrowserLabel, BorderLayout.NORTH);

        final DBMetadataTreeBrowserPanel metadataBrowser = new DBMetadataTreeBrowserPanel(new ExecutionMonitor(), null,
            new SelectionTableAndColumnFilter(VIEW_ENABLED), new SelectedColumnContainerFilter(),
            this::onDatabaseObjectSelection);

        m_metadataBrowser = metadataBrowser;

        m_metadataBrowser.registerRefreshListener(m_onMetadataRefresh);

        final DBSearchFilterPanel searchFilter = new DBSearchFilterPanel(metadataBrowser, NO_SEARCH_LABEL);

        final JPanel searchAndBrowserPanel = new JPanel(new BorderLayout());
        searchAndBrowserPanel.add(searchFilter, BorderLayout.NORTH);
        searchAndBrowserPanel.add(metadataBrowser, BorderLayout.CENTER);
        metadataBrowserPanel.add(searchAndBrowserPanel, BorderLayout.CENTER);

        return metadataBrowserPanel;
    }

    private void onDatabaseObjectSelection(final DBObject selected) {
        if (selected != null) {
            String name = selected.getName();
            if (m_dialect != null) {
                name = m_dialect.delimitIdentifier(name, m_dialectParameters);
            }

            m_metadataBrowser.clearSelection();

            m_onValueSelection.accept(name);
        }
    }

    //-------------------------- Database Columns List --------------------------//

    private JPanel createDatabaseColumnList() {
        final JPanel dbColumnsPanel = new JPanel(new BorderLayout());
        dbColumnsPanel.setPreferredSize(new Dimension(150, 150));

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
                name = m_dialect.delimitIdentifier(name, m_dialectParameters);
            }

            m_dbColumnsList.clearSelection();

            m_onValueSelection.accept(name);
        }
    }

    //-------------------------- Flow Variables List --------------------------//

    private JPanel createFlowVariablesList() {
        final JPanel variablesPanel = new JPanel(new BorderLayout());
        variablesPanel.setPreferredSize(new Dimension(150, 150));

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

            m_onValueSelection.accept(text);
        }
    }

}
