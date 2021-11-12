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
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.commons.lang3.mutable.MutableLong;
import org.knime.core.data.DataRow;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.node.io.load.impl.fs.ConnectedCsvLoaderNodeSettings2;
import org.knime.filehandling.core.connections.FSFiles;
import org.knime.filehandling.core.connections.FSPath;

/**
 * {@link DBSingleFileWriter} implementation that writes out multiple files into a temporary folder which is then
 * passed to the loader.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @param <NS> NodeSettings
 * @param <S> LoaderSettings
 * @since 4.5
 */
public abstract class DBMultiFileWriter<NS extends ConnectedCsvLoaderNodeSettings2, S>
    extends DBSingleFileWriter<NS, S> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBMultiFileWriter.class);

    private static final int PROGRESS_UPDATE_ROW_COUNT = 100;

    @Override
    protected FSPath writeData(final ExecutionMonitor exec,
        final ExecutionParameters<NS> parameters, final FSPath rootFolder) throws Exception {
        final FSPath tempFolder = createTempFolder(rootFolder);
        final RowInput rowInput = parameters.getRowInput();
        final long rowCount;
        if (rowInput instanceof DataTableRowInput) {
            final DataTableRowInput tableInput = (DataTableRowInput)rowInput;
            rowCount = tableInput.getRowCount();
        } else {
            rowCount = -1;
        }
        int fileCounter = 0;
        final MutableLong rowCounter = new MutableLong(0);

        exec.setMessage("Setup file writer...");
        setup(exec, parameters);

        exec.setMessage("Start writing data...");
        boolean moreData = true;
        while (moreData) {
            final String fileName =
                String.format("%s%05d%s", TARGET_FILE_PREFIX, fileCounter, getFilenameSuffix());
            final FSPath outputPath = (FSPath)tempFolder.resolve(fileName);
            moreData = writeToFile(exec, parameters, outputPath, rowCount, rowCounter);
            fileCounter++;
        }
        exec.setMessage("Data successful written to folder: " + tempFolder);
        return tempFolder;
    }

    private boolean writeToFile(final ExecutionMonitor exec,
        final ExecutionParameters<NS> parameters, final FSPath outputPath, final long rowCount,
        final MutableLong rowCounter) throws Exception {
        final RowInput rowInput = parameters.getRowInput();
        final boolean isNewFile = !FSFiles.exists(outputPath);
        try (DBRowWriter formatWriter = getRowWriter(exec, outputPath)) {
            for (DataRow row = rowInput.poll(); row != null; row = rowInput.poll()) {
                reportProgress(rowCount, rowCounter, exec);
                final boolean moreData = formatWriter.writeRow(row);
                rowCounter.increment();
                if (moreData) {
                    exec.setMessage("Uploading file (no progress available)...");
                    return true;
                }
            }
            exec.setMessage("Uploading file (no progress available)...");
            return false;
        } catch (final CanceledExecutionException e) {
            if (isNewFile) {
                deleteIncompleteFile(outputPath);
            } else {
                LOGGER.warn("Execution was canceled. The file '" + outputPath + "' could have partial modifications.");
            }
            throw e;
        }
    }

    private static void reportProgress(final long rowCount, final MutableLong rowCounter, final ExecutionMonitor exec)
        throws CanceledExecutionException {
        if (rowCounter.longValue() % PROGRESS_UPDATE_ROW_COUNT == 0) {
            if (rowCount > 0) {
                exec.setProgress(rowCounter.doubleValue() / rowCount,
                    String.format("Written row %d of %d.", rowCounter.longValue(), rowCount));
            } else {
                exec.setProgress(String.format("Written row %d.", rowCounter.longValue()));
            }
        }
        exec.checkCanceled();
    }

    private static void deleteIncompleteFile(final Path outputPath) {
        try {
            Files.delete(outputPath);
            LOGGER.debug("File created '" + outputPath + "' deleted after node execution was canceled.");

        } catch (final IOException ex) {
            LOGGER.warn("Unable to delete created file '" + outputPath + "' after node execution was canceled. "
                + ex.getMessage(), ex);
        }
    }

    /**
     * Call this method prior calling the {@link #getRowWriter(ExecutionMonitor, FSPath)} to setup the writer.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param parameters {@link ExecutionParameters}
     * @throws Exception if something went wrong during setup
     * @see #getRowWriter(ExecutionMonitor, FSPath)
     */
    protected abstract void setup(ExecutionMonitor exec, ExecutionParameters<NS> parameters) throws Exception;

    /**
     * The filename suffix to use for the file e.g. .parquet or .orc.
     *
     * @return the filename suffix
     */
    protected abstract String getFilenameSuffix();

    /**
     * Returns the {@link DBRowWriter} to use. Call only after calling
     * {@link #setup(ExecutionMonitor, ExecutionParameters)}.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param outputPath {@link FSPath} to the output file to write to
     * @return the {@link DBRowWriter} implementation
     * @throws Exception if an exception occurs
     * @see #setup(ExecutionMonitor, ExecutionParameters)
     */
    protected abstract DBRowWriter getRowWriter(ExecutionMonitor exec, FSPath outputPath) throws Exception;

}
