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

import static org.knime.database.node.io.load.impl.fs.ConnectedCsvLoaderNodeSettings2.SETTINGS_KEY_TARGET_FOLDER;
import static org.knime.database.node.io.load.node.DBLoaderNodeFactory2.FILE_SYSTEM_PORT_ID;

import java.nio.charset.Charset;
import java.util.EnumSet;
import java.util.List;

import org.knime.base.filehandling.remote.dialog.DialogComponentRemoteFileChooser;
import org.knime.base.filehandling.remote.dialog.RemoteFileChooserPanel;
import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.database.node.io.load.DBLoaderNode2.DialogDelegate;
import org.knime.database.node.io.load.impl.unconnected.UnconnectedCsvLoaderNodeComponents2;
import org.knime.filehandling.core.connections.FSCategory;
import org.knime.filehandling.core.data.location.variable.FSLocationVariableType;
import org.knime.filehandling.core.defaultnodesettings.EnumConfig;
import org.knime.filehandling.core.defaultnodesettings.filechooser.reader.SettingsModelReaderFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.DialogComponentWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.FileOverwritePolicy;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.SettingsModelWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filtermode.SettingsModelFilterMode.FilterMode;

/**
 * Node dialog components and corresponding settings for {@link ConnectedCsvLoaderNode2}.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public class ConnectedCsvLoaderNodeComponents2 extends UnconnectedCsvLoaderNodeComponents2 {

    private final DialogComponentWriterFileChooser m_targetFolderComponent;

    private final SettingsModelWriterFileChooser m_targetFolderModel;

    /**
     * Constructs a {@link ConnectedCsvLoaderNodeComponents2} object.
     *
     * @param dialogDelegate the delegate of the node dialog to create components for.
     */
    public ConnectedCsvLoaderNodeComponents2(final DialogDelegate dialogDelegate) {
        super(dialogDelegate);
        final PortsConfiguration portsConfig =
            dialogDelegate.getPortsConfiguration().orElseThrow(IllegalStateException::new);
        m_targetFolderModel = createTargetFolderModel(portsConfig);
        m_targetFolderComponent = createTargetFolderComponent(m_targetFolderModel, dialogDelegate);
    }

    /**
     * Constructs a {@link ConnectedCsvLoaderNodeComponents2} object.
     *
     * @param dialogDelegate the delegate of the node dialog to create components for.
     * @param charsets the allowed character set options.
     * @throws NullPointerException if {@code charsets} or any of its elements is {@code null}.
     */
    public ConnectedCsvLoaderNodeComponents2(final DialogDelegate dialogDelegate, final List<Charset> charsets) {
        super(dialogDelegate, charsets);
        final PortsConfiguration portsConfig =
            dialogDelegate.getPortsConfiguration().orElseThrow(IllegalStateException::new);
        m_targetFolderModel = createTargetFolderModel(portsConfig);
        m_targetFolderComponent = createTargetFolderComponent(m_targetFolderModel, dialogDelegate);
    }

    /**
     * Gets the target folder chooser dialog component.
     *
     * @return a {@link RemoteFileChooserPanel} object.
     */
    public DialogComponentWriterFileChooser getTargetFolderComponent() {
        return m_targetFolderComponent;
    }

    /**
     * Gets the settings model of the target folder for copying/uploading the file.
     *
     * @return a {@linkplain SettingsModelReaderFileChooser} object that contains a folder path string.
     */
    public SettingsModelWriterFileChooser getTargetFolderModel() {
        return m_targetFolderModel;
    }

    /**
     * Creates the target folder component.
     *
     * @param targetFolderModel the already created target folder settings model.
     * @param dialogDelegate the DialogDelegate
     * @return a {@link DialogComponentRemoteFileChooser} object.
     */
    private static DialogComponentWriterFileChooser createTargetFolderComponent(
        final SettingsModelWriterFileChooser targetFolderModel, final DialogDelegate dialogDelegate) {
        final FlowVariableModel fvm = dialogDelegate.getDialog()
            .createFlowVariableModel(targetFolderModel.getKeysForFSLocation(), FSLocationVariableType.INSTANCE);
        return new DialogComponentWriterFileChooser(targetFolderModel, "targetHistory", fvm);
    }

    /**
     * Creates the target folder settings model.
     *
     * @return a {@link SettingsModelString} object.
     */
    private static SettingsModelWriterFileChooser createTargetFolderModel(final PortsConfiguration portsConfig) {
        return new SettingsModelWriterFileChooser(SETTINGS_KEY_TARGET_FOLDER, portsConfig, FILE_SYSTEM_PORT_ID,
            EnumConfig.create(FilterMode.FOLDER), EnumConfig.create(FileOverwritePolicy.IGNORE),
            EnumSet.of(FSCategory.LOCAL));
    }

}
