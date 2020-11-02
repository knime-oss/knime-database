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
package org.knime.database.node.io.load.impl.fs;

import static java.util.Arrays.asList;
import static org.knime.base.filehandling.NodeUtils.resetGBC;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.loader.DBLoadTableFromFileParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.model.DBTable;
import org.knime.database.node.component.PreferredHeightPanel;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.node.io.load.impl.DBLoadFileWriter;
import org.knime.database.node.io.load.impl.DBLoadFileWriter.Writer;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.database.util.CsvFiles;

/**
 * Minimal implementation of the loader node that loads data into a single table through a CSV file and uses a file
 * connection of any type.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class ConnectedCsvLoaderNode2
    extends ConnectedLoaderNode2<ConnectedCsvLoaderNodeComponents2, ConnectedCsvLoaderNodeSettings2> {

    /**
     * CSV Writer implementation.
     * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
     */
    static class CsvWriter implements Writer {
        @Override
        public void write(final Path file,
            final ExecutionParameters<? extends ConnectedCsvLoaderNodeSettings2> parameters,
            final ExecutionMonitor executionMonitor) throws IOException, CanceledExecutionException {
            final ConnectedCsvLoaderNodeSettings2 s = parameters.getCustomSettings();
            final FileWriterSettings fileWriterSettings = s.getFileFormatModel().getFileWriterSettings();
            CsvFiles.writeCsv(parameters.getRowInput(), file, fileWriterSettings, executionMonitor);
        }
    }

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
    public void buildDialog(final DialogBuilder builder, final List<DialogComponent> dialogComponents,
        final ConnectedCsvLoaderNodeComponents2 customComponents) {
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
        // Target folder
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
    public DBDataPortObjectSpec configureModel(final PortObjectSpec[] inSpecs,
        final List<SettingsModel> settingsModels, final ConnectedCsvLoaderNodeSettings2 customSettings)
        throws InvalidSettingsException {
        if (StringUtils.isBlank(customSettings.getTargetFolderModel().getLocation().getPath())) {
            throw new InvalidSettingsException("The target folder is missing.");
        }
        return null;
    }

    @Override
    public ConnectedCsvLoaderNodeComponents2 createCustomDialogComponents(final DialogDelegate dialogDelegate) {
        return new ConnectedCsvLoaderNodeComponents2(dialogDelegate);
    }

    @Override
    public ConnectedCsvLoaderNodeSettings2 createCustomModelSettings(final ModelDelegate modelDelegate) {
        return new ConnectedCsvLoaderNodeSettings2(modelDelegate);
    }

    @Override
    public List<DialogComponent> createDialogComponents(final ConnectedCsvLoaderNodeComponents2 customComponents) {
        return asList(customComponents.getTargetFolderComponent(), customComponents.getTableNameComponent(),
            customComponents.getFileFormatComponent());
    }

    @Override
    public List<SettingsModel> createSettingsModels(final ConnectedCsvLoaderNodeSettings2 customSettings) {
        return asList(customSettings.getTargetFolderModel(), customSettings.getTableNameModel(),
            customSettings.getFileFormatModel());
    }

    @Override
    public DBTable load(final ExecutionParameters<ConnectedCsvLoaderNodeSettings2> parameters) throws Exception {
        final DBPortObject sessionPortObject = parameters.getDBPortObject();
        final DBSession session = sessionPortObject.getDBSession();
        final ExecutionContext executionContext = parameters.getExecutionContext();
        final ConnectedCsvLoaderNodeSettings2 customSettings = parameters.getCustomSettings();
        final DBTable table = customSettings.getTableNameModel().toDBTable();
        // Create and write to the temporary file
        try (DBLoadFileWriter writer = new DBLoadFileWriter(parameters)) {
            final Path targetFile = writer.createFile(executionContext, new CsvWriter(), ".csv");
            final FileWriterSettings fileWriterSettings = customSettings.getFileFormatModel().getFileWriterSettings();
            //Load the data
            session.getAgent(DBLoader.class).load(executionContext,
                new DBLoadTableFromFileParameters<>(null, targetFile.toString(), table, fileWriterSettings));
            // Output
            return table;
        }
    }
}
