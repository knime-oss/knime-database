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
package org.knime.database.node.io.load.impl.unconnected;

import static java.nio.file.Files.delete;
import static java.util.Arrays.asList;
import static org.knime.core.util.FileUtil.createTempFile;
import static org.knime.database.util.CsvFiles.writeCsv;

import java.nio.file.Path;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;

import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.database.agent.loader.DBLoadTableFromFileParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.model.DBTable;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;

/**
 * Minimal implementation of the loader node that loads data into a single table through a CSV file and does not use a
 * file connection.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public abstract class UnconnectedCsvLoaderNode2
    extends UnconnectedLoaderNode2<UnconnectedCsvLoaderNodeComponents2, UnconnectedCsvLoaderNodeSettings2> {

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
        final UnconnectedCsvLoaderNodeComponents2 customComponents) {
        final JPanel optionsPanel = createTargetTablePanel(customComponents);
        builder.addTab(Integer.MAX_VALUE, "Options", optionsPanel, true);
        final JPanel advancedPanel = createPanel();
        final Box advancedBox = createBox(false);
        advancedPanel.add(advancedBox);
        advancedBox.add(customComponents.getFileFormatComponent().getComponentPanel());
        builder.addTab(Integer.MAX_VALUE, "Advanced", advancedPanel, true);
    }

    /**
     * Creates a {@link JPanel} with the target table component.
     *
     * @param customComponents {@link UnconnectedCsvLoaderNodeComponents2} that provide the table component
     * @return {@link JPanel} with the target table component
     */
    protected JPanel createTargetTablePanel(final UnconnectedCsvLoaderNodeComponents2 customComponents) {
        final JPanel optionsPanel = createPanel();
        final Box optionsBox = createBox(false);
        optionsBox.setBorder(new TitledBorder("Target table"));
        optionsPanel.add(optionsBox);
        optionsBox.add(customComponents.getTableNameComponent().getComponentPanel());
        return optionsPanel;
    }

    @Override
    public UnconnectedCsvLoaderNodeComponents2 createCustomDialogComponents(final DialogDelegate dialogDelegate) {
        return new UnconnectedCsvLoaderNodeComponents2(dialogDelegate);
    }

    @Override
    public UnconnectedCsvLoaderNodeSettings2 createCustomModelSettings(final ModelDelegate modelDelegate) {
        return new UnconnectedCsvLoaderNodeSettings2(modelDelegate);
    }

    @Override
    public List<DialogComponent> createDialogComponents(final UnconnectedCsvLoaderNodeComponents2 customComponents) {
        return asList(customComponents.getTableNameComponent(), customComponents.getFileFormatComponent());
    }

    @Override
    public List<SettingsModel> createSettingsModels(final UnconnectedCsvLoaderNodeSettings2 customSettings) {
        return asList(customSettings.getTableNameModel(), customSettings.getFileFormatModel());
    }

    @Override
    public DBTable load(final ExecutionParameters<UnconnectedCsvLoaderNodeSettings2> parameters)
        throws Exception {
        final DBPortObject sessionPortObject = parameters.getDBPortObject();
        final DBSession session = sessionPortObject.getDBSession();
        final ExecutionMonitor exec = parameters.getExecutionMonitor();
        final UnconnectedCsvLoaderNodeSettings2 customSettings = parameters.getCustomSettings();
        final DBTable table = customSettings.getTableNameModel().toDBTable();
        // Create and write to the temporary file
        final Path temporaryFile = createTempFile("knime2db", ".csv").toPath();
        try (AutoCloseable temporaryFileDeleter = () -> delete(temporaryFile)) {
            final FileWriterSettings fileWriterSettings = customSettings.getFileFormatModel().getFileWriterSettings();
            writeCsv(parameters.getRowInput(), temporaryFile, fileWriterSettings, exec);
            // Load the data
            session.getAgent(DBLoader.class).load(exec,
                new DBLoadTableFromFileParameters<>(null, temporaryFile.toString(), table, fileWriterSettings));
        }
        // Output
        return table;
    }
}
