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
 *   2018. June. 16. (Gal Rubinstein): created
 */
package org.knime.database.node.io.reader.query;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Collection;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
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
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.datatype.mapping.DataTypeMappingDirection;
import org.knime.database.node.component.sqleditor.SQLTextEditor;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.node.datatype.mapping.DialogComponentDataTypeMapping;
import org.knime.database.node.datatype.mapping.DialogComponentDatabaseDataTypeMapping;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.manipulation.executor.DBSQLExecutorToolFrame;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * The database query reader node dialog.
 *
 * @author Gal Rubinstein
 */
public class DBQueryReaderNodeDialog extends NodeDialogPane {

    private final SQLTextEditor m_sqlEditor;

    private final DBSQLExecutorToolFrame m_toolFrame;

    private final AutoCompletionResolver m_completionResolver;

    private final DialogComponentDataTypeMapping<SQLType> m_outputTypeMappingComponent;

    /**
     * Constructor for {@code DBQueryReaderNodeDialog}.
     */
    DBQueryReaderNodeDialog() {
        final JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());

        m_sqlEditor = new SQLTextEditor();

        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());

        final Consumer<String> onSelection = m_sqlEditor::replaceSelection;
        m_toolFrame = new DBSQLExecutorToolFrame(onSelection, m_completionResolver);

        final JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplitPane.setLeftComponent(m_toolFrame.getToolFramePanel());

        mainSplitPane.setRightComponent(m_sqlEditor.getEditorPanel()); //rightPanel
        mainPanel.add(new JScrollPane(mainSplitPane), BorderLayout.CENTER);

        addTab("Settings", mainPanel);

        // Output type mapping
        final Box typeMappingBox = new Box(BoxLayout.Y_AXIS);
        typeMappingBox.add(Box.createHorizontalGlue());
        final DialogComponentDataTypeMapping<SQLType> outputTypeMappingComponent =
            new DialogComponentDatabaseDataTypeMapping(new SettingsModelDatabaseDataTypeMapping("output_type_mapping",
                DataTypeMappingDirection.EXTERNAL_TO_KNIME));
        m_outputTypeMappingComponent = outputTypeMappingComponent;
        typeMappingBox.add(outputTypeMappingComponent.getComponentPanel());
        typeMappingBox.add(Box.createHorizontalGlue());
        addTab("Type Mapping", typeMappingBox);
    }

    @Override
    public boolean closeOnESC() {
        // Do not close the dialog when ESC is pressed.
        // Allows the SQ editor to use ESC to cancel the code completion assistant.
        return false;
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        settings.addString(DBQueryReaderNodeModel.CFG_SQL_STATEMENT, m_sqlEditor.getText());
        m_outputTypeMappingComponent.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBSessionPortObjectSpec portObjectSpec = (DBSessionPortObjectSpec)specs[0];

        try {
            m_outputTypeMappingComponent.loadSettingsFrom(settings, specs);

            final String query = settings.getString(DBQueryReaderNodeModel.CFG_SQL_STATEMENT,
                DBQueryReaderNodeModel.DEFAULT_SQL_STATEMENT);
            final Collection<FlowVariable> flowVariables = getAvailableFlowVariables().values();

            m_sqlEditor.setText(query);

            m_toolFrame.updateFlowVariables(flowVariables);

            if (portObjectSpec != null) {
                updateUIToolVariablesFromSession(portObjectSpec.getDBSession());
            } else {
                m_toolFrame.setMetadataProvider(null);

                m_completionResolver.setDBSession(null);
                m_completionResolver.refreshToDefaultCompletions();
            }

            m_completionResolver.installAutoCompletionIntoEditor();

        } catch (SQLException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    private void updateUIToolVariablesFromSession(final DBSession session) throws SQLException {
        m_toolFrame.setSQLDialect(session.getDialect());
        m_toolFrame.setMetadataProvider(session.getAgent(DBMetadataProvider.class));

        m_completionResolver.setDBSession(session);
        m_completionResolver.refreshCommonCompletions();
    }

}
