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
 *   2018. febr. 22. (Viktor Buria): created
 */
package org.knime.database.node.io.parameterizedquery;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;

import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.data.DataTable;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.DataAwareNodeDialogPane;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.database.DatabaseQueryConnectionSettings;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.util.Pair;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.component.sqleditor.SQLTextEditor;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;

/**
 * The {@code NodeDialog} for the parameterized database query node.
 *
 * @author Viktor Buria
 */
public class ParameterizedDBSQLQueryNodeDialog extends DataAwareNodeDialogPane implements FlowVariableProvider {

    private final SQLTextEditor m_sqlEditor;

    private final ParametrizedSQLQueryToolFrame m_toolFrame;

    private final AutoCompletionResolver m_completionResolver;

    private final SettingsModelBoolean m_appendInputColsModel =
        ParameterizedDBSQLQueryNodeModel.createAppendInputColsModel();

    private final SettingsModelBoolean m_includeEmptyResultsModel =
        ParameterizedDBSQLQueryNodeModel.createIncludeEmptyResultsModel();

    private final SettingsModelBoolean m_retainAllColumnsModel =
        ParameterizedDBSQLQueryNodeModel.createRetainAllColumnsModel();

    private final SettingsModelBoolean m_failIfExceptionModel =
        ParameterizedDBSQLQueryNodeModel.createFailIfExceptionModel();

    private final DialogComponentDataTypeMapping<SQLType> m_knimeToExternalComponent;

    private final DialogComponentDataTypeMapping<SQLType> m_externalToKnimeComponent;

    private String m_inputQuery = null;

    private DataTableSpec m_dataTableSpec = null; //for preview panel

    /**
     * Constructor for {@code ParameterizedDBSQLQueryNodeDialog}.
     */
    public ParameterizedDBSQLQueryNodeDialog() {
        final JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        m_sqlEditor = new SQLTextEditor(false, (editedQuery, session) -> {
            final String quertyWithoutPlaceholder =
                editedQuery.replaceAll(DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER, "(" + m_inputQuery + ")");
            final String query =
                FlowVariableResolver.parse(quertyWithoutPlaceholder, ParameterizedDBSQLQueryNodeDialog.this);

            final Pair<SQLQuery, List<String>> parsingResult =
                new SQLStatementParser(ParameterizedDBSQLQueryNodeDialog.this).parseSQLStatement(query, m_dataTableSpec,
                    m_inputQuery);

            return parsingResult.getFirst();
        });

        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());

        final Consumer<String> onSelection = m_sqlEditor::replaceSelection;
        m_toolFrame = new ParametrizedSQLQueryToolFrame(onSelection, m_completionResolver);

        final JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplitPane.setLeftComponent(m_toolFrame.getToolFramePanel());
        mainSplitPane.setRightComponent(m_sqlEditor.getEditorPanel());
        mainPanel.add(new JScrollPane(mainSplitPane), BorderLayout.CENTER);
        mainPanel.add(createOptionsPanel(), BorderLayout.SOUTH);

        addTab("DB Looper", mainPanel);

        // Input type mapping
        m_externalToKnimeComponent =
            new DialogComponentDataTypeMapping<>(ParameterizedDBSQLQueryNodeModel.createExternalToKnimeMapping());
        addTypeMappingTab("Input Type Mapping", m_externalToKnimeComponent);

