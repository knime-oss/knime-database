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

package org.knime.database.node.io;

import static org.knime.database.agent.writer.impl.DefaultDBWriter.ATTRIBUTE_BATCH_PROCESSING_ENABLED;
import static org.knime.node.datatype.mapping.DialogComponentDataTypeMapping.TAB_KNIME_TO_EXTERNAL;

import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.sql.SQLType;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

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
import org.knime.core.node.util.filter.column.DataColumnSpecFilterPanel;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.dbrowser.DBTableSelectorDialogComponent;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;

/**
 * Dialog class for database manipulation nodes.
 *
 * @author Mor Kalla
 */
public class DBManipulationNodeDialog extends NodeDialogPane {

    private static final String TAB_SETTINGS = "Settings";

    private static final String TYPE_MAPPING_MISSING_INPUT =
            "Type mapping information not available due to missing input connection";

    private final DBManipulationConfig m_config;

    private DataColumnSpecFilterPanel m_whereColumnsPanel;

    private DataColumnSpecFilterPanel m_setColumnsPanel;

    private final DBTableSelectorDialogComponent m_tableSelector;

    private final DialogComponentNumber m_batchSize;

    private final DialogComponentBoolean m_failOnError;

    private final DialogComponentBoolean m_showStatuses;

    private final DialogComponentBoolean m_disableDbDataPort;

    private final DialogComponentDataTypeMapping<SQLType> m_knimeToExternalComponent;

    private final JPanel m_settingsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

    /**
     * Creates new dialog.
     *
     * @param config the given {@link DBManipulationConfig} to help save load and validate data
     * @param typeName the name of the manipulation type e.g. insert, update, merge or delete for labels in the dialog
     *
     */
    public DBManipulationNodeDialog(final DBManipulationConfig config, final String typeName) {

        m_config = config;
        m_knimeToExternalComponent = new DialogComponentDataTypeMapping<>(config.getKnimeToExternalMapping());

        m_tableSelector = new DBTableSelectorDialogComponent(m_config.getTableSelector(), 1, false,
            "Table to " + typeName.toLowerCase(), "Select a table", "Database Metadata Browser", // Forced line break.
            (keys, type) -> {
                return createFlowVariableModel(keys, type);
            });
        m_batchSize = new DialogComponentNumber(m_config.getBatchSize(), "Batch Size:", 1);
        m_failOnError = new DialogComponentBoolean(m_config.getFailOnError(), "Fail on error");
        m_showStatuses = new DialogComponentBoolean(m_config.getShowStatus(),
            "Append " + typeName.toLowerCase() + " status columns");
        m_disableDbDataPort =
                new DialogComponentBoolean(m_config.getDisableDbDataPort(), "Disable DB Data output port");

        m_settingsPanel.add(m_batchSize.getComponentPanel());
        m_settingsPanel.add(m_failOnError.getComponentPanel());
        m_settingsPanel.add(m_showStatuses.getComponentPanel());
        m_settingsPanel.add(m_disableDbDataPort.getComponentPanel());

        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        panel.add(m_tableSelector.getComponentPanel(), gbc);

        gbc.gridy++;
        panel.add(m_settingsPanel, gbc);

        if (m_config.isSetColumnsAllowed()) {
            m_setColumnsPanel = new DataColumnSpecFilterPanel();
            final JPanel setColumnPanel = new JPanel(new GridLayout(1, 1));
            m_setColumnsPanel.setBorder(BorderFactory
                .createTitledBorder(" Select the columns to " + typeName.toLowerCase() + " (SET in SQL) "));
            setColumnPanel.add(m_setColumnsPanel);

            gbc.gridy++;
            gbc.weighty = 0.5;
            gbc.fill = GridBagConstraints.BOTH;
            panel.add(setColumnPanel, gbc);
        }

        if (m_config.isWhereColumnsAllowed()) {
            m_whereColumnsPanel = new DataColumnSpecFilterPanel();
            final JPanel whereColumnPanel = new JPanel(new GridLayout(1, 1));
            m_whereColumnsPanel
                .setBorder(BorderFactory.createTitledBorder(" Select identification columns (WHERE in SQL) "));
            whereColumnPanel.add(m_whereColumnsPanel);

            gbc.gridy++;
            gbc.weighty = 0.5;
            gbc.fill = GridBagConstraints.BOTH;
            panel.add(whereColumnPanel, gbc);
        }

        final JScrollPane scroll = new JScrollPane(panel);
        addTab(TAB_SETTINGS, scroll);

        final Box typeMappingBox = new Box(BoxLayout.Y_AXIS);
        typeMappingBox.add(Box.createHorizontalGlue());
        typeMappingBox.add(m_knimeToExternalComponent.getComponentPanel());
        typeMappingBox.add(Box.createHorizontalGlue());
        addTab(TAB_KNIME_TO_EXTERNAL, typeMappingBox);
    }

    /**
     * Settings panel that contains the additional setting such as batch size etc. The panel uses the that uses
     * {@link FlowLayout} to place the components next to each other.
     *
     * @return the {@link JPanel} that contains the batch size etc.
     */
    protected JPanel getSettingsPanel() {
        return m_settingsPanel;
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DataTableSpec tableSpec = DBNodeDialogHelper.asDataTableSpec(specs[0]);

        m_tableSelector.loadSettingsFrom(settings, specs);

        if (m_config.isWhereColumnsAllowed()) {
            m_config.getWhereColumns().loadConfigurationInDialog(settings, tableSpec);
            m_whereColumnsPanel.loadConfiguration(m_config.getWhereColumns(), tableSpec);
        }

        if (m_config.isSetColumnsAllowed()) {
            m_config.getSetColumns().loadConfigurationInDialog(settings, tableSpec);
            m_setColumnsPanel.loadConfiguration(m_config.getSetColumns(), tableSpec);
        }

        final DBSessionPortObjectSpec sessionSpec = DBNodeDialogHelper.asDBSessionPortObjectSpec(specs[1], false);
        final DBSession session = DBNodeDialogHelper.getDBSession(sessionSpec).orElse(null);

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

                batchProcessingEnabled =
                        session.getAttributeValues().get(ATTRIBUTE_BATCH_PROCESSING_ENABLED).booleanValue();
            } else {
                setSelected(TAB_SETTINGS); //select the first tab to avoid having the disabled tab selected and open
                setEnabled(false, TAB_KNIME_TO_EXTERNAL);
                setToolTip(TYPE_MAPPING_MISSING_INPUT, TAB_KNIME_TO_EXTERNAL);
                m_knimeToExternalComponent.setDisabled(true);

                batchProcessingEnabled = true;
            }
        } catch (final InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }

        m_knimeToExternalComponent.setKnimeSourceTableSpecification(tableSpec);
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
        m_disableDbDataPort.loadSettingsFrom(settings, specs);

    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_tableSelector.saveSettingsTo(settings);

        if (m_config.isWhereColumnsAllowed()) {
            m_whereColumnsPanel.saveConfiguration(m_config.getWhereColumns());
            m_config.getWhereColumns().saveConfiguration(settings);
        }

        if (m_config.isSetColumnsAllowed()) {
            m_setColumnsPanel.saveConfiguration(m_config.getSetColumns());
            m_config.getSetColumns().saveConfiguration(settings);
        }

        m_knimeToExternalComponent.saveSettingsTo(settings);

        m_batchSize.saveSettingsTo(settings);
        m_failOnError.saveSettingsTo(settings);
        m_showStatuses.saveSettingsTo(settings);
        m_disableDbDataPort.saveSettingsTo(settings);
    }

}
