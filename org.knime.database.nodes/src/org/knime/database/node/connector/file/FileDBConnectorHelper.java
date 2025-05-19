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

package org.knime.database.node.connector.file;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.pathresolve.ResolverUtil;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Label;

/**
 * Helper for file-based database connectors.
 *
 * @author Viktor Buria
 */
public final class FileDBConnectorHelper {

    /**
     * The label for the location type setting.
     *
     * @see LocationType
     * @since 5.5
     */
    public static final String LOCATION_TYPE_TITLE = "Location type";

    /**
     * The description for the location type setting.
     *
     * @see LocationType
     * @since 5.5
     */
    public static final String LOCATION_TYPE_DESCRIPTION = "Specify the location type of the database.";

    /**
     * Location types for file-based connectors.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     * @since 5.5
     */
    @SuppressWarnings("restriction")
    public enum LocationType {
            /**
             * Using a database file.
             */
            @Label(value = "Path", description = "Use a database file.")
            PATH, //
            /**
             * Using in-memory database.
             */
            @Label(value = "In-memory", description = "Use in-memory database.")
            IN_MEMORY
    }

    /**
     * Computes the path to the database file.
     *
     * @param dbPath the database file path.
     * @param extensionsToRemove the file extensions to remove from the file path. E.g. the H2 database adds a file
     *            extension automatically, so it is better to remove extension in advance.
     * @return the computed database file path as a {@link String}.
     * @throws InvalidSettingsException if the given dbPath cannot be resolved.
     * @throws NullPointerException if {@code dbPath} is {@code null}.
     */
    public static String computeDatabasePath(final String dbPath, final Set<String> extensionsToRemove)
        throws InvalidSettingsException {
        requireNonNull(dbPath, "dbPath");
        String path;
        try {
            final URL url = new URL(dbPath);
            final URI uri =
                new URI(url.getProtocol(), url.getHost(), URLDecoder.decode(url.getPath(), UTF_8.name()), null);
            File resolveURItoLocalFile = ResolverUtil.resolveURItoLocalFile(uri);
            if (resolveURItoLocalFile == null) {
                throw new InvalidSettingsException("Database file path " + dbPath + " can not be resolved.");
            }
            resolveURItoLocalFile = resolveURItoLocalFile.getCanonicalFile();
            path = removeFileExtension(resolveURItoLocalFile.getAbsolutePath(), extensionsToRemove);
        } catch (IOException | URISyntaxException e) {
            path = removeFileExtension(dbPath, extensionsToRemove);
        }
        return path;
    }

    /**
     * Removes the provided file extensions.
     *
     * @param filePath the database file path.
     * @param extensionsToRemove the file extensions to remove from the file path.
     * @return the original database file path if there was no extension to remove, otherwise the truncated path.
     * @throws NullPointerException if {@code filePath} is {@code null}.
     */
    public static String removeFileExtension(final String filePath, final Set<String> extensionsToRemove) {
        requireNonNull(filePath, "filePath");
        if (extensionsToRemove == null || extensionsToRemove.isEmpty()) {
            return filePath;
        }
        final String pathToLowerCase = filePath.toLowerCase(Locale.ENGLISH);
        final Optional<String> fileExtension =
            extensionsToRemove.stream().map(String::toLowerCase).filter(pathToLowerCase::endsWith).findFirst();
        return fileExtension.map(s -> filePath.substring(0, filePath.length() - s.length())).orElse(filePath);
    }

    private FileDBConnectorHelper() {
        throw new UnsupportedOperationException();
    }

}
