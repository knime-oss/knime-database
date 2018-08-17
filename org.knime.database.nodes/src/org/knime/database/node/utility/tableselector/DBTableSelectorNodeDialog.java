/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Sep 14, 2017 (Tobias): created
 *   July 13, 2018 (Gal Rubinstein): Modified
 */
package org.knime.database.node.utility.tableselector;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.sql.SQLException;
import java.util.Collection;
import java.util.function.Consumer;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.border.EmptyBorder;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.node.component.dbrowser.DBTableSelectorPanel;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedColumnContainerFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionTableFilter;
import org.knime.database.node.component.sqleditor.SQLTextEditor;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * A node dialog for the <em>database table selector</em> node.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBTableSelectorNodeDialog extends NodeDialogPane {

    private final DBTableSelectorPanel m_tableSelectorPanel;

    private final JCheckBox m_customQueryEnabled;

    private final SQLTextEditor m_sqlEditor;

    private final DBTableSelectorToolFrame m_toolFrame;

    private final AutoCompletionResolver m_completionResolver;

    private final JSplitPane m_queryInputPanel;

    private final SettingsModelDBMetadata m_model = DBTableSelectorNodeModel.createModel();

    /**
     * Constructs a {@link DBTableSelectorNodeDialog}.
     */
    public DBTableSelectorNodeDialog() {

        getPanel().setPreferredSize(new Dimension(850, 450));

        m_tableSelectorPanel = new DBTableSelectorPanel(null, "DB Table Selector", "Select a table",
            "Database Metadata Browser", new SelectionTableFilter(true), new SelectedColumnContainerFilter());
        final JPanel tableSelectorPanelExtPanel = new JPanel(new BorderLayout());
        tableSelectorPanelExtPanel.setBorder(new EmptyBorder(5, 5, 10, 5));
        tableSelectorPanelExtPanel.add(m_tableSelectorPanel, BorderLayout.CENTER);

        m_sqlEditor = new SQLTextEditor(false, new Dimension(400, 150));

        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());

        final Consumer<String> onSelection = m_sqlEditor::replaceSelection;
        m_toolFrame = new DBTableSelectorToolFrame(onSelection, m_completionResolver);

        m_customQueryEnabled = new JCheckBox("Custom Query");
        final JPanel customQueryEnabledPanel = new JPanel(new BorderLayout());
        customQueryEnabledPanel.add(m_customQueryEnabled, BorderLayout.WEST);
        tableSelectorPanelExtPanel.add(customQueryEnabledPanel, BorderLayout.SOUTH);

        m_customQueryEnabled.addChangeListener(ev -> {
            if (m_customQueryEnabled.isSelected()) {
                if (StringUtils.isBlank(m_sqlEditor.getText())) {
                    m_sqlEditor.setText(DBTableSelectorNodeModel.DEFAULT_SQL_STATEMENT);
                }
                showCustomQuery();
            } else {
                hideCustomQuery();
            }
            getPanel().updateUI();
        });

        m_queryInputPanel = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        m_queryInputPanel.setLeftComponent(m_toolFrame.getToolFramePanel());
        m_queryInputPanel.setRightComponent(m_sqlEditor.getEditorPanel());
        m_queryInputPanel.setBorder(new EmptyBorder(0, 5, 0, 5));

        final JPanel mainPanel = new JPanel(new BorderLayout(0, 5));
        mainPanel.add(tableSelectorPanelExtPanel, BorderLayout.NORTH);
        mainPanel.add(m_queryInputPanel, BorderLayout.CENTER);

        addTab("Settings", mainPanel);
    }

    @Override
    public boolean closeOnESC() {
        return false;
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_model.setValues(m_tableSelectorPanel.getSchema(), m_tableSelectorPanel.getTable());
        m_model.saveSettingsTo(settings);
        settings.addString(DBTableSelectorNodeModel.CFG_SQL_STATEMENT, m_sqlEditor.getText());
        settings.addBoolean(DBTableSelectorNodeModel.CFG_CUSTOM_QUERY_ENABLE, m_customQueryEnabled.isSelected());
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBSessionPortObjectSpec portObjectSpec = (DBSessionPortObjectSpec)specs[0];
        m_sqlEditor.setText(settings.getString(DBTableSelectorNodeModel.CFG_SQL_STATEMENT,
            DBTableSelectorNodeModel.DEFAULT_SQL_STATEMENT));

        final Collection<FlowVariable> flowVariables = getAvailableFlowVariables().values();
        m_toolFrame.updateFlowVariables(flowVariables);

        try {
            m_model.loadSettingsFrom(settings);
            m_tableSelectorPanel.setSchema(m_model.getSchema());
            m_tableSelectorPanel.setTable(m_model.getTable());
            m_tableSelectorPanel.updateUI();
            if (portObjectSpec != null) {
                final DBSession session = portObjectSpec.getDBSession();
                final DBMetadataProvider metadataProvider = session.getAgent(DBMetadataProvider.class);
                m_toolFrame.setSQLDialect(session.getDialect());
                m_toolFrame.setMetadataProvider(metadataProvider);
                m_completionResolver.setDBSession(session);
                m_completionResolver.refreshCommonCompletions();
                m_tableSelectorPanel.updateMetadataProvider(metadataProvider);
            } else {
                m_completionResolver.setDBSession(null);
                m_completionResolver.refreshToDefaultCompletions();
                m_tableSelectorPanel.updateMetadataProvider(null);
            }
        } catch (SQLException | InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }

        m_tableSelectorPanel.updateUI();
        m_completionResolver.installAutoCompletionIntoEditor();

        final boolean enableCustomeQueryCB =
            settings.getBoolean(DBTableSelectorNodeModel.CFG_CUSTOM_QUERY_ENABLE, false);
        m_customQueryEnabled.setSelected(enableCustomeQueryCB);
        if (!enableCustomeQueryCB) {
            hideCustomQuery();
        }
    }

    private void showCustomQuery() {
        m_queryInputPanel.setVisible(true);
    }

    private void hideCustomQuery() {
        m_queryInputPanel.setVisible(false);
    }

}
