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
 */
package org.knime.database.node.io.load.impl.fs;

import static org.knime.base.filehandling.NodeUtils.resetGBC;
import static org.knime.database.node.io.load.node.DBLoaderNodeModel2.FILE_SYSTEM_INPUT_LENGTH;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBType;
import org.knime.database.node.component.PreferredHeightPanel;
import org.knime.database.node.io.load.DBLoaderNode2;

/**
 * Abstract loader node that uses a file connection of any type.
 *
 * @param <D> the type of the non-standard dialog component container object. May be {@link Void} if not used.
 * @param <M> the type of the non-standard model settings object. May be {@link Void} if not used.
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public abstract class ConnectedLoaderNode2<D, M> extends DBLoaderNode2<D, M> {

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

    /**
     * Creates a {@link JPanel} with the target table and target folder component.
     *
     * @param customComponents ConnectedCsvLoaderNodeComponents2 to add
     * @return the {@link JPanel} with the target table and target folder component
     */
    protected static JPanel createTargetTableFolderPanel(final ConnectedCsvLoaderNodeComponents2 customComponents) {
        final JPanel optionsPanel = createPanel();
        final Box optionsBox = createBox(false);
        optionsPanel.add(optionsBox);
        // Table name
        final JPanel tableNamePanel = new PreferredHeightPanel();
        tableNamePanel.setBorder(new TitledBorder("Target table"));
        tableNamePanel.setLayout(new BoxLayout(tableNamePanel, BoxLayout.Y_AXIS));
        tableNamePanel.add(customComponents.getTableNameComponent().getComponentPanel());
        final Box tableNameBox = createBox(false);
        tableNameBox.add(tableNamePanel);
        optionsBox.add(tableNameBox);
        // Target folder
        final JPanel fileChooserPanel = new PreferredHeightPanel(new GridBagLayout());
        fileChooserPanel.setBorder(new TitledBorder("Target folder"));
        final GridBagConstraints constraints = new GridBagConstraints();
        resetGBC(constraints);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.gridx = 0;
        constraints.weightx = 1;
        fileChooserPanel.add(customComponents.getTargetFolderComponent().getComponentPanel(), constraints);
        optionsBox.add(fileChooserPanel);
        return optionsPanel;
    }

    @Override
    public void validateInputPortsForDialog(final PortObjectSpec[] specs,
        final List<DialogComponent> dialogComponents, final D customComponents) throws NotConfigurableException {
        try {
            validateFileConnection(specs);
        } catch (final InvalidSettingsException exception) {
            throw new NotConfigurableException(exception.getMessage(), exception);
        }
    }

    @Override
    public void validateInputPortsForModel(final PortObjectSpec[] specs, final List<SettingsModel> settingsModels,
        final M customSettings) throws InvalidSettingsException {
        validateFileConnection(specs);
    }

    /**
     * Validates that the required file connection is available.
     *
     * @param specs the input port object specifications to validate.
     * @throws InvalidSettingsException if the file connection is not available.
     */
    protected void validateFileConnection(final PortObjectSpec[] specs) throws InvalidSettingsException {
        ////TK_TODO: validate if the available connection is also valid
        if (specs.length != FILE_SYSTEM_INPUT_LENGTH || specs[2] == null) {
            final DBType dbType = DBLoaderNode2.getDBSpec(specs).getDBSession().getDBType();
            throw new InvalidSettingsException(
                "File connection is required for loading data into the " + dbType.getName() + " database.");
        }
    }
}
