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

package org.knime.database.node.connector.tablewriter;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLType;

import javax.swing.JPanel;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

import org.apache.commons.lang3.tuple.Triple;
import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentButtonGroup;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.dbrowser.DBTableSelectorPanel;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedColumnContainerFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionTableFilter;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Dialog pane of the database connection writer.
 *
 * @author Gal Rubinstein
 */
final class DBConnectionTableWriterNodeDialog extends NodeDialogPane {

    private static final Border ELEMENTS_BORDER = new EmptyBorder(5, 5, 5, 5);

    private static final Insets INSETS_LEFT = new Insets(0, 5, 0, 5);

    private final SettingsModelString m_tableExistCommand =
        DBConnectionTableWriterNodeModel.createTableExistingOptionSetting();

    private final DialogComponentButtonGroup m_tableExistOptionsGroup = new DialogComponentButtonGroup(
        m_tableExistCommand, null, false, DBConnectorTableWriterExistingTableOption.values());

    private final SettingsModelDBMetadata m_tableSelectModel;

    private final DBTableSelectorPanel m_tableSelectorPanel;

    /**
     * CConstructor for {@link DBConnectionTableWriterNodeDialog}.
     */
    DBConnectionTableWriterNodeDialog() {
        m_tableSelectModel = DBConnectionTableWriterNodeModel.createSettingsModelDBMetadata();

        final Triple<FlowVariableModel, FlowVariableModel, FlowVariableModel> fvms =
                m_tableSelectModel.registerVariableModels(this::createFlowVariableModel);

        m_tableSelectorPanel = new DBTableSelectorPanel(null, "DB Table Selector", "Select a table",
            "Database Metadata Browser", new SelectionTableFilter(true), new SelectedColumnContainerFilter(), true,
            fvms);
        m_tableSelectorPanel.setBorder(ELEMENTS_BORDER);

        final JPanel innerPanel = m_tableExistOptionsGroup.getComponentPanel();
        final TitledBorder titledBorder = new TitledBorder("If table exists...");
        titledBorder.setTitleJustification(TitledBorder.LEFT);
        titledBorder.setTitlePosition(TitledBorder.TOP);

        innerPanel.setBorder(titledBorder);

        final JPanel innerPanelCnt = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.ipadx = 1;
        gbc.weightx = 1;
        gbc.weighty = 0;
        gbc.insets = INSETS_LEFT;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        innerPanelCnt.add(new JPanel(), gbc);
        gbc.gridx = 2;
        innerPanelCnt.add(new JPanel(), gbc);
        gbc.gridx = 1;
        innerPanelCnt.add(innerPanel, gbc);

        final JPanel outerPanel = new JPanel(new BorderLayout());
        outerPanel.setBorder(new EmptyBorder(10, 5, 10, 5));
        outerPanel.add(m_tableSelectorPanel, BorderLayout.NORTH);
        outerPanel.add(innerPanelCnt, BorderLayout.CENTER);
        addTab("Settings", outerPanel);
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_tableExistCommand.saveSettingsTo(settings);
        m_tableExistOptionsGroup.saveSettingsTo(settings);
        m_tableSelectModel.setValues(m_tableSelectorPanel.getDatabase(), m_tableSelectorPanel.getSchema(),
            m_tableSelectorPanel.getTable());
        m_tableSelectModel.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            m_tableSelectModel.loadSettingsFrom(settings);
            m_tableExistCommand.loadSettingsFrom(settings);
            m_tableExistOptionsGroup.loadSettingsFrom(settings, specs);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException("Unable to load table selection.", e);
        }

        final DBDataPortObjectSpec dataSpec = DBNodeDialogHelper.asDBDataPortObjectSpec(specs[0], false);
        final DBSession session = DBNodeDialogHelper.getDBSession(dataSpec).orElse(null);
        try {
            m_tableSelectorPanel.setValues(m_tableSelectModel.getDatabase(), m_tableSelectModel.getSchema(),
                m_tableSelectModel.getTable());

            if (dataSpec != null && session != null) {
                final DBTypeMappingService<?, ?> mappingService =
                        DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
                final DataTypeMappingConfiguration<SQLType> externalToKnime;
                externalToKnime = dataSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                m_tableSelectorPanel.setDataTypeMapping(() -> externalToKnime);

                final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
                m_tableSelectorPanel.updateMetadataReader(metadataReader);
            } else {
                m_tableSelectorPanel.updateMetadataReader(null);
            }
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }

        m_tableSelectorPanel.updateUI();

    }

    @Override
    public boolean closeOnESC() {
        return false;
    }

}
