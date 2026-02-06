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

import static java.util.Objects.requireNonNull;
import static org.knime.base.filehandling.NodeUtils.encodePath;
import static org.knime.base.filehandling.remote.files.RemoteFileFactory.createRemoteFile;

import java.net.URI;
import java.nio.file.Path;

import org.knime.base.filehandling.NodeUtils;
import org.knime.base.filehandling.remote.files.Connection;
import org.knime.base.filehandling.remote.files.RemoteFile;
import org.knime.base.filehandling.remote.files.RemoteFileFactory;
import org.knime.core.node.ExecutionContext;

/**
 * Static utility methods to simplify working with {@linkplain RemoteFile remote files}.
 *
 * @author Noemi Balassa
 * @see RemoteFile
 * @see RemoteFileFactory
 * @see NodeUtils#encodePath(String)
 */
public final class RemoteFiles {
    /**
     * Resolves a file's file name against a remote directory's path. In simple terms this appends the file name to the
     * path of the directory.
     *
     * @param <C> the type of the file connection.
     * @param remoteDirectory the remote file locating a directory, to resolve the file name against.
     * @param file the locator of a file, whose <em>farthest</em> path element to resolve against the directory path.
     * @return a {@link RemoteFile} object that locates the resolved file.
     * @throws Exception if an error occurs.
     */
    public static <C extends Connection> RemoteFile<C> resolveFileName(final RemoteFile<C> remoteDirectory,
        final Path file) throws Exception {
        requireNonNull(remoteDirectory, "remoteDirectory");
        final Path fileName = requireNonNull(file, "file").getFileName();
        if (fileName == null) {
            throw new IllegalArgumentException("file must contain at least one path element.");
        }
        return createRemoteFile(new URI(remoteDirectory.getURI() + encodePath(fileName.toString())),
            remoteDirectory.getConnectionInformation(), remoteDirectory.getConnectionMonitor());
    }

    /**
     * Writes the content of a local file to a remote file. The remote parent directories are created if needed, and the
     * remote file is overwritten if it exists.
     *
     * @param localFile the path to the local file to upload.
     * @param remoteFile the remote file whose parent directories are to be created if needed, and to upload the local
     *            file to.
     * @param executionContext the {@link ExecutionContext} for propagating progress information, detecting
     *            cancellation, and accessing context information.
     * @throws Exception if an error occurs.
     */
    // This hard-cast to the naked class (without generics) solves this Java problem, which is apparently only an
    // issue in JavaC starting from JavaSE-17. It is not an issue in ECJ. A "hacky" fix to avoid changing the signature.
    // """
    // The method write(RemoteFile<capture#1-of ?>, ExecutionContext) in the type RemoteFile<capture#1-of ?>
    // is not applicable for the arguments (RemoteFile<Connection>, ExecutionContext).
    // """
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void copyLocalFile(final Path localFile, final RemoteFile<?> remoteFile,
        final ExecutionContext executionContext) throws Exception {
        remoteFile.write((RemoteFile)createRemoteFile(localFile.toUri(), null, null), executionContext);
    }

    private RemoteFiles() {
        throw new UnsupportedOperationException();
    }
}
