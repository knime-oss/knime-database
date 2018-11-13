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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.executor;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.sqleditor.SQLTextEditor;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Dialog class for database sql executor node.
 *
 * @author Mor Kalla
 */
public class DBExecutorNodeDialog extends NodeDialogPane {

    private static final String LABEL_MULTIPLE_STATEMENT = "Support multiple SQL statements";

    private static final String LABEL_STATEMENT_SEPARATOR = "SQL Statement separator: ";

    private final SQLTextEditor m_sqlEditor;

    private final DBExecutorToolFrame m_toolFrame;

    private final AutoCompletionResolver m_completionResolver;

    private final SettingsModelBoolean m_multipleStatement = DBExecutorNodeModel.createMultipleStatementColsModel();

    private final JTextField m_separator = new JTextField(20);

    /**
     * Constructor for DBExecutorNodeDialog.
     */
    DBExecutorNodeDialog() {
        final JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());

        m_sqlEditor = new SQLTextEditor(true, null);

        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());

        m_toolFrame = new DBExecutorToolFrame(m_sqlEditor::replaceSelection, m_completionResolver);

        m_separator.setEnabled(DBExecutorNodeModel.DEFAULT_VALUE_MULTIPLE_STATEMENT);

        final JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplitPane.setLeftComponent(m_toolFrame.getToolFramePanel());
        mainSplitPane.setRightComponent(m_sqlEditor.getEditorPanel());
        mainPanel.add(new JScrollPane(mainSplitPane), BorderLayout.CENTER);
        mainPanel.add(createOptionsPanel(), BorderLayout.SOUTH);

        addTab("Config", mainPanel);
    }

    private JPanel createOptionsPanel() {
        final JPanel borderedPanel = new JPanel(new BorderLayout());
        borderedPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLoweredBevelBorder(),
            BorderFactory.createTitledBorder("Options")));

        final JPanel panel = new JPanel(new FlowLayout());
        panel.add(new DialogComponentBoolean(m_multipleStatement, LABEL_MULTIPLE_STATEMENT).getComponentPanel());

        panel.add(new JLabel(LABEL_STATEMENT_SEPARATOR));
        panel.add(m_separator);

        borderedPanel.add(panel, BorderLayout.CENTER);

        m_multipleStatement.addChangeListener(l -> {
            m_separator.setEnabled(m_multipleStatement.getBooleanValue());
        });

        return panel;
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBSessionPortObjectSpec sessionSpec = DBNodeDialogHelper.asDBSessionPortObjectSpec(specs[0], false);

        loadValuesFromSettings(settings);

        try {
            m_toolFrame.updateFlowVariables(getAvailableFlowVariables().values());

            if (sessionSpec != null) {
                try {
                    updateUIToolVariablesFromSession(sessionSpec);
                } catch (final InvalidSettingsException exception) {
                    throw new NotConfigurableException(exception.getMessage(), exception);
                }
                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(sessionSpec.getDBSession().getDBType());
                try {
                    m_sqlEditor.setDBSession(sessionSpec.getDBSession(), sessionSpec.getExternalToKnimeTypeMapping()
                        .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME));
                } catch (final InvalidSettingsException exception) {
                    throw new NotConfigurableException(exception.getMessage(), exception);
                }
            } else {
                updateUIToolVariablesToNull();
            }
            m_completionResolver.installAutoCompletionIntoEditor();

        } catch (SQLException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }

    }

    private void loadValuesFromSettings(final NodeSettingsRO settings) {
        try {
            m_multipleStatement.loadSettingsFrom(settings);
        } catch (InvalidSettingsException ex) {
            m_multipleStatement.setBooleanValue(DBExecutorNodeModel.DEFAULT_VALUE_MULTIPLE_STATEMENT);
        }

        m_separator.setText(settings.getString(DBExecutorNodeModel.CFG_STATEMENT_SEPARATOR,
            DBExecutorNodeModel.DEFAULT_VALUE_STATEMENT_SEPARATOR));
        m_sqlEditor.setText(
            settings.getString(DBExecutorNodeModel.CFG_STATEMENT, DBExecutorNodeModel.DEFAULT_VALUE_STATEMENT));
    }

    private void updateUIToolVariablesFromSession(final DBSessionPortObjectSpec sessionPortObjectSpec)
        throws InvalidSettingsException, SQLException {
        final DBSession session = sessionPortObjectSpec.getDBSession();

        m_toolFrame.setSQLDialect(session.getDialect());
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        m_toolFrame.setMetadataReader(session.getAgent(DBMetadataReader.class), sessionPortObjectSpec
            .getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME));
        m_toolFrame.updateMetadataBrowserUI();

        m_completionResolver.setDBSession(session);
        m_completionResolver.refreshCommonCompletions();
    }

    private void updateUIToolVariablesToNull() throws SQLException {
        m_toolFrame.setMetadataReader(null, null);

        m_completionResolver.setDBSession(null);
        m_completionResolver.refreshToDefaultCompletions();
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        settings.addString(DBExecutorNodeModel.CFG_STATEMENT_SEPARATOR, m_separator.getText());
        settings.addString(DBExecutorNodeModel.CFG_STATEMENT, m_sqlEditor.getText());
        m_multipleStatement.saveSettingsTo(settings);
    }

    @Override
    public boolean closeOnESC() {
        return false;
    }

}
