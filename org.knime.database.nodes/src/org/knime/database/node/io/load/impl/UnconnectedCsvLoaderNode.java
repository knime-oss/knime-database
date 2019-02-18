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

import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;

import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.database.agent.loader.DBLoadTableParameters;
import org.knime.database.model.DBTable;

/**
 * Minimal implementation of the loader node that loads data into a single table through a CSV file and does not use a
 * file connection.
 *
 * @author Noemi Balassa
 */
public class UnconnectedCsvLoaderNode
    extends UnconnectedLoaderNode<UnconnectedCsvLoaderNodeComponents, UnconnectedCsvLoaderNodeComponents> {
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
        final UnconnectedCsvLoaderNodeComponents customComponents) {
        final JPanel optionsPanel = createPanel();
        final Box optionsBox = createBox(false);
        optionsPanel.add(optionsBox);
        optionsBox.add(customComponents.getTableNameComponent().getComponentPanel());
        builder.addTab(Integer.MAX_VALUE, "Options", optionsPanel, true);
        final JPanel advancedPanel = createPanel();
        final Box advancedBox = createBox(false);
        advancedPanel.add(advancedBox);
        advancedBox.add(customComponents.getFileFormatComponent().getComponentPanel());
        builder.addTab(Integer.MAX_VALUE, "Advanced", advancedPanel, true);
    }

    @Override
    protected DBLoadTableParameters<?>
        createAgentParameters(final ExecutionParameters<UnconnectedCsvLoaderNodeComponents> parameters) {
        final UnconnectedCsvLoaderNodeComponents customSettings = parameters.getCustomSettings();
        return new DBLoadTableParameters<>(customSettings.getTableNameModel().toDBTable(), false,
            customSettings.getFileFormatModel().getFileWriterSettings());
    }

    @Override
    protected UnconnectedCsvLoaderNodeComponents createCustomDialogComponents() {
        return new UnconnectedCsvLoaderNodeComponents(true);
    }

    @Override
    protected UnconnectedCsvLoaderNodeComponents createCustomModelSettings() {
        return new UnconnectedCsvLoaderNodeComponents(false);
    }

    @Override
    protected List<DialogComponent> createDialogComponents(final UnconnectedCsvLoaderNodeComponents customComponents) {
        return asList(customComponents.getTableNameComponent(), customComponents.getFileFormatComponent());
    }

    @Override
    protected List<SettingsModel> createSettingsModels(final UnconnectedCsvLoaderNodeComponents customSettings) {
        return asList(customSettings.getTableNameModel(), customSettings.getFileFormatModel());
    }

    @Override
    protected DBTable getOutputTable(final ExecutionParameters<UnconnectedCsvLoaderNodeComponents> parameters) {
        return parameters.getCustomSettings().getTableNameModel().toDBTable();
    }
}
