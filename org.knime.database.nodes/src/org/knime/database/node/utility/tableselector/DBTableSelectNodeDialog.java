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

package org.knime.database.node.utility.tableselector;

import static org.knime.node.datatype.mapping.DialogComponentDataTypeMapping.TAB_EXTERNAL_TO_KNIME;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Optional;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.border.EmptyBorder;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Triple;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.dbrowser.DBTableSelectorPanel;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedColumnContainerFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionTableFilter;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.component.sqleditor.SQLTextEditor;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionSummary;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;

/**
 * A node dialog for the <em>database table selector</em> node.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBTableSelectNodeDialog extends NodeDialogPane implements FlowVariableProvider {

    private static final String TAB_SETTINGS = "Settings";

    private final SQLTextEditor m_sqlEditor;

    private final AutoCompletionResolver m_completionResolver;

    private final DBTableSelectorPanel m_tableSelectorPanel;

    private final JCheckBox m_customQueryEnabled;

    private final JPanel m_queryInputPanel;

    private final DBTableSelectorToolFrame m_toolFrame;

    private final SettingsModelDBMetadata m_model = DBTableSelectNodeModel.createModel();

    private final DialogComponentDataTypeMapping<SQLType> m_externalToKnimeComponent =
        new DialogComponentDataTypeMapping<>(DBTableSelectNodeModel.createExternalToKnimeMappingModel());

    /**
     * Constructs a {@link DBTableSelectNodeDialog}.
     */
    public DBTableSelectNodeDialog() {

        getPanel().setPreferredSize(new Dimension(600, 370));

        final Triple<FlowVariableModel, FlowVariableModel, FlowVariableModel> fvms =
                m_model.registerVariableModels(this::createFlowVariableModel);

        m_tableSelectorPanel = new DBTableSelectorPanel(null, "DB Table Selector", "Select a table",
            "Database Metadata Browser", new SelectionTableFilter(true), new SelectedColumnContainerFilter(), fvms);
        final JPanel tableSelectorPanelExtPanel = new JPanel(new BorderLayout());
        tableSelectorPanelExtPanel.setBorder(new EmptyBorder(5, 5, 10, 5));
        tableSelectorPanelExtPanel.add(m_tableSelectorPanel, BorderLayout.CENTER);

        m_customQueryEnabled = new JCheckBox("Custom Query");
        final JPanel customQueryEnabledPanel = new JPanel(new BorderLayout());
        customQueryEnabledPanel.add(m_customQueryEnabled, BorderLayout.WEST);
        tableSelectorPanelExtPanel.add(customQueryEnabledPanel, BorderLayout.SOUTH);

        m_sqlEditor = new SQLTextEditor((editedQuery, session) -> {
            return DBTableSelectNodeModel.createSelectFromTableStatement(m_customQueryEnabled.isSelected(),
                m_tableSelectorPanel.toDBColumnContainer(), editedQuery, session, DBTableSelectNodeDialog.this);
        });
        m_customQueryEnabled.addChangeListener(ev -> {
            if (m_customQueryEnabled.isSelected()) {
                if (StringUtils.isBlank(m_sqlEditor.getText())) {
                    m_sqlEditor.setText(DBTableSelectNodeModel.DEFAULT_SQL_STATEMENT);
                }
                showCustomQuery();
            } else {
                hideCustomQuery();
            }
            getPanel().updateUI();
        });
        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());

        m_toolFrame = new DBTableSelectorToolFrame(m_sqlEditor::replaceSelection, m_completionResolver);

        m_queryInputPanel = new JPanel(new BorderLayout());
        final JSplitPane queryInputSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        queryInputSplitPane.setResizeWeight(0.2);
        queryInputSplitPane.setLeftComponent(m_toolFrame.getToolFramePanel());
        queryInputSplitPane.setRightComponent(m_sqlEditor.getEditorComponent());
        m_queryInputPanel.add(queryInputSplitPane, BorderLayout.CENTER);
        m_queryInputPanel.setVisible(false);

        final JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(tableSelectorPanelExtPanel, BorderLayout.NORTH);
        mainPanel.add(m_queryInputPanel, BorderLayout.CENTER);
        addTab(TAB_SETTINGS, mainPanel, false);

        final Box typeMappingBox = new Box(BoxLayout.Y_AXIS);
        typeMappingBox.add(Box.createHorizontalGlue());
        typeMappingBox.add(m_externalToKnimeComponent.getComponentPanel());
        typeMappingBox.add(Box.createHorizontalGlue());
        addTab(TAB_EXTERNAL_TO_KNIME, typeMappingBox);
    }

    @Override
    public boolean closeOnESC() {
        return false;
    }

    @Override
    public void onClose() {
        m_sqlEditor.cancelExecutingOperations();
        m_toolFrame.cancelExecutingOperations();
        super.onClose();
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
    public String peekFlowVariableString(final String name) {
        final FlowVariable variable = getAvailableFlowVariables().get(name);
        if (variable != null) {
            return variable.getStringValue();
        }
        return null;
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_model.setValues(m_tableSelectorPanel.getDatabase(), m_tableSelectorPanel.getSchema(),
            m_tableSelectorPanel.getTable());
        m_model.saveSettingsTo(settings);

        m_externalToKnimeComponent.saveSettingsTo(settings);

        settings.addString(DBTableSelectNodeModel.CFG_SQL_STATEMENT, m_sqlEditor.getText());
        settings.addBoolean(DBTableSelectNodeModel.CFG_CUSTOM_QUERY_ENABLE, m_customQueryEnabled.isSelected());
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBSessionPortObjectSpec sessionSpec = DBNodeDialogHelper.asDBSessionPortObjectSpec(specs[0], false);
        final DBSession session = DBNodeDialogHelper.getDBSession(sessionSpec).orElse(null);

        m_sqlEditor.setText(
            settings.getString(DBTableSelectNodeModel.CFG_SQL_STATEMENT, DBTableSelectNodeModel.DEFAULT_SQL_STATEMENT));

        m_toolFrame.updateFlowVariables(getAvailableFlowVariables().values());

        try {
            m_model.loadSettingsFrom(settings);
            m_tableSelectorPanel.setValues(m_model.getDatabase(), m_model.getSchema(), m_model.getTable());
            m_tableSelectorPanel.updateUI();

            final Optional<DBSessionSummary> sessionSummaryOpt =
                sessionSpec != null ? sessionSpec.getSessionSummary() : Optional.empty();
            final Optional<DBMetadataReader> metadataReaderOpt;
            final Optional<DBDataTypeMappingConfigurationSupplier> externalToKnimeSupplierOpt;
            if (session != null) {
                setEnabled(true, TAB_EXTERNAL_TO_KNIME);
                setToolTip(null, TAB_EXTERNAL_TO_KNIME);
                m_externalToKnimeComponent.setDisabled(false);

                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                m_externalToKnimeComponent.setMappingService(mappingService);

                @SuppressWarnings("null") //sessionSpec cannot be null as long as the session is not null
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
                final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
                m_toolFrame.setMetadataReader(metadataReader);

                m_completionResolver.setDBSession(session);
                m_completionResolver.refreshCommonCompletions();

                metadataReaderOpt = Optional.of(metadataReader);
                externalToKnimeSupplierOpt = Optional.of(externalToKnimeSupplier);
            } else {
                setSelected(TAB_SETTINGS); //select the first tab to avoid having the disabled tab selected and open
                setEnabled(false, TAB_EXTERNAL_TO_KNIME);
                setToolTip(DBNodeDialogHelper.getNoSessionTypeMappingMsg(), TAB_EXTERNAL_TO_KNIME);
                m_externalToKnimeComponent.setDisabled(true);


                m_sqlEditor.initialize(null, null);

                m_toolFrame.setDataTypeMapping(null);
                m_toolFrame.setSQLDialect(null);
                m_toolFrame.setMetadataReader(null);

                m_completionResolver.setDBSession(null);
                m_completionResolver.refreshToDefaultCompletions();

                metadataReaderOpt = Optional.empty();
                externalToKnimeSupplierOpt = Optional.empty();
            }
            m_tableSelectorPanel.update(sessionSummaryOpt, metadataReaderOpt, externalToKnimeSupplierOpt);
        } catch (SQLException | InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
        m_externalToKnimeComponent.loadSettingsFrom(settings, specs);

        m_completionResolver.installAutoCompletionIntoEditor();

        final boolean customQueryEnabled = settings.getBoolean(DBTableSelectNodeModel.CFG_CUSTOM_QUERY_ENABLE, false);
        m_customQueryEnabled.setSelected(customQueryEnabled);
        if (customQueryEnabled) {
            showCustomQuery();
        }

        m_tableSelectorPanel.updateUI();
    }

    private void showCustomQuery() {
        m_queryInputPanel.setVisible(true);
    }

    private void hideCustomQuery() {
        m_queryInputPanel.setVisible(false);
    }

}
