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

import static java.util.Objects.requireNonNull;

import java.nio.charset.Charset;
import java.util.List;

import org.knime.base.filehandling.remote.dialog.RemoteFileChooserPanel;
import org.knime.base.filehandling.remote.files.ConnectionMonitor;

/**
 * Node dialog components and corresponding node model settings for {@link ConnectedCsvLoaderNode}.
 *
 * @author Noemi Balassa
 */
public class ConnectedCsvLoaderNodeComponents extends UnconnectedCsvLoaderNodeComponents {

    /**
     * The key for the target folder path string in the node dialog and model settings.
     */
    public static final String SETTINGS_KEY_TARGET_FOLDER = "targetFolder";

    private ConnectionMonitor<?> m_connectionMonitor;

    private String m_targetFolder;

    private RemoteFileChooserPanel m_targetFolderComponent;

    /**
     * Constructs a {@link ConnectedCsvLoaderNodeComponents} object.
     *
     * @param createComponents the indicator of whether to create dialog components for the model settings.
     */
    public ConnectedCsvLoaderNodeComponents(final boolean createComponents) {
        super(createComponents);
    }

    /**
     * Constructs a {@link ConnectedCsvLoaderNodeComponents} object.
     *
     * @param createComponents the indicator of whether to create dialog components for the model settings.
     * @param charsets the allowed character set options.
     * @throws IllegalArgumentException if {@code charsets} is {@linkplain List#isEmpty() empty}.
     * @throws NullPointerException if {@code charsets} or any of its elements is {@code null}.
     */
    public ConnectedCsvLoaderNodeComponents(final boolean createComponents, final List<Charset> charsets) {
        super(createComponents, charsets);
    }

    /**
     * Gets the monitor of open file connections.
     *
     * @return a {@link ConnectionMonitor} object.
     */
    public ConnectionMonitor<?> getConnectionMonitor() {
        return m_connectionMonitor;
    }

    /**
     * Gets the target folder for copying/uploading the file.
     *
     * @return a folder path string.
     */
    public String getTargetFolder() {
        return m_targetFolder;
    }

    /**
     * Gets the non-standard target folder chooser dialog component.
     *
     * @return a {@link RemoteFileChooserPanel} object.
     */
    public RemoteFileChooserPanel getTargetFolderComponent() {
        return m_targetFolderComponent;
    }

    /**
     * Sets the monitor of open file connections.
     *
     * @param connectionMonitor a {@link ConnectionMonitor} object.
     */
    public void setConnectionMonitor(final ConnectionMonitor<?> connectionMonitor) {
        m_connectionMonitor = connectionMonitor;
    }

    /**
     * Sets the target folder for copying/uploading the file.
     *
     * @param targetFolder a folder path string.
     */
    public void setTargetFolder(final String targetFolder) {
        m_targetFolder = targetFolder;
    }

    /**
     * Sets the non-standard target folder chooser dialog component.
     *
     * @param targetFolderComponent a {@link RemoteFileChooserPanel} object.
     * @throws NullPointerException if {@code targetFolderComponent} is {@code null}.
     */
    public void setTargetFolderComponent(final RemoteFileChooserPanel targetFolderComponent) {
        m_targetFolderComponent = requireNonNull(targetFolderComponent);
    }

}
