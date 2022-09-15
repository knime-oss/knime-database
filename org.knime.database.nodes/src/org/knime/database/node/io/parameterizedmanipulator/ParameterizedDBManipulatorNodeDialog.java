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

package org.knime.database.node.io.parameterizedmanipulator;

import static org.knime.database.agent.writer.impl.DefaultDBWriter.ATTRIBUTE_BATCH_PROCESSING_ENABLED;
import static org.knime.database.node.util.DBNodeDialogHelper.getNoSessionTypeMappingMsg;
import static org.knime.node.datatype.mapping.DialogComponentDataTypeMapping.TAB_KNIME_TO_EXTERNAL;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentNumber;
import org.knime.core.node.defaultnodesettings.SettingsModelInteger;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.sqleditor.SQLTextEditor;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;

/**
 * The {@code NodeDialog} for the parameterized db manipulation node.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class ParameterizedDBManipulatorNodeDialog extends NodeDialogPane implements FlowVariableProvider {

    private static final String TAB_SETTINGS = "Settings";

    private final SQLTextEditor m_sqlEditor;

    private final ParametrizedDBManipulatorToolFrame m_toolFrame;

    private final AutoCompletionResolver m_completionResolver;

    private final DialogComponentNumber m_batchSize;

    private final DialogComponentBoolean m_failOnError;

    private final DialogComponentBoolean m_showStatuses;

    private final DialogComponentDataTypeMapping<SQLType> m_knimeToExternalComponent;

    private final ParameterizedDBManipulatorConfig m_config = new ParameterizedDBManipulatorConfig();

    /**
     * Constructor for {@code ParameterizedDBManipulatorNodeDialog}.
     */
    public ParameterizedDBManipulatorNodeDialog() {
        getPanel().setPreferredSize(new Dimension(980, 600));
        final JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        m_sqlEditor = new SQLTextEditor(null);

        m_batchSize = new DialogComponentNumber(m_config.getBatchSize(), "Batch Size:", 1);
        m_failOnError = new DialogComponentBoolean(m_config.getFailOnError(), "Fail on error");
        m_showStatuses = new DialogComponentBoolean(m_config.getShowStatus(),
            "Append manipulation status columns");

        m_completionResolver = new AutoCompletionResolver(m_sqlEditor.getEditor());

        final Consumer<String> onSelection = m_sqlEditor::replaceSelection;
        m_toolFrame = new ParametrizedDBManipulatorToolFrame(onSelection, m_completionResolver);

        final JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplitPane.setLeftComponent(m_toolFrame.getToolFramePanel());
        mainSplitPane.setRightComponent(m_sqlEditor.getEditorComponent());
        mainPanel.add(mainSplitPane, BorderLayout.CENTER);
        mainPanel.add(createOptionsPanel(), BorderLayout.SOUTH);

        addTab(TAB_SETTINGS, mainPanel, false);

        // Output type mapping
        m_knimeToExternalComponent = new DialogComponentDataTypeMapping<>(m_config.getKnimeToExternalMapping());
        addTypeMappingTab(TAB_KNIME_TO_EXTERNAL, m_knimeToExternalComponent);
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

    /**
     * Adds a type mapping component in a new tab to the node's dialog.
     *
     * @param title the title of the new tab.
     * @param typeMappingComponent the component to add.
     */
    private void addTypeMappingTab(final String title,
        final DialogComponentDataTypeMapping<SQLType> typeMappingComponent) {
        final Box typeMappingBox = new Box(BoxLayout.Y_AXIS);
        typeMappingBox.add(Box.createHorizontalGlue());
        typeMappingBox.add(typeMappingComponent.getComponentPanel());
        typeMappingBox.add(Box.createHorizontalGlue());
        addTab(title, typeMappingBox);
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_knimeToExternalComponent.saveSettingsTo(settings);

        m_batchSize.saveSettingsTo(settings);
        m_failOnError.saveSettingsTo(settings);
        m_showStatuses.saveSettingsTo(settings);

        m_config.getSQLStatement().setStringValue(m_sqlEditor.getText());
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        try {
            m_config.loadValidatedSettingsFrom(settings);
        } catch (InvalidSettingsException ex) {
            throw new NotConfigurableException(ex.getMessage(), ex);
        }

        final DataTableSpec dataTableSpec = (DataTableSpec) specs[0]; //can be null

        final DBSessionPortObjectSpec sessionSpec =
            DBNodeDialogHelper.asDBSessionPortObjectSpec(specs[1], false, false);
        final DBSession session = DBNodeDialogHelper.getDBSession(sessionSpec).orElse(null);

        m_sqlEditor.setText(m_config.getSQLStatement().getStringValue());

        m_toolFrame.updateFlowVariables(getAvailableFlowVariables().values());
        m_toolFrame.updateDataColumns(dataTableSpec);

        final boolean batchProcessingEnabled;
        try {

            if (sessionSpec != null && session != null) {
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

                final DataTypeMappingConfiguration<SQLType> externalToKNIME =
                        sessionSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
                            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                m_toolFrame.setDataTypeMapping(() -> externalToKNIME);
                m_toolFrame.setSQLDialect(session.getDialect());
                m_toolFrame.setMetadataReader(session.getAgent(DBMetadataReader.class));

                m_completionResolver.setDBSession(session);
                m_completionResolver.refreshCommonCompletions();

                batchProcessingEnabled =
                        session.getAttributeValues().get(ATTRIBUTE_BATCH_PROCESSING_ENABLED).booleanValue();
            } else {
                setSelected(TAB_SETTINGS); //select the first tab to avoid having the disabled tab selected and open
                setEnabled(false, TAB_KNIME_TO_EXTERNAL);
                setToolTip(getNoSessionTypeMappingMsg(), TAB_KNIME_TO_EXTERNAL);
                m_knimeToExternalComponent.setDisabled(true);

                m_sqlEditor.initialize(null, null);

                m_toolFrame.setDataTypeMapping(null);
                m_toolFrame.setSQLDialect(null);
                m_toolFrame.setMetadataReader(null);

                m_completionResolver.setDBSession(null);
                m_completionResolver.refreshToDefaultCompletions();

                batchProcessingEnabled = true;
            }
        } catch (SQLException | InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }

        m_knimeToExternalComponent.setKnimeSourceTableSpecification(dataTableSpec);
        m_knimeToExternalComponent.loadSettingsFrom(settings, specs);

        m_batchSize.loadSettingsFrom(settings, specs);
        final SettingsModelInteger batchSizeModel = (SettingsModelInteger)m_batchSize.getModel();
        batchSizeModel.setEnabled(batchProcessingEnabled);
        if (batchProcessingEnabled) {
            m_batchSize.setToolTipText(null);
        } else {
            m_batchSize.setToolTipText("Batch processing is not supported by the database.");
            batchSizeModel.setIntValue(1);
        }

        m_failOnError.loadSettingsFrom(settings, specs);
        m_showStatuses.loadSettingsFrom(settings, specs);

        m_completionResolver.installAutoCompletionIntoEditor();
    }

    private JPanel createOptionsPanel() {
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLoweredBevelBorder(),
            BorderFactory.createTitledBorder("Options")));
        final Box optionsBox = Box.createHorizontalBox();
        optionsBox.add(m_batchSize.getComponentPanel());
        optionsBox.add(m_failOnError.getComponentPanel());
        optionsBox.add(m_showStatuses.getComponentPanel());
        panel.add(optionsBox);
        return panel;
    }

}
