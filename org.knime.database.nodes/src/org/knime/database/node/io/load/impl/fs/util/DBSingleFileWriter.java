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
package org.knime.database.node.io.load.impl.fs.util;

import java.io.IOException;
import java.util.EnumSet;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.util.FileUtil;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.node.io.load.impl.fs.ConnectedCsvLoaderNodeSettings2;
import org.knime.database.node.io.load.impl.fs.DBLoadFileWriter;
import org.knime.database.node.io.load.impl.unconnected.UnconnectedCsvLoaderNodeSettings2;
import org.knime.filehandling.core.connections.DefaultFSConnectionFactory;
import org.knime.filehandling.core.connections.FSConnection;
import org.knime.filehandling.core.connections.FSFiles;
import org.knime.filehandling.core.connections.FSPath;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.SettingsModelWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.WritePathAccessor;
import org.knime.filehandling.core.defaultnodesettings.status.NodeModelStatusConsumer;
import org.knime.filehandling.core.defaultnodesettings.status.StatusMessage.MessageType;

/**
 * {@link DBFileWriter} implementation for Redshift.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @param <NS> NodeSettings
 * @param <S> LoaderSettings
 * @since 4.5
 */
public abstract class DBSingleFileWriter<NS extends UnconnectedCsvLoaderNodeSettings2, S>
    implements DBFileWriter<NS, S> {

    /** Target file prefix. */
    public static final String TARGET_FILE_PREFIX = "knime2db";
    private AutoCloseable m_closeable = null;

    @SuppressWarnings("resource")
    @Override
    public FSPath write(final ExecutionMonitor exec, final ExecutionParameters<NS> parameters)
        throws Exception {
        final NS customSettings = parameters.getCustomSettings();
        final FSPath rootFolder;
        if (customSettings instanceof ConnectedCsvLoaderNodeSettings2) {
            final ConnectedCsvLoaderNodeSettings2 cs = (ConnectedCsvLoaderNodeSettings2)customSettings;
            final SettingsModelWriterFileChooser targetFolderModel = cs.getTargetFolderModel();
            final NodeModelStatusConsumer statusConsumer =
                    new NodeModelStatusConsumer(EnumSet.of(MessageType.ERROR, MessageType.WARNING));
            statusConsumer.setWarningsIfRequired(customSettings.getModelDelegate()::setWarning);
            final WritePathAccessor writePathAccessor = targetFolderModel.createWritePathAccessor();
            m_closeable = writePathAccessor;
            rootFolder = writePathAccessor.getOutputPath(statusConsumer);
            DBLoadFileWriter.createDirIfRequired(rootFolder, targetFolderModel);
        } else {
            //no connected file system available use a local temporary folder
            final FSConnection fs = DefaultFSConnectionFactory.createLocalFSConnection();
            m_closeable = fs;
            rootFolder = fs.getFileSystem().getPath(FileUtil.createTempDir("dbLoader-").getAbsolutePath());
        }
        exec.setProgress("Writing data file...");
        return writeData(exec, parameters, rootFolder);
    }

    @Override
    public void close() throws Exception {
        if (m_closeable != null) {
            //closing the WritePathAccessor will close the file system connection and delete all temporary files
            m_closeable.close();
        }
    }

    /**
     * Method is called to write out the data into the provided root folder.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param parameters {@link ExecutionParameters}
     * @param rootFolder the folder selected by the user that can be used to store temporary files
     * @return the {@link FSPath} to the actual file/folder that contains the data
     * @throws Exception if something went wrong during setup
     */
    protected abstract FSPath writeData(ExecutionMonitor exec,
        ExecutionParameters<NS> parameters, FSPath rootFolder) throws Exception;

    /**
     * Creates a temporary file in the given root folder.
     *
     * @param rootFolder to create the temporary file within
     * @param fileExtension the extension to use e.g. .csv or .parquet.
     * @return the {@link FSPath} of the created temporary file
     * @throws IOException if the file can not be created
     */
    protected static FSPath createTempFile(final FSPath rootFolder, final String fileExtension) throws IOException {
        return FSFiles.createTempFile(rootFolder, TARGET_FILE_PREFIX, fileExtension);
    }

    /**
     * Creates a temporary directory in the given root folder.
     *
     * @param rootFolder to create the temporary file within
     * @return the {@link FSPath} of the created temporary file
     * @throws IOException if the folder can not be created
     */
    protected static FSPath createTempFolder(final FSPath rootFolder) throws IOException {
        return FSFiles.createTempDirectory(rootFolder, TARGET_FILE_PREFIX, "");
    }
}
