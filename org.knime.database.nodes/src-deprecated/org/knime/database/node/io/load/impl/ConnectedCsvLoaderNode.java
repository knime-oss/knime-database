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

import static java.nio.file.Files.delete;
import static java.util.Arrays.asList;
import static org.knime.base.filehandling.NodeUtils.encodePath;
import static org.knime.base.filehandling.NodeUtils.resetGBC;
import static org.knime.base.filehandling.remote.files.RemoteFileFactory.createRemoteFile;
import static org.knime.core.util.FileUtil.createTempFile;
import static org.knime.database.util.CsvFiles.writeCsv;
import static org.knime.database.util.RemoteFiles.copyLocalFile;
import static org.knime.database.util.RemoteFiles.resolveFileName;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.filehandling.remote.connectioninformation.port.ConnectionInformation;
import org.knime.base.filehandling.remote.files.ConnectionMonitor;
import org.knime.base.filehandling.remote.files.RemoteFile;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.loader.DBLoadTableFromFileParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.model.DBTable;
import org.knime.database.node.component.PreferredHeightPanel;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Minimal implementation of the loader node that loads data into a single table through a CSV file and uses a file
 * connection of any type.
 *
 * @author Noemi Balassa
 * @deprecated
 */
@Deprecated
public class ConnectedCsvLoaderNode
    extends ConnectedLoaderNode<ConnectedCsvLoaderNodeComponents, ConnectedCsvLoaderNodeSettings> {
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
        tableNamePanel.add(customComponents.getTableNameComponent().getComponentPanel());
        final Box tableNameBox = createBox(false);
        tableNameBox.add(tableNamePanel);
        optionsBox.add(tableNameBox);
        // Targer folder
        final JPanel fileChooserPanel = new PreferredHeightPanel(new GridBagLayout());
        final GridBagConstraints constraints = new GridBagConstraints();
        resetGBC(constraints);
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
        fileChooserPanel.add(customComponents.getTargetFolderComponent().getComponentPanel(), constraints);
        optionsBox.add(fileChooserPanel);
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
        final List<SettingsModel> settingsModels, final ConnectedCsvLoaderNodeSettings customSettings)
        throws InvalidSettingsException {
        if (StringUtils.isBlank(customSettings.getTargetFolderModel().getStringValue())) {
            throw new InvalidSettingsException("The target folder is missing.");
        }
        return null;
    }

    @Override
    protected ConnectedCsvLoaderNodeComponents createCustomDialogComponents(final DialogDelegate dialogDelegate) {
        return new ConnectedCsvLoaderNodeComponents(dialogDelegate);
    }

    @Override
    protected ConnectedCsvLoaderNodeSettings createCustomModelSettings(final ModelDelegate modelDelegate) {
        return new ConnectedCsvLoaderNodeSettings(modelDelegate);
    }

    @Override
    protected List<DialogComponent> createDialogComponents(final ConnectedCsvLoaderNodeComponents customComponents) {
        return asList(customComponents.getTargetFolderComponent(), customComponents.getTableNameComponent(),
            customComponents.getFileFormatComponent());
    }

    @Override
    protected List<SettingsModel> createSettingsModels(final ConnectedCsvLoaderNodeSettings customSettings) {
        return asList(customSettings.getTargetFolderModel(), customSettings.getTableNameModel(),
            customSettings.getFileFormatModel());
    }

    @Override
    protected DBDataPortObject load(final ExecutionParameters<ConnectedCsvLoaderNodeSettings> parameters)
        throws Exception {
        final DBSessionPortObject sessionPortObject = parameters.getSessionPortObject();
        final DBSession session = sessionPortObject.getDBSession();
        final ExecutionContext executionContext = parameters.getExecutionContext();
        final ConnectedCsvLoaderNodeSettings customSettings = parameters.getCustomSettings();
        final DBTable table = parameters.getCustomSettings().getTableNameModel().toDBTable();
        // Create and write to the temporary file
        final Path temporaryFile = createTempFile("knime2db", ".csv").toPath();
        try (AutoCloseable temporaryFileDeleter = () -> delete(temporaryFile)) {
            final FileWriterSettings fileWriterSettings = customSettings.getFileFormatModel().getFileWriterSettings();
            writeCsv(parameters.getRowInput(), temporaryFile, fileWriterSettings, executionContext);
            // Upload the file
            final ConnectionMonitor<?> connectionMonitor = new ConnectionMonitor<>();
            try (AutoCloseable connectionMonitorCloser = () -> connectionMonitor.closeAll()) {
                String targetFolder = customSettings.getTargetFolderModel().getStringValue();
                if (!targetFolder.endsWith("/")) {
                    targetFolder += '/';
                }
                final ConnectionInformation connectionInformation =
                    parameters.getConnectionInformationPortObject().getConnectionInformation();
                final RemoteFile<?> targetDirectory =
                    createRemoteFile(new URI(connectionInformation.toURI() + encodePath(targetFolder)),
                        connectionInformation, connectionMonitor);
                LOGGER.debugWithFormat("Target folder URI: \"%s\"", targetDirectory.getURI());
                final RemoteFile<?> targetFile = resolveFileName(targetDirectory, temporaryFile);
                try (AutoCloseable targetFileDeleter = () -> {
                    if (targetFile.exists() && !targetFile.delete()) {
                        customSettings.getModelDelegate().setWarning("The target file could not be deleted.");
                    }
                }) {
                    LOGGER.debugWithFormat("Target file URI: \"%s\"", targetFile.getURI());
                    copyLocalFile(temporaryFile, targetFile, executionContext);
                    LOGGER.debug("The content has been copied to the target file.");
                    // Load the data
                    session.getAgent(DBLoader.class).load(executionContext,
                        new DBLoadTableFromFileParameters<>(null, targetFile.getFullName(), table, fileWriterSettings));
                }
            }
        }
        // Output
        return new DBDataPortObject(sessionPortObject,
            session.getAgent(DBMetadataReader.class).getDBDataObject(executionContext, table.getSchemaName(),
                table.getName(),
                sessionPortObject.getExternalToKnimeTypeMapping().resolve(
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType()),
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME)));
    }
}
