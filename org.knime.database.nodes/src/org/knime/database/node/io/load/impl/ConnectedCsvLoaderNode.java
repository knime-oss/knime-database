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
package org.knime.database.node.io.load.impl;

import static java.util.Arrays.asList;
import static org.knime.database.node.io.load.impl.ConnectedCsvLoaderNodeComponents.SETTINGS_KEY_TARGET_FOLDER;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.net.URI;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.filehandling.NodeUtils;
import org.knime.base.filehandling.remote.connectioninformation.port.ConnectionInformation;
import org.knime.base.filehandling.remote.connectioninformation.port.ConnectionInformationPortObjectSpec;
import org.knime.base.filehandling.remote.dialog.RemoteFileChooser;
import org.knime.base.filehandling.remote.dialog.RemoteFileChooserPanel;
import org.knime.base.filehandling.remote.files.ConnectionMonitor;
import org.knime.base.filehandling.remote.files.RemoteFileFactory;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.agent.loader.DBLoadTableRemoteDirectoryParameters;
import org.knime.database.model.DBTable;
import org.knime.database.node.component.PreferredHeightPanel;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * Minimal implementation of the loader node that loads data into a single table through a CSV file and uses a file
 * connection of any type.
 *
 * @author Noemi Balassa
 */
public class ConnectedCsvLoaderNode
    extends ConnectedLoaderNode<ConnectedCsvLoaderNodeComponents, ConnectedCsvLoaderNodeComponents> {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(ConnectedCsvLoaderNode.class);

    private static Box createBox(final boolean horizontal) {
        final Box box;
        if (horizontal) {
            box = new Box(BoxLayout.X_AXIS);
            box.add(Box.createVerticalGlue());
        } else {
            box = new Box(BoxLayout.Y_AXIS);
            box.add(Box.createHorizontalGlue());
        }
        return box;
    }

    private static JPanel createPanel() {
        final JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    @Override
    protected void buildDialog(final DialogBuilder builder, final List<DialogComponent> dialogComponents,
        final ConnectedCsvLoaderNodeComponents customComponents) {
        final JPanel optionsPanel = createPanel();
        final Box optionsBox = createBox(false);
        optionsPanel.add(optionsBox);
        // Table name
        final JPanel tableNamePanel = new PreferredHeightPanel();
        tableNamePanel.setLayout(new BoxLayout(tableNamePanel, BoxLayout.Y_AXIS));
        final Box tableNameBox = createBox(false);
        tableNamePanel.add(customComponents.getTableNameComponent().getComponentPanel());
        tableNameBox.add(tableNamePanel);
        optionsBox.add(tableNameBox);
        // Targer folder
        final JPanel fileChooserPanel = new PreferredHeightPanel(new GridBagLayout());
        final GridBagConstraints constraints = new GridBagConstraints();
        NodeUtils.resetGBC(constraints);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.NONE;
        constraints.gridwidth = 1;
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 0;
        fileChooserPanel.add(new JLabel("Target folder: "), constraints);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.gridx = 1;
        constraints.weightx = 1;
        final RemoteFileChooserPanel remoteFileChooserPanel = new RemoteFileChooserPanel(fileChooserPanel,
            "Target folder", false, "targetHistory", RemoteFileChooser.SELECT_DIR,
            builder.getDialog().createFlowVariableModel("targetFolder", FlowVariable.Type.STRING), null);
        customComponents.setTargetFolderComponent(remoteFileChooserPanel);
        fileChooserPanel.add(remoteFileChooserPanel.getPanel(), constraints);
        optionsBox.add(fileChooserPanel);
        // Filler
        builder.addTab(Integer.MAX_VALUE, "Options", optionsPanel, true);
        // Advanced
        final JPanel advancedPanel = createPanel();
        final Box advancedBox = createBox(false);
        advancedPanel.add(advancedBox);
        advancedBox.add(customComponents.getFileFormatComponent().getComponentPanel());
        builder.addTab(Integer.MAX_VALUE, "Advanced", advancedPanel, true);
    }

    @Override
    protected DBDataPortObjectSpec configureModel(final PortObjectSpec[] inSpecs,
        final List<SettingsModel> settingsModels, final ConnectedCsvLoaderNodeComponents customSettings)
        throws InvalidSettingsException {
        if (StringUtils.isBlank(customSettings.getTargetFolder())) {
            throw new InvalidSettingsException("The target folder is missing.");
        }
        return null;
    }

    @Override
    protected Object createAgentParameters(final ExecutionParameters<ConnectedCsvLoaderNodeComponents> parameters)
        throws Exception {
        final ConnectedCsvLoaderNodeComponents customSettings = parameters.getCustomSettings();
        String targetFolder = customSettings.getTargetFolder();
        if (!targetFolder.endsWith("/")) {
            targetFolder += '/';
        }
        final ConnectionInformation connectionInformation =
            parameters.getConnectionInformationPortObject().getConnectionInformation();
        final URI targetFolderUri = new URI(connectionInformation.toURI() + NodeUtils.encodePath(targetFolder));
        LOGGER.debugWithFormat("Target folder URI: \"%s\"", targetFolderUri);
        return new DBLoadTableRemoteDirectoryParameters<>(
            customSettings.getTableNameModel().toDBTable(), false, RemoteFileFactory.createRemoteFile(targetFolderUri,
                connectionInformation, customSettings.getConnectionMonitor()),
            customSettings.getFileFormatModel().getFileWriterSettings());
    }

    @Override
    protected ConnectedCsvLoaderNodeComponents createCustomDialogComponents() {
        return new ConnectedCsvLoaderNodeComponents(true);
    }

    @Override
    protected ConnectedCsvLoaderNodeComponents createCustomModelSettings() {
        return new ConnectedCsvLoaderNodeComponents(false);
    }

    @Override
    protected List<DialogComponent> createDialogComponents(final ConnectedCsvLoaderNodeComponents customComponents) {
        return asList(customComponents.getTableNameComponent(), customComponents.getFileFormatComponent());
    }

    @Override
    protected List<SettingsModel> createSettingsModels(final ConnectedCsvLoaderNodeComponents customSettings) {
        return asList(customSettings.getTableNameModel(), customSettings.getFileFormatModel());
    }

    @Override
    protected DBTable getOutputTable(final ExecutionParameters<ConnectedCsvLoaderNodeComponents> parameters) {
        return parameters.getCustomSettings().getTableNameModel().toDBTable();
    }

    @Override
    protected DBDataPortObject load(final ExecutionParameters<ConnectedCsvLoaderNodeComponents> parameters)
        throws Exception {
        final ConnectedCsvLoaderNodeComponents customSettings = parameters.getCustomSettings();
        final ConnectionMonitor<?> connectionMonitor = new ConnectionMonitor<>();
        customSettings.setConnectionMonitor(connectionMonitor);
        try {
            return super.load(parameters);
        } finally {
            connectionMonitor.closeAll();
            customSettings.setConnectionMonitor(null);
        }
    }

    @Override
    protected void loadDialogSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs,
        final List<DialogComponent> dialogComponents, final ConnectedCsvLoaderNodeComponents customComponents)
        throws NotConfigurableException {
        final ConnectionInformation connectionInformation =
            ((ConnectionInformationPortObjectSpec)specs[2]).getConnectionInformation();
        final RemoteFileChooserPanel targetFolderComponent = customComponents.getTargetFolderComponent();
        targetFolderComponent.setConnectionInformation(connectionInformation);
        super.loadDialogSettingsFrom(settings, specs, dialogComponents, customComponents);
        final String targetFolder = settings.getString(SETTINGS_KEY_TARGET_FOLDER, "");
        customComponents.setTargetFolder(targetFolder);
        targetFolderComponent.setSelection(targetFolder);
    }

    @Override
    protected void loadValidatedModelSettingsFrom(final NodeSettingsRO settings,
        final List<SettingsModel> settingsModels, final ConnectedCsvLoaderNodeComponents customSettings)
        throws InvalidSettingsException {
        super.loadValidatedModelSettingsFrom(settings, settingsModels, customSettings);
        customSettings.setTargetFolder(settings.getString(SETTINGS_KEY_TARGET_FOLDER));
    }

    @Override
    protected void saveDialogSettingsTo(final NodeSettingsWO settings, final List<DialogComponent> dialogComponents,
        final ConnectedCsvLoaderNodeComponents customComponents) throws InvalidSettingsException {
        final String targetFolder = customComponents.getTargetFolderComponent().getSelection();
        if (StringUtils.isBlank(targetFolder)) {
            throw new InvalidSettingsException("The target folder is required.");
        }
        super.saveDialogSettingsTo(settings, dialogComponents, customComponents);
        customComponents.setTargetFolder(targetFolder);
        settings.addString(SETTINGS_KEY_TARGET_FOLDER, targetFolder);
    }

    @Override
    protected void saveModelSettingsTo(final NodeSettingsWO settings, final List<SettingsModel> settingsModels,
        final ConnectedCsvLoaderNodeComponents customSettings) {
        super.saveModelSettingsTo(settings, settingsModels, customSettings);
        settings.addString(SETTINGS_KEY_TARGET_FOLDER, customSettings.getTargetFolder());
    }
}
