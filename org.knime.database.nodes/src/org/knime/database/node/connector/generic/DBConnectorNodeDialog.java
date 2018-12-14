/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Dec 31, 2017 (viktor): created
 */
package org.knime.database.node.connector.generic;

import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_PANEL;

import java.awt.GridBagConstraints;
import java.sql.SQLType;

import javax.swing.JPanel;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.connector.AbstractDBConnectorNodeDialog;
import org.knime.database.node.connector.ConfigurationPanel;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;
import org.knime.node.datatype.mapping.SettingsModelDataTypeMapping;

/**
 * A node dialog to change the <em>generic database connector node</em>.
 *
 * @author Viktor Buria
 */
class DBConnectorNodeDialog extends AbstractDBConnectorNodeDialog<DBConnectorSettings> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBConnectorNodeDialog.class);

    private static final String HISTORY_PREFIX = "generic_database_connector_node_";

    private final SettingsModelAuthentication m_modelAuthentication = getSettings().getAuthenticationModel();

    private final DialogComponentAuthentication m_componentAuthentication =
        new DialogComponentAuthentication(m_modelAuthentication, "Authentication", AuthenticationType.NONE,
            AuthenticationType.USER, AuthenticationType.USER_PWD, AuthenticationType.CREDENTIALS);

    /**
     * Constructs a {@link DBConnectorNodeDialog} object.
     */
    DBConnectorNodeDialog() {
        super(new DBConnectorSettings(), new ConnectionPanel(HISTORY_PREFIX));

        // Refresh data type mappings by the DBType changed event.
        final ConfigurationPanel<DBConnectorSettings> configurationPanel = getConfigurationPanel();
        configurationPanel.addDBTypeActionListener((event -> {
            final DBType dbType = configurationPanel.getDBType().getDbType();
            try {
                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);

                // ExternalToKnime
                refreshDataTypeMapping(mappingService, getExternalToKnimeComponent(),
                    mappingService.createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME),
                    mappingService.newDefaultExternalToKnimeMappingConfiguration());

                // KnimeToExternal
                refreshDataTypeMapping(mappingService, getKnimeToExternalComponent(),
                    mappingService.createMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL),
                    mappingService.newDefaultKnimeToExternalMappingConfiguration());

            } catch (InvalidSettingsException e) {
                LOGGER.warn("Could not refresh type mapping with " + dbType.getName() + " rules.", e);
            }
        }));

        initializeConnectionSettingsPanel();
    }

    private static void refreshDataTypeMapping(final DBTypeMappingService<?, ?> mappingService,
        final DialogComponentDataTypeMapping<SQLType> mappingComponent,
        final DataTypeMappingConfiguration<SQLType> inputMappingConfig,
        final DataTypeMappingConfiguration<SQLType> defaultMappingConfig) throws InvalidSettingsException {

        mappingComponent.setMappingService(mappingService);

        mappingComponent.setInputDataTypeMappingConfiguration(inputMappingConfig);

        final SettingsModelDataTypeMapping<SQLType> dataTypeMappingModel = mappingComponent.getDataTypeMappingModel();

        final DataTypeMappingConfiguration<SQLType> origMappingConfig =
            dataTypeMappingModel.getDataTypeMappingConfiguration(mappingService);

        final DataTypeMappingConfiguration<SQLType> combinedConfig = origMappingConfig.with(defaultMappingConfig);
        dataTypeMappingModel.setDataTypeMappingConfiguration(combinedConfig);

        mappingComponent.updateComponent();
    }

    //********************** Connection Settings Tab **********************

    /**
     * Initializes the panel of the <em>Connection Settings</em> tab.
     */
    protected void initializeConnectionSettingsPanel() {
        final JPanel panel = getConnectionSettingsPanel();
        final GridBagConstraints gbc = new GridBagConstraints();
        // connection
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = INSETS_PANEL;
        panel.add(getConfigurationPanel(), gbc);
        // authentication
        gbc.gridy++;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_componentAuthentication.getComponentPanel(), gbc);
    }

    //********************** Save / Load Settings **********************

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_componentAuthentication.saveSettingsTo(settings);

        super.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        super.loadSettingsFrom(settings, specs);

        m_componentAuthentication.loadSettingsFrom(settings, specs, getCredentialsProvider());
    }

}
