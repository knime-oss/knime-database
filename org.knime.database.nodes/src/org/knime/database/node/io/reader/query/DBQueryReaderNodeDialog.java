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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.io.reader.query;

import static org.knime.node.datatype.mapping.DialogComponentDataTypeMapping.TAB_EXTERNAL_TO_KNIME;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.component.sqleditor.SQLTextEditor;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.node.manipulation.executor.DBExecutorToolFrame;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;

/**
 * The database query reader node dialog.
 *
 * @author Gal Rubinstein
 */
public class DBQueryReaderNodeDialog extends NodeDialogPane implements FlowVariableProvider {

    private static final String TAB_SETTINGS = "Settings";

    private static final String TYPE_MAPPING_MISSING_INPUT =
            "Type mapping information not available due to missing input connection";

    private final SQLTextEditor m_sqlEditor;

    private final DBExecutorToolFrame m_toolFrame;

    private final AutoCompletionResolver m_completionResolver;

    private final DialogComponentDataTypeMapping<SQLType> m_externalToKnimeComponent =
        new DialogComponentDataTypeMapping<>(DBQueryReaderNodeModel.createExternalToKnimeMappingModel());

    /**
     * Constructor for {@code DBQueryReaderNodeDialog}.
     */
    DBQueryReaderNodeDialog() {
        getPanel().setPreferredSize(new Dimension(980, 600));
        final JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());

        m_sqlEditor = new SQLTextEditor((editedQuery, session) -> {
            final String query = FlowVariableResolver.parse(editedQuery, DBQueryReaderNodeDialog.this);
            return new SQLQuery(query.endsWith(";") ? query.substring(0, query.length() - 1) : query);
        });

        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());

        final Consumer<String> onSelection = m_sqlEditor::replaceSelection;
        m_toolFrame = new DBExecutorToolFrame(onSelection, m_completionResolver);

        final JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplitPane.setLeftComponent(m_toolFrame.getToolFramePanel());

        mainSplitPane.setRightComponent(m_sqlEditor.getEditorComponent());
        mainPanel.add(mainSplitPane, BorderLayout.CENTER);

        addTab(TAB_SETTINGS, mainPanel, false);

        final Box typeMappingBox = new Box(BoxLayout.Y_AXIS);
        typeMappingBox.add(Box.createHorizontalGlue());
        typeMappingBox.add(m_externalToKnimeComponent.getComponentPanel());
        typeMappingBox.add(Box.createHorizontalGlue());
        addTab(DialogComponentDataTypeMapping.TAB_EXTERNAL_TO_KNIME, typeMappingBox);
    }

    @Override
    public boolean closeOnESC() {
        // Do not close the dialog when ESC is pressed.
        // Allows the SQL editor to use ESC to cancel the code completion assistant.
        return false;
    }

    @Override
    public void onClose() {
        m_sqlEditor.cancelExecutingOperations();
        m_toolFrame.cancelExecutingOperations();
        super.onClose();
    }

    @Override
    public String peekFlowVariableString(final String name) {
        final FlowVariable variable = getAvailableFlowVariables().get(name);
        if (variable != null) {
            return variable.getStringValue();
        }
        return null;
    }

    @Override
    public double peekFlowVariableDouble(final String name) {
        final FlowVariable variable = getAvailableFlowVariables().get(name);
        if (variable != null) {
            return variable.getDoubleValue();
        }
        return 0;
    }

    @Override
    public int peekFlowVariableInt(final String name) {
        final FlowVariable variable = getAvailableFlowVariables().get(name);
        if (variable != null) {
            return variable.getIntValue();
        }
        return 0;
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        settings.addString(DBQueryReaderNodeModel.CFG_SQL_STATEMENT, m_sqlEditor.getText());
        m_externalToKnimeComponent.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBSessionPortObjectSpec sessionSpec = DBNodeDialogHelper.asDBSessionPortObjectSpec(specs[0], false);
        final DBSession session = DBNodeDialogHelper.getDBSession(sessionSpec).orElse(null);

        m_sqlEditor.setText(
            settings.getString(DBQueryReaderNodeModel.CFG_SQL_STATEMENT, DBQueryReaderNodeModel.DEFAULT_SQL_STATEMENT));

        m_toolFrame.updateFlowVariables(getAvailableFlowVariables().values());

        try {
            if (sessionSpec != null && session != null) {
                setEnabled(true, TAB_EXTERNAL_TO_KNIME);
                setToolTip(null, TAB_EXTERNAL_TO_KNIME);
                m_externalToKnimeComponent.setDisabled(false);

                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                m_externalToKnimeComponent.setMappingService(mappingService);
                final DataTypeMappingConfiguration<SQLType> externalToKnime =
                        sessionSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
                        DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                m_externalToKnimeComponent.setInputDataTypeMappingConfiguration(externalToKnime);
                final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier =
                    () -> externalToKnime.with(m_externalToKnimeComponent.getDataTypeMappingModel()
                        .getDataTypeMappingConfiguration(mappingService));

                m_sqlEditor.initialize(session, externalToKnimeSupplier);

                m_toolFrame.setDataTypeMapping(externalToKnimeSupplier);
                m_toolFrame.setSQLDialect(session.getDialect());
                m_toolFrame.setMetadataReader(session.getAgent(DBMetadataReader.class));

                m_completionResolver.setDBSession(session);
                m_completionResolver.refreshCommonCompletions();

            } else {
                setSelected(TAB_SETTINGS); //select the first tab to avoid having the disabled tab selected and open
                setEnabled(false, TAB_EXTERNAL_TO_KNIME);
                setToolTip(TYPE_MAPPING_MISSING_INPUT, TAB_EXTERNAL_TO_KNIME);
                m_externalToKnimeComponent.setDisabled(true);

                m_sqlEditor.initialize(null, null);

                m_toolFrame.setDataTypeMapping(null);
                m_toolFrame.setSQLDialect(null);
                m_toolFrame.setMetadataReader(null);

                m_completionResolver.setDBSession(null);
                m_completionResolver.refreshToDefaultCompletions();
            }
        } catch (final SQLException | InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }
        m_externalToKnimeComponent.loadSettingsFrom(settings, specs);

        m_completionResolver.installAutoCompletionIntoEditor();
    }

}