        // Output type mapping
        m_knimeToExternalComponent =
            new DialogComponentDataTypeMapping<>(ParameterizedDBSQLQueryNodeModel.createKnimeToExternalMapping());
        addTypeMappingTab("Output Type Mapping", m_knimeToExternalComponent);
    }

    private JPanel createOptionsPanel() {
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLoweredBevelBorder(),
            BorderFactory.createTitledBorder("Options")));

        final Box optionsBox = Box.createHorizontalBox();
        optionsBox.add(new DialogComponentBoolean(m_appendInputColsModel, "Append input columns").getComponentPanel());
        optionsBox
            .add(new DialogComponentBoolean(m_includeEmptyResultsModel, "Include empty results").getComponentPanel());
        optionsBox.add(new DialogComponentBoolean(m_retainAllColumnsModel, "Retain all columns").getComponentPanel());
        optionsBox.add(new DialogComponentBoolean(m_failIfExceptionModel, "Fail on error").getComponentPanel());

        panel.add(optionsBox, BorderLayout.CENTER);
        m_appendInputColsModel.addChangeListener(l -> {
            m_includeEmptyResultsModel.setEnabled(m_appendInputColsModel.getBooleanValue());
            m_retainAllColumnsModel.setEnabled(m_appendInputColsModel.getBooleanValue());
        });

        return panel;
    }

    @Override
    public boolean closeOnESC() {
        // Do not close the dialog when ESC is pressed.
        // Allows the SQ editor to use ESC to cancel the code completion assistant.
        return false;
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
        m_appendInputColsModel.saveSettingsTo(settings);
        m_includeEmptyResultsModel.saveSettingsTo(settings);
        m_retainAllColumnsModel.saveSettingsTo(settings);
        m_failIfExceptionModel.saveSettingsTo(settings);
        m_knimeToExternalComponent.saveSettingsTo(settings);
        m_externalToKnimeComponent.saveSettingsTo(settings);
        settings.addString(ParameterizedDBSQLQueryNodeModel.CFG_SQL_STATEMENT, m_sqlEditor.getText());
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        m_sqlEditor.disableEvaluation("To evaluate please execute all upstream nodes");

        m_dataTableSpec = DBNodeDialogHelper.asDataTableSpec(specs[0]);

        final DBDataPortObjectSpec dbPortSpec = DBNodeDialogHelper.asDBDataPortObjectSpec(specs[1], false);
        try {
            m_appendInputColsModel.loadSettingsFrom(settings);
            m_includeEmptyResultsModel.loadSettingsFrom(settings);
            m_retainAllColumnsModel.loadSettingsFrom(settings);
            m_failIfExceptionModel.loadSettingsFrom(settings);
            m_knimeToExternalComponent.setKnimeSourceTableSpecification(m_dataTableSpec);
            final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier;
            if (dbPortSpec != null) {
                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbPortSpec.getDBSession().getDBType());
                m_knimeToExternalComponent.setMappingService(mappingService);
                m_externalToKnimeComponent.setMappingService(mappingService);

                final DataTypeMappingConfiguration<SQLType> knimeToExternal;
                final DataTypeMappingConfiguration<SQLType> externalToKnime;
                try {
                    knimeToExternal = dbPortSpec.getKnimeToExternalTypeMapping().resolve(mappingService,
                        DataTypeMappingDirection.KNIME_TO_EXTERNAL);
                    externalToKnime = dbPortSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
                        DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                } catch (final InvalidSettingsException e) {
                    throw new NotConfigurableException(e.getMessage(), e);
                }
                m_knimeToExternalComponent.setInputDataTypeMappingConfiguration(knimeToExternal);
                m_externalToKnimeComponent.setInputDataTypeMappingConfiguration(externalToKnime);

                externalToKnimeSupplier = () -> externalToKnime.with(m_externalToKnimeComponent
                    .getDataTypeMappingModel().getDataTypeMappingConfiguration(mappingService));
            } else {
                externalToKnimeSupplier = null;
            }
            m_knimeToExternalComponent.loadSettingsFrom(settings, specs);
            try {
                m_sqlEditor.setText(settings.getString(ParameterizedDBSQLQueryNodeModel.CFG_SQL_STATEMENT,
                    ParameterizedDBSQLQueryNodeModel.DEFAULT_SQL_STATEMENT));

                m_toolFrame.updateDataColumns(m_dataTableSpec);

                final Collection<FlowVariable> flowVariables = getAvailableFlowVariables().values();
                m_toolFrame.updateFlowVariables(flowVariables);

                if (dbPortSpec != null) {
                    final DBSession session = dbPortSpec.getDBSession();
                    final DBTableSpec dbSpec = dbPortSpec.getData().getDBTableSpec();

                    if (m_sqlEditor.getText().equals(ParameterizedDBSQLQueryNodeModel.DEFAULT_SQL_STATEMENT)) {
                        m_sqlEditor.setText(
                            ParameterizedDBSQLQueryNodeModel.getDefaultSqlStatementWithAlias(session.getDialect()));
                    }
                    m_sqlEditor.setDBSession(session);
                    m_sqlEditor.setDataTypeMapping(externalToKnimeSupplier);
                    m_inputQuery = dbPortSpec.getData().getQuery().getQuery();
                    m_toolFrame.setSQLDialect(session.getDialect());
                    m_toolFrame.setMetadataReader(session.getAgent(DBMetadataReader.class));
                    m_toolFrame.setDataTypeMapping(externalToKnimeSupplier);
                    m_toolFrame.updateDBColumns(dbSpec);
                    m_toolFrame.updateMetadataBrowserUI();

                    m_completionResolver.setDBSession(session);
                    m_completionResolver.refreshCommonCompletions();

                    m_externalToKnimeComponent
                        .setExternalSourceTableSpecification(dbSpec == null ? null : dbSpec.toExternalDataTableSpec());
                } else {
                    m_toolFrame.setMetadataReader(null);
                    m_toolFrame.setDataTypeMapping(null);
                    m_toolFrame.updateDBColumns(null);

                    m_completionResolver.setDBSession(null);
                    m_completionResolver.refreshToDefaultCompletions();

                    m_externalToKnimeComponent.setExternalSourceTableSpecification(null);
                }

                m_completionResolver.installAutoCompletionIntoEditor();

                m_externalToKnimeComponent.loadSettingsFrom(settings, specs);
            } catch (SQLException e) {
                throw new NotConfigurableException(e.getMessage());
            }
        } catch (InvalidSettingsException ex) {
            m_appendInputColsModel.setBooleanValue(ParameterizedDBSQLQueryNodeModel.DEFAULT_APPEND_INPUT_COLUMNS);
            m_includeEmptyResultsModel.setBooleanValue(ParameterizedDBSQLQueryNodeModel.DEFAULT_INCLUDE_EMPTY_RESULTS);
            m_retainAllColumnsModel.setBooleanValue(ParameterizedDBSQLQueryNodeModel.DEFAULT_RETAIN_ALL_COLUMNS);
            m_failIfExceptionModel.setBooleanValue(ParameterizedDBSQLQueryNodeModel.DEFAULT_FAIL_IF_EXCEPTION);
            // null -> default mappings.
            m_knimeToExternalComponent.getDataTypeMappingModel().setDataTypeMappingConfiguration(null);
            m_externalToKnimeComponent.getDataTypeMappingModel().setDataTypeMappingConfiguration(null);
        }
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObject[] input)
        throws NotConfigurableException {
        final DBDataPortObjectSpec dbPortSpec = input[1] == null ? null : ((DBDataPortObject)input[1]).getSpec();
        final DataTableSpec tableSpec = input[0] == null ? null : ((DataTable)input[0]).getDataTableSpec();

        final PortObjectSpec[] specs = new PortObjectSpec[]{tableSpec, dbPortSpec};

        loadSettingsFrom(settings, specs);

        m_sqlEditor.enableEvaluation();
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
}
