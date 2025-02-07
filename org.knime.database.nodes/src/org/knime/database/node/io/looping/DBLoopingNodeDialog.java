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
 */

package org.knime.database.node.io.looping;

import static org.knime.database.node.util.DBNodeDialogHelper.getNoSessionTypeMappingMsg;
import static org.knime.node.datatype.mapping.DialogComponentDataTypeMapping.TAB_EXTERNAL_TO_KNIME;
import static org.knime.node.datatype.mapping.DialogComponentDataTypeMapping.TAB_KNIME_TO_EXTERNAL;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentNumber;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.component.sqleditor.SQLTextEditor;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.node.io.parameterizedquery.ParametrizedSQLQueryToolFrame;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;

/**
 * The {@code NodeDialog} for the database looping node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBLoopingNodeDialog extends NodeDialogPane implements FlowVariableProvider {

    private static final String TAB_SETTINGS = "Settings";

    private final SQLTextEditor m_sqlEditor;
    private final ParametrizedSQLQueryToolFrame m_toolFrame;
    private final AutoCompletionResolver m_completionResolver;

    private final DialogComponentBoolean m_readAllComponent;
    private final DialogComponentBoolean m_aggregateByRowComponent;
    private final DialogComponentBoolean m_appendInputColumnsComponent;
    private final DialogComponentBoolean m_includeEmptyResultsComponent;
    private final DialogComponentBoolean m_retainAllColumnsComponent;
    private final DialogComponentBoolean m_failIfExceptionComponent;

    private final DialogComponentNumber m_noValuesComponent;
    private final DialogComponentDataTypeMapping<SQLType> m_knimeToExternalComponent;
    private final DialogComponentDataTypeMapping<SQLType> m_externalToKnimeComponent;

    private final DBLoopingConfig m_config = new DBLoopingConfig();

    /**
     * Constructor for {@code DBLoopingNodeDialog}.
     */
    public DBLoopingNodeDialog() {
        m_readAllComponent = new DialogComponentBoolean(m_config.getReadAll(),
            "Read all");

        m_aggregateByRowComponent = new DialogComponentBoolean(m_config.getAggregateByRow(),
            "Aggregate by row");

        m_appendInputColumnsComponent = new DialogComponentBoolean(m_config.getAppendInputColumns(),
            "Append input columns");

        m_includeEmptyResultsComponent = new DialogComponentBoolean(m_config.getIncludeEmptyResults(),
            "Include empty results");

        m_retainAllColumnsComponent = new DialogComponentBoolean(m_config.getRetainAllColumns(),
            "Retain all columns");

        m_failIfExceptionComponent = new DialogComponentBoolean(m_config.getFailIfException(),
            "Fail on error");

        m_noValuesComponent = new DialogComponentNumber(m_config.getNoValuesPerQuery(),
            "No of values per query", 1);

        m_sqlEditor = new SQLTextEditor(null);
        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());
        m_toolFrame = new ParametrizedSQLQueryToolFrame(m_sqlEditor::replaceSelection, m_completionResolver);

        // Input type mapping
        m_externalToKnimeComponent =
            new DialogComponentDataTypeMapping<>(m_config.getExternalToKnime());
        // Output type mapping
        m_knimeToExternalComponent =
            new DialogComponentDataTypeMapping<>(m_config.getKnimeToExternal());

        createMainPanel();
    }

    private void createMainPanel() {
        getPanel().setPreferredSize(new Dimension(980, 500));
        final JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());

        final JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplitPane.setLeftComponent(m_toolFrame.getToolFramePanel());
        mainSplitPane.setRightComponent(m_sqlEditor.getEditorComponent());
        mainPanel.add(mainSplitPane, BorderLayout.CENTER);
        mainPanel.add(createOptionsPanel(), BorderLayout.SOUTH);

        addTab(TAB_SETTINGS, mainPanel, false);

        addTypeMappingTab(TAB_EXTERNAL_TO_KNIME, m_externalToKnimeComponent);
        addTypeMappingTab(TAB_KNIME_TO_EXTERNAL, m_knimeToExternalComponent);
    }

    private JPanel createOptionsPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(" Loop Settings "));

        final GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.LINE_START;
        c.gridx = 0;
        c.gridy = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(m_noValuesComponent.getComponentPanel(), c);
        c.gridx++;
        panel.add(m_readAllComponent.getComponentPanel(), c);
        c.gridx++;
        panel.add(m_aggregateByRowComponent.getComponentPanel(), c);
        c.gridx++;
        panel.add(m_appendInputColumnsComponent.getComponentPanel(), c);
        c.gridx++;
        panel.add(m_includeEmptyResultsComponent.getComponentPanel(), c);
        c.gridx++;
        panel.add(m_retainAllColumnsComponent.getComponentPanel(), c);
        c.gridx++;
        panel.add(m_failIfExceptionComponent.getComponentPanel(), c);
        c.gridx++;
        c.weightx = 1;
        c.fill = GridBagConstraints.BOTH;
        panel.add(new JLabel(), c);

        m_config.getAppendInputColumns().addChangeListener(e -> {
            m_config.getIncludeEmptyResults().setEnabled(m_config.getAppendInputColumns().getBooleanValue());
            m_config.getRetainAllColumns().setEnabled(m_config.getAppendInputColumns().getBooleanValue());
        });

        m_config.getReadAll().addChangeListener(e -> {
            m_config.getNoValuesPerQuery().setEnabled(!m_config.getReadAll().getBooleanValue());
        });

        return panel;
    }

    @Override
    public boolean closeOnESC() {
        // Do not close the dialog when ESC is pressed.
        // Allows the SQ editor to use ESC to cancel the code completion assistant.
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
        final FlowVariable variable = getSupportedVariables().get(name);
        if (variable != null) {
            return variable.getStringValue();
        }
        return null;
    }

    @Override
    public double peekFlowVariableDouble(final String name) {
        final FlowVariable variable = getSupportedVariables().get(name);
        if (variable != null) {
            return variable.getDoubleValue();
        }
        return 0;
    }

    @Override
    public int peekFlowVariableInt(final String name) {
        final FlowVariable variable = getSupportedVariables().get(name);
        if (variable != null) {
            return variable.getIntValue();
        }
        return 0;
    }

    @SuppressWarnings("deprecation")
    private Map<String, FlowVariable> getSupportedVariables() {
        return getAvailableFlowVariables();
    }

    /**
     * Adds a type mapping component in a new tab to the node's dialog.
     *
     * @param title the title of the new tab.
     * @param typeMappingComponent the component to add.
     */
    protected void addTypeMappingTab(final String title,
        final DialogComponentDataTypeMapping<SQLType> typeMappingComponent) {
        final Box typeMappingBox = new Box(BoxLayout.Y_AXIS);
        typeMappingBox.add(Box.createHorizontalGlue());
        typeMappingBox.add(typeMappingComponent.getComponentPanel());
        typeMappingBox.add(Box.createHorizontalGlue());
        addTab(title, typeMappingBox);
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_config.setSqlStatement(m_sqlEditor.getText());
        m_config.getSqlStatement().saveSettingsTo(settings);

        m_appendInputColumnsComponent.saveSettingsTo(settings);
        m_includeEmptyResultsComponent.saveSettingsTo(settings);
        m_retainAllColumnsComponent.saveSettingsTo(settings);
        m_failIfExceptionComponent.saveSettingsTo(settings);
        m_readAllComponent.saveSettingsTo(settings);
        m_aggregateByRowComponent.saveSettingsTo(settings);
        m_noValuesComponent.saveSettingsTo(settings);

        m_knimeToExternalComponent.saveSettingsTo(settings);
        m_externalToKnimeComponent.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DataTableSpec dataTableSpec = (DataTableSpec) specs[0]; //can be null

        final DBDataPortObjectSpec sessionSpec = DBNodeDialogHelper.asDBDataPortObjectSpec(specs[1], false, false);
        final DBSession session = DBNodeDialogHelper.getDBSession(sessionSpec).orElse(null);

        try {
            m_toolFrame.updateFlowVariables(getSupportedVariables().values());
            m_toolFrame.updateDataColumns(dataTableSpec);

            m_config.getSqlStatement().loadSettingsFrom(settings);
            m_sqlEditor.setText(m_config.getSqlStatement().getStringValue());

            if (sessionSpec != null) {
                final DBTableSpec dbSpec = sessionSpec.getData().getDBTableSpec();
                m_toolFrame.updateDBColumns(dbSpec);
            } else {
                m_toolFrame.updateDBColumns(null);
            }

            if (sessionSpec != null && session != null) {
                setEnabled(true, TAB_EXTERNAL_TO_KNIME);
                setToolTip(null, TAB_EXTERNAL_TO_KNIME);
                m_externalToKnimeComponent.setDisabled(false);

                setEnabled(true, TAB_KNIME_TO_EXTERNAL);
                setToolTip(null, TAB_KNIME_TO_EXTERNAL);
                m_knimeToExternalComponent.setDisabled(false);

                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                m_knimeToExternalComponent.setMappingService(mappingService);
                final DataTypeMappingConfiguration<SQLType> knimeToExternal =
                    sessionSpec.getKnimeToExternalTypeMapping().resolve(mappingService,
                        DataTypeMappingDirection.KNIME_TO_EXTERNAL);
                m_knimeToExternalComponent.setInputDataTypeMappingConfiguration(knimeToExternal);

                m_externalToKnimeComponent.setMappingService(mappingService);
                final DataTypeMappingConfiguration<SQLType> externalToKnime =
                    sessionSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
                        DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                m_externalToKnimeComponent.setInputDataTypeMappingConfiguration(externalToKnime);
                final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier =
                    () -> externalToKnime.with(m_externalToKnimeComponent.getDataTypeMappingModel()
                        .getDataTypeMappingConfiguration(mappingService));

                final DBTableSpec dbSpec = sessionSpec.getData().getDBTableSpec();

                if (StringUtils.isBlank(m_sqlEditor.getText())
                        || m_sqlEditor.getText().equals(DBLoopingNodeModel.DEFAULT_SQL_STATEMENT)) {
                    m_sqlEditor.setText(
                        DBLoopingNodeModel.getDefaultSqlStatementWithAlias(session.getDialect()));
                }

                m_sqlEditor.initialize(session, externalToKnimeSupplier);

                m_toolFrame.setDataTypeMapping(externalToKnimeSupplier);
                m_toolFrame.setSQLDialect(session.getDialect());
                m_toolFrame.setMetadataReader(session.getAgent(DBMetadataReader.class));

                m_completionResolver.setDBSession(session);
                m_completionResolver.refreshCommonCompletions();

                m_externalToKnimeComponent
                    .setExternalSourceTableSpecification(dbSpec == null ? null : dbSpec.toExternalDataTableSpec());
            } else {
                setSelected(TAB_SETTINGS); //select the first tab to avoid having the disabled tab selected and open
                setEnabled(false, TAB_EXTERNAL_TO_KNIME);
                setToolTip(getNoSessionTypeMappingMsg(), TAB_EXTERNAL_TO_KNIME);
                m_externalToKnimeComponent.setDisabled(true);
                setEnabled(false, TAB_KNIME_TO_EXTERNAL);
                setToolTip(getNoSessionTypeMappingMsg(), TAB_KNIME_TO_EXTERNAL);
                m_knimeToExternalComponent.setDisabled(true);

                m_sqlEditor.initialize(null, null);

                m_toolFrame.setDataTypeMapping(null);
                m_toolFrame.setSQLDialect(null);
                m_toolFrame.setMetadataReader(null);

                m_completionResolver.setDBSession(null);
                m_completionResolver.refreshToDefaultCompletions();

                m_externalToKnimeComponent.setExternalSourceTableSpecification(null);
            }
        } catch (SQLException | InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }

        m_appendInputColumnsComponent.loadSettingsFrom(settings, specs);
        m_includeEmptyResultsComponent.loadSettingsFrom(settings, specs);
        m_retainAllColumnsComponent.loadSettingsFrom(settings, specs);
        m_failIfExceptionComponent.loadSettingsFrom(settings, specs);
        m_readAllComponent.loadSettingsFrom(settings, specs);
        m_aggregateByRowComponent.loadSettingsFrom(settings, specs);
        m_noValuesComponent.loadSettingsFrom(settings, specs);

        m_config.getNoValuesPerQuery().setEnabled(!m_config.getReadAll().getBooleanValue());

        m_knimeToExternalComponent.setKnimeSourceTableSpecification(dataTableSpec);
        m_knimeToExternalComponent.loadSettingsFrom(settings, specs);

        m_externalToKnimeComponent.loadSettingsFrom(settings, specs);

        m_completionResolver.installAutoCompletionIntoEditor();
    }
}
