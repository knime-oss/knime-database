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
 *
 * History
 *   Mar 23, 2018 (Noemi_Balassa): created
 */
package org.knime.database.util;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

/**
 * Utility methods for working with archive, e.g. JAR file, paths.
 *
 * @author Noemi Balassa
 */
public final class ArchivePaths {
    private static final String FILE_EXTENSION_JAR = ".jar";

    private static final String FILE_EXTENSION_ZIP = ".zip";

    /**
     * Tests that a path may locate a JAR or ZIP archive based on its file extension.
     *
     * @param path the path to test.
     * @return {@code true} iff {@code path}'s filename ends with a JAR of ZIP extension.
     */
    public static boolean hasJarOrZipFileExtension(final Path path) {
        final String fileName = path.toString();
        return fileName.endsWith(FILE_EXTENSION_JAR) || fileName.endsWith(FILE_EXTENSION_ZIP);
    }

    /**
     * Tests that a path locates an existing regular file that may be a JAR or ZIP archive based on its extension.
     *
     * @param path the path to test.
     * @param options options indicating how symbolic links are handled.
     * @return {@code true} iff {@code path} locates a regular file with a JAR of ZIP extension.
     */
    public static boolean isJarOrZipFilePath(final Path path, final LinkOption... options) {
        return Files.isRegularFile(path, options) && hasJarOrZipFileExtension(path);
    }

    private ArchivePaths() {
        throw new UnsupportedOperationException();
    }
}
