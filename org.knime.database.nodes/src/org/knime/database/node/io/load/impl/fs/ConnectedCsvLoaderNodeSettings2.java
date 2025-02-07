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

import static org.knime.database.node.io.load.node.DBLoaderNodeFactory2.FILE_SYSTEM_PORT_ID;

import java.util.EnumSet;

import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.database.node.io.load.DBLoaderNode2.ModelDelegate;
import org.knime.database.node.io.load.impl.unconnected.UnconnectedCsvLoaderNodeSettings2;
import org.knime.filehandling.core.connections.FSCategory;
import org.knime.filehandling.core.defaultnodesettings.EnumConfig;
import org.knime.filehandling.core.defaultnodesettings.filechooser.reader.SettingsModelReaderFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.FileOverwritePolicy;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.SettingsModelWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filtermode.SettingsModelFilterMode.FilterMode;

/**
 * Node model settings for {@link ConnectedCsvLoaderNode2}.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public class ConnectedCsvLoaderNodeSettings2 extends UnconnectedCsvLoaderNodeSettings2 {

    /**
     * The key for the target folder path string in the node dialog and model settings.
     */
    public static final String SETTINGS_KEY_TARGET_FOLDER = "targetFolder";

    private final SettingsModelWriterFileChooser m_targetFolderModel;

    /**
     * Constructs a {@link ConnectedCsvLoaderNodeSettings2} object.
     *
     * @param modelDelegate the delegate of the node model to create settings for.
     */
    public ConnectedCsvLoaderNodeSettings2(final ModelDelegate modelDelegate) {
        super(modelDelegate);
        final PortsConfiguration portsConfig =
            modelDelegate.getPortsConfiguration().orElseThrow(IllegalStateException::new);
        m_targetFolderModel = createTargetFolderModel(portsConfig);
    }

    /**
     * Gets the settings model of the target folder for copying/uploading the file.
     *
     * @return a {@linkplain SettingsModelString} object that contains a folder path string.
     */
    public SettingsModelWriterFileChooser getTargetFolderModel() {
        return m_targetFolderModel;
    }

    /**
     * Creates the target folder settings model.
     *
     * @param portsConfig the {@link PortsConfiguration} to use in the {@link SettingsModelWriterFileChooser}
     * @return a {@link SettingsModelReaderFileChooser} object.
     */
    static SettingsModelWriterFileChooser createTargetFolderModel(final PortsConfiguration portsConfig) {
        return new SettingsModelWriterFileChooser(SETTINGS_KEY_TARGET_FOLDER, portsConfig, FILE_SYSTEM_PORT_ID,
            EnumConfig.create(FilterMode.FOLDER), EnumConfig.create(FileOverwritePolicy.IGNORE),
            EnumSet.of(FSCategory.LOCAL, FSCategory.RELATIVE));
        ////TK_TODO: Support empty convenience file systems!!!
    }

}
