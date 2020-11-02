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
import static org.knime.core.util.FileUtil.createTempFile;

import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.node.io.load.impl.fs.ConnectedCsvLoaderNodeSettings2;
import org.knime.filehandling.core.connections.FSFiles;
import org.knime.filehandling.core.connections.FSPath;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.SettingsModelWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.WritePathAccessor;
import org.knime.filehandling.core.defaultnodesettings.status.NodeModelStatusConsumer;
import org.knime.filehandling.core.defaultnodesettings.status.StatusMessage.MessageType;

/**
 * Helper class that takes care of managing the DB loader output file.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class DBLoadFileWriter implements Closeable {

    /**
     * Writer interface.
     * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
     */
    public interface Writer {
        /**
         * Writes the data to the file.
         *
         * @param file the target file to write to
         * @param parameters the parameters
         * @param executionMonitor the ExecutionMonitor
         * @throws IOException if an exception occurs during writing
         * @throws CanceledExecutionException if the operation has been canceled
         */
        void write(Path file, ExecutionParameters<? extends ConnectedCsvLoaderNodeSettings2> parameters,
            ExecutionMonitor executionMonitor) throws IOException, CanceledExecutionException;
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBLoadFileWriter.class);
    private WritePathAccessor m_writePathAccessor;
    private Path m_targetFile;
    private final ExecutionParameters<? extends ConnectedCsvLoaderNodeSettings2> m_parameters;

    /**
     * Constructor.
     *
     * @param parameters the FileSystemCsvLoaderNodeSettings to use
     */
    public DBLoadFileWriter(final ExecutionParameters<? extends ConnectedCsvLoaderNodeSettings2> parameters) {
        m_parameters = parameters;
    }

    /**
     * Uses the given Writer to create the target file with the given file extension.
     * @param exec {@link ExecutionMonitor}
     * @param writer the {@link Writer} implementation to use
     * @param fileExtension the file extension to use
     * @return the target folder Path
     * @throws Exception if an exception occurs during writing or the execution has been canceled
     */
    public Path createFile(
        final ExecutionContext exec, final Writer writer, final String fileExtension) throws Exception {
        // Create and write to the temporary file
        final Path temporaryFile = createTempFile("knime2db", fileExtension).toPath();
        try (AutoCloseable temporaryFileDeleter = () -> delete(temporaryFile)) {
            final ConnectedCsvLoaderNodeSettings2 customSettings = m_parameters.getCustomSettings();
            exec.setMessage("Create temporary file...");
            writer.write(temporaryFile, m_parameters, exec);
            final SettingsModelWriterFileChooser targetFolderModel = customSettings.getTargetFolderModel();
            final NodeModelStatusConsumer statusConsumer =
                    new NodeModelStatusConsumer(EnumSet.of(MessageType.ERROR, MessageType.WARNING));
            statusConsumer.setWarningsIfRequired(customSettings.getModelDelegate()::setWarning);
            m_writePathAccessor = targetFolderModel.createWritePathAccessor();
            final FSPath outputPath = m_writePathAccessor.getOutputPath(statusConsumer);
            createDirIfRequired(outputPath, targetFolderModel);
            m_targetFile = outputPath.resolve(temporaryFile.getFileName());
            LOGGER.debugWithFormat("Target file URI: \"%s\"", m_targetFile.toUri());
            // Upload the file
            exec.setMessage("Copy temporary file to target folder...");
            exec.checkCanceled();
            Files.copy(temporaryFile, m_targetFile);
            LOGGER.debug("The content has been copied to the target file.");
            return m_targetFile;
        }
    }

    /**
     * Creates all missing directories in the given path object if they are missing and the user has selected the
     * option to to so.
     * @param path the directory {@link Path} to check
     * @param model the SettingsModelWriterFileChooser that specifies if missing directories should be created
     * @throws IOException if the path does not exists and must not be created based on the settings
     */
    public static void createDirIfRequired(final Path path, final SettingsModelWriterFileChooser model)
            throws IOException {
        // create parent directories according to the state of m_createDirectoryConfig.
        if (!FSFiles.exists(path)) {
            if (model.isCreateMissingFolders()) {
                FSFiles.createDirectories(path);
            } else {
                throw new IOException(String.format(
                    "The directory '%s' does not exist and must not be created due to user settings.", path));
            }
        }
    }

    @Override
    public void close() throws IOException {
        if (m_targetFile != null) {
            try {
                Files.deleteIfExists((m_targetFile));
            } catch (IOException ex) {
                LOGGER.warn("Exception deleting the target file:", ex);
                m_parameters.getCustomSettings().getModelDelegate().setWarning("The target file could not be deleted.");
            }
        }
        if (m_writePathAccessor != null) {
            m_writePathAccessor.close();
        }
    }
}
