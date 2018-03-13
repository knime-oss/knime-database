package org.knime.database.node.manipulation.query;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Collections;
import java.util.function.Consumer;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.DBAgent;
import org.knime.database.node.manipulation.query.completion.AutoCompletionResolver;
import org.knime.database.node.manipulation.query.panel.SQLTextEditor;
import org.knime.database.node.manipulation.query.panel.ToolWindow;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * Dialog class for database query node.
 *
 * @author Viktor Buria
 */
public class DBQueryNodeDialog extends NodeDialogPane {

    private final SQLTextEditor m_sqlEditor;

    private final ToolWindow m_toolWindow;

    private final AutoCompletionResolver m_completionResolver;

    /**
     * Creates new dialog.
     */
    DBQueryNodeDialog() {
        final JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());

        m_sqlEditor = new SQLTextEditor();

        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());

        final Consumer<String> onSelection = m_sqlEditor::replaceSelection;
        final Runnable onMetadataRefresh = m_completionResolver::refreshDatabaseSchemaCompletions;
        m_toolWindow = new ToolWindow(onSelection, onMetadataRefresh);

        final JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplitPane.setLeftComponent(m_toolWindow.getToolWindowPanel());
        mainSplitPane.setRightComponent(m_sqlEditor.getEditorPanel());
        mainPanel.add(new JScrollPane(mainSplitPane), BorderLayout.CENTER);

        addTab("Settings", mainPanel);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        settings.addString(DBQueryNodeModel.CFG_SQL_STATEMENT, m_sqlEditor.getText());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBDataPortObjectSpec portObjectSpec = (DBDataPortObjectSpec)specs[0];
        try {

            m_sqlEditor.setText(
                settings.getString(DBQueryNodeModel.CFG_SQL_STATEMENT, DBQueryNodeModel.getDefaultSQLStatement()));

            if (portObjectSpec != null) {
                final DBSession session = portObjectSpec.getDBSession();
                final DBTableSpec dbSpec = portObjectSpec.getData().getDBTableSpec();
                final Collection<FlowVariable> flowVariables = getAvailableFlowVariables().values();

                final DBAgent agent = session.getAgent();
                m_toolWindow.setSQLDialect(agent.getDialect(), agent.getDialectParameters());
                m_toolWindow.updateDBColumns(dbSpec);
                m_toolWindow.updateFlowVariables(flowVariables);
                m_toolWindow.setMetadataProvider(agent.getDBMetadataProvider());

                m_completionResolver.refreshDBSessionVariables(session);
                m_completionResolver.refreshCommonCompletions(dbSpec, flowVariables);
            } else {
                m_toolWindow.updateDBColumns(null);
                m_toolWindow.updateFlowVariables(Collections.emptyList());
                m_toolWindow.setMetadataProvider(null);

                m_completionResolver.refreshDBSessionVariables(null);
                m_completionResolver.refreshToDefaultCompletions();
            }
            m_completionResolver.installAutoCompletionIntoEditor();

        } catch (SQLException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }
}
