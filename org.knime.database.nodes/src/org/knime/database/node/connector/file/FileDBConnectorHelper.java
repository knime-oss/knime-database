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
 *   Jul 13, 2018 (Viktor Buria): created
 */
package org.knime.database.node.connector.file;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.knime.core.node.NodeLogger;
import org.knime.core.util.pathresolve.ResolverUtil;

/**
 * Helper for file-based database connectors.
 *
 * @author Viktor Buria
 */
public final class FileDBConnectorHelper {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(FileDBConnectorHelper.class);

    /**
     * Computes path to the database file.
     *
     * @param dbPath the database file path; not {@code null}
     * @param extensionsToRemove the array of file extensions to remove from the file path. H2 database will add a file
     *            extension automatically, so it is better to remove extension in advance.
     * @return the computed database file path as a {@link String}
     */
    public static String computeDatabasePath(final String dbPath, final String[] extensionsToRemove) {
        Objects.requireNonNull(dbPath, "dbPath");
        String path;
        try {
            final URL url = new URL(dbPath);
            final URI uri =
                new URI(url.getProtocol(), url.getHost(), URLDecoder.decode(url.getPath(), UTF_8.name()), null);

            File resolveURItoLocalFile = ResolverUtil.resolveURItoLocalFile(uri);
            if (resolveURItoLocalFile == null) {
                LOGGER.warnWithFormat("Database file must be a local file, but %s seems to be a remote file.", dbPath);
                return null;
            }
            resolveURItoLocalFile = resolveURItoLocalFile.getCanonicalFile();

            path = removeFileExtension(resolveURItoLocalFile.getAbsolutePath(), extensionsToRemove);
        } catch (IOException | URISyntaxException e) {
            path = removeFileExtension(dbPath, extensionsToRemove);
        }
        return path;
    }

    /**
     * Removes provided file extensions.
     *
     * @param filePath the database file path; not {@code null}
     * @param extensionsToRemove the array of file extensions to remove from the file path.
     * @return the original database file path if no extensions to remove otherwise truncated path.
     */
    public static String removeFileExtension(final String filePath, final String[] extensionsToRemove) {
        Objects.requireNonNull(filePath, "filePath");
        if (extensionsToRemove == null || extensionsToRemove.length == 0) {
            return filePath;
        } else {
            final String pathToLowerCase = filePath.toLowerCase(Locale.ENGLISH);
            final Optional<String> fileExtension = Arrays.stream(extensionsToRemove).map(String::toLowerCase)
                .filter(pathToLowerCase::endsWith).findFirst();

            return fileExtension.map(s -> filePath.substring(0, filePath.length() - s.length())).orElse(filePath);
        }
    }

    private FileDBConnectorHelper() {
        throw new UnsupportedOperationException();
    }

}
