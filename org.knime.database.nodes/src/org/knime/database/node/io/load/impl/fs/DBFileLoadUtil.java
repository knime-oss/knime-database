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

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.EnumSet;

import org.eclipse.core.runtime.URIUtil;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.database.agent.loader.DBLoadTableFromFileParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.agent.loader.DBLoaderMode;
import org.knime.database.model.DBTable;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.session.DBSession;
import org.knime.filehandling.core.connections.FSConnection;
import org.knime.filehandling.core.connections.FSFiles;
import org.knime.filehandling.core.connections.FSPath;
import org.knime.filehandling.core.connections.uriexport.URIExporter;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.SettingsModelWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.WritePathAccessor;
import org.knime.filehandling.core.defaultnodesettings.status.NodeModelStatusConsumer;
import org.knime.filehandling.core.defaultnodesettings.status.StatusMessage.MessageType;

/**
 * Utility class that helps with the writing and loading of files into a DB.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public final class DBFileLoadUtil {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBFileLoadUtil.class);

    /**Target file prefix.*/
    public static final String TARGET_FILE_PREFIX = "knime2db";

    private DBFileLoadUtil() {

    }

    /**
     * Interface that is used to load a file into a DB.
     *
     * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
     * @param <S> the actual {@link ConnectedCsvLoaderNodeSettings2}
     * @param <P> the customizable parameters for the {@link DBLoader#load(ExecutionMonitor, Object)} operation.
     */
    public interface DBFileLoader<S extends ConnectedCsvLoaderNodeSettings2, P> {

        /**
         * Writes the data into the given {@link OutputStream} and triggers the loading via the {@link DBLoader} agent.
         *
         * @param parameters {@link ExecutionParameters}
         * @param exec {@link ExecutionMonitor}
         * @param targetFile the target {@link FSPath} to write to
         * @param mode optional DBLoaderMode
         * @param session {@link DBSession} to use
         * @param table {@link DBTable} to write to
         * @throws Exception if an exception occurs
         */
        default void writerAndLoad(final ExecutionParameters<S> parameters, final ExecutionMonitor exec,
            final FSPath targetFile, final DBLoaderMode mode, final DBSession session, final DBTable table)
            throws Exception {
            final S customSettings = parameters.getCustomSettings();
            final SettingsModelWriterFileChooser targetFolderModel = customSettings.getTargetFolderModel();
            try (OutputStream outputStream = DBFileLoadUtil.createOutputStream(targetFile)) {
                writerMethod(parameters, exec, outputStream);
                LOGGER.debug("The content has been copied to the target file.");
            }
            try (FSConnection connection = targetFolderModel.getConnection()) {
                final URIExporter uriExporter = connection.getDefaultURIExporterFactory().getExporter();
                final String targetFileString = URIUtil.toUnencodedString(uriExporter.toUri(targetFile));
                LOGGER.debugWithFormat("Target file: \"%s\"", targetFileString);
                exec.setProgress("Loading data file into DB table...");
                exec.checkCanceled();
                session.getAgent(DBLoader.class).load(exec, new DBLoadTableFromFileParameters<>(mode, targetFileString,
                    table, getLoadParameter(customSettings)));
            }
        }

        /**
         * Writes the data into the given {@link OutputStream}.
         *
         * @param parameters {@link ExecutionParameters}
         * @param exec {@link ExecutionMonitor}
         * @param outputStream {@link OutputStream}
         * @throws CanceledExecutionException if operation was canceled
         * @throws IOException if the data couldn't not be written to the OutputStream
         */
        void writerMethod(ExecutionParameters<S> parameters, ExecutionMonitor exec, OutputStream outputStream)
            throws CanceledExecutionException, IOException;

        /**
         * Output file extension.
         *
         * @return the file extension to use for the output file.
         */
        String getFileExtension();

        /**
         * Returns the parameters for the {@link DBLoader#load(ExecutionMonitor, Object)} method call.
         *
         * @param customSettings the custom settings instance
         * @return the customizable parameters for the {@link DBLoader#load(ExecutionMonitor, Object)} operation
         */
        P getLoadParameter(S customSettings);
    }

    /**
     * Creates a new target file and then writes the data to the file and loads it into the DB table via the
     * {@link DBLoader} agent by using the given DBLoaderFileWriter.
     *
     * @param exec {@link ExecutionMonitor}
     * @param parameters {@link ExecutionParameters}
     * @param mode optional DBLoaderMode
     * @param session {@link DBSession} to use
     * @param table {@link DBTable} to write to
     * @param loader the DBLoaderFileWriter to use
     * @param <S> the {@link ConnectedCsvLoaderNodeSettings2} implementation
     * @param <P> the customizable parameters for the {@link DBLoader#load(ExecutionMonitor, Object)} operation.
     * @throws Exception if the file could not be created and written
     */
    public static <S extends ConnectedCsvLoaderNodeSettings2, P> void writeAndLoadFile(
        final ExecutionMonitor exec, final ExecutionParameters<S> parameters, final DBLoaderMode mode,
        final DBSession session, final DBTable table, final DBFileLoader<S, P> loader) throws Exception {
        final S customSettings = parameters.getCustomSettings();
        final SettingsModelWriterFileChooser targetFolderModel = customSettings.getTargetFolderModel();
        final NodeModelStatusConsumer statusConsumer =
            new NodeModelStatusConsumer(EnumSet.of(MessageType.ERROR, MessageType.WARNING));
        statusConsumer.setWarningsIfRequired(customSettings.getModelDelegate()::setWarning);
        try (WritePathAccessor writePathAccessor = targetFolderModel.createWritePathAccessor()) {
            final FSPath targetFile =
                    createTargetFile(targetFolderModel, statusConsumer, writePathAccessor, loader.getFileExtension());
            exec.setProgress("Writing data file...");
            exec.checkCanceled();
            loader.writerAndLoad(parameters, exec, targetFile, mode, session, table);
        }
    }

    /**
     * Creates and returns the target file to write to.
     *
     * @param targetFolderModel SettingsModelWriterFileChooser
     * @param statusConsumer NodeModelStatusConsumer
     * @param writePathAccessor WritePathAccessor
     * @param fileExtension the file extension to use
     * @return the {@link FSPath} of the target file to write to
     * @throws InvalidSettingsException if the output path is invalid
     * @throws IOException if the target file cannot be created
     */
    public static FSPath createTargetFile(final SettingsModelWriterFileChooser targetFolderModel,
        final NodeModelStatusConsumer statusConsumer, final WritePathAccessor writePathAccessor,
        final String fileExtension)
        throws InvalidSettingsException, IOException {
        final FSPath outputPath = writePathAccessor.getOutputPath(statusConsumer);
        DBLoadFileWriter.createDirIfRequired(outputPath, targetFolderModel);
        //this file is automatically deleted when file system is closed
        return FSFiles.createTempFile(outputPath, TARGET_FILE_PREFIX, fileExtension);
    }

    /**
     * Creates and returns an {@link OutputStream} for the given outputPath that enforces overwrite of existing
     * {@link Path}s.
     *
     * @param outputPath the {@link Path} to write to
     * @return the {@link OutputStream}
     * @throws IOException if the path is invalid
     */
    public static OutputStream createOutputStream(final Path outputPath) throws IOException {
        final OutputStream outStream =
                FSFiles.newOutputStream(outputPath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        return new BufferedOutputStream(outStream);
    }

}
