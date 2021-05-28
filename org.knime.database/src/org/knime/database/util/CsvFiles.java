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
package org.knime.database.util;

import static java.nio.file.Files.newOutputStream;
import static java.util.Objects.requireNonNull;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;

import org.knime.base.node.io.csvwriter.CSVWriter;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;

/**
 * Static utility methods to simplify working with CSV files.
 *
 * @author Noemi Balassa
 */
public final class CsvFiles {
    /**
     * Gets the character set to use based on the file writer settings.
     *
     * @param settings the file writer settings that contains the chosen character encoding.
     * @return a {@link Charset} object based on the character encoding setting.
     * @throws NullPointerException if {@code settings} is {@code null}.
     */
    public static Charset getCharsetFrom(final FileWriterSettings settings) {
        final String characterEncoding = requireNonNull(settings, "settings").getCharacterEncoding();
        return characterEncoding == null ? Charset.defaultCharset() : Charset.forName(characterEncoding);
    }

    /**
     * Gets the line separator to use based on the file writer settings.
     *
     * @param settings the file writer settings that contains the chosen line ending mode.
     * @return a line separator string.
     * @throws NullPointerException if {@code settings} is {@code null}.
     */
    public static String getLineSeparatorFrom(final FileWriterSettings settings) {
        String lineSeparator =
            requireNonNull(requireNonNull(settings, "settings").getLineEndingMode(), "settings.lineEndingMode")
                .getEndString();
        if (lineSeparator == null) {
            lineSeparator = System.getProperty("line.separator");
        }
        return lineSeparator;
    }

    /**
     * Writes the rows from the input to a stream in CSV format.
     *
     * @param rowInput the streamable data to write to the stream.
     * @param stream the stream to write to.
     * @param settings the settings specifying the format of the CSV content to write.
     * @param executionMonitor the {@link ExecutionMonitor} for propagating progress information and detecting
     *            cancellation.
     * @throws CanceledExecutionException if the execution gets canceled or interrupted.
     * @throws IOException if an I/O error occurs.
     * @throws NullPointerException if {@code rowInput}, {@code file}, {@code settings}, or {@code executionMonitor} is
     *             {@code null}.
     */
    public static void writeCsv(final RowInput rowInput, final OutputStream stream, final FileWriterSettings settings,
        final ExecutionMonitor executionMonitor) throws CanceledExecutionException, IOException {
        requireNonNull(rowInput, "rowInput");
        try (CSVWriter writer = new CSVWriter(
            new OutputStreamWriter(requireNonNull(stream, "stream"), getCharsetFrom(settings)), settings)) {
            writer.write(rowInput, requireNonNull(executionMonitor, "executionMonitor"));
        } catch (final InterruptedException interruptedException) {
            final CanceledExecutionException canceledException = new CanceledExecutionException();
            canceledException.initCause(interruptedException);
            throw canceledException;
        }
    }

    /**
     * Writes the rows from the input to a CSV file.
     *
     * @param rowInput the streamable data to write to the file.
     * @param file the path to the local file to write to. If the file already exists, it is overwritten, otherwise it
     *            is created. The parent directory must already exist.
     * @param settings the settings specifying the format of the CSV content to write.
     * @param executionMonitor the {@link ExecutionMonitor} for propagating progress information and detecting
     *            cancellation.
     * @throws CanceledExecutionException if the execution gets canceled or interrupted.
     * @throws IOException if an I/O error occurs.
     * @throws NullPointerException if {@code rowInput}, {@code file}, {@code settings}, or {@code executionMonitor} is
     *             {@code null}.
     */
    public static void writeCsv(final RowInput rowInput, final Path file, final FileWriterSettings settings,
        final ExecutionMonitor executionMonitor) throws CanceledExecutionException, IOException {
        writeCsv(rowInput, file, settings, executionMonitor, false);
    }

    /**
     * Writes the rows from the input to a CSV file.
     *
     * @param rowInput the streamable data to write to the file.
     * @param file the path to the local file to write to. If the file already exists, it is overwritten, otherwise it
     *            is created. The parent directory must already exist.
     * @param settings the settings specifying the format of the CSV content to write.
     * @param executionMonitor the {@link ExecutionMonitor} for propagating progress information and detecting
     *            cancellation.
     * @param compressGZIP <code>true</code> if the file should be gzip compressed
     * @throws CanceledExecutionException if the execution gets canceled or interrupted.
     * @throws IOException if an I/O error occurs.
     * @throws NullPointerException if {@code rowInput}, {@code file}, {@code settings}, or {@code executionMonitor} is
     *             {@code null}.
     * @since 4.4
     */
    public static void writeCsv(final RowInput rowInput, final Path file, final FileWriterSettings settings,
        final ExecutionMonitor executionMonitor, final boolean compressGZIP)
        throws CanceledExecutionException, IOException {
        requireNonNull(rowInput, "rowInput");
        try (@SuppressWarnings("resource")
        OutputStream stream =
            new BufferedOutputStream((compressGZIP ? new GZIPOutputStream(newOutputStream(requireNonNull(file, "file")))
                : newOutputStream(requireNonNull(file, "file"))))) {
            writeCsv(rowInput, stream, settings, executionMonitor);
        }
    }

    private CsvFiles() {
        throw new UnsupportedOperationException();
    }
}
