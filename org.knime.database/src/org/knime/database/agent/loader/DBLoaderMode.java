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
package org.knime.database.agent.loader;

import static java.util.Collections.emptySet;
import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.agent.loader.DBLoaderMode.Nature.REMOTE_FILE;
import static org.knime.database.agent.loader.DBLoaderMode.Nature.STREAM;
import static org.knime.database.agent.loader.DBLoaderMode.Nature.TEMPORARY_FILE;

import java.util.HashSet;
import java.util.Set;

/**
 * A uniquely identified <em>mode</em> for controlling how a {@link DBLoader} agent performs its task.
 *
 * @author Noemi Balassa
 */
public final class DBLoaderMode {
    /**
     * An inherent feature of {@linkplain DBLoaderMode loader modes}.
     * <p>
     * The static instances defined in this class are handled automatically by default loader node and agent
     * implementations. Additional natures with carefully chosen identifiers may be used by extensions' custom loader
     * modes.
     * </p>
     *
     * @author Noemi Balassa
     */
    public static final class Nature {
        /**
         * Loader mode nature that indicates the loading from a stream.
         */
        public static final Nature STREAM = new Nature("stream");

        /**
         * Loader mode nature that indicates a temporary file being created.
         */
        public static final Nature TEMPORARY_FILE = new Nature("temporary_file");

        /**
         * Loader mode nature that indicates the loading from a file on the database server/machine.
         */
        public static final Nature REMOTE_FILE = new Nature("remote_file", true);

        private final boolean m_connected;

        private final String m_id;

        /**
         * Constructs a {@link Nature} object.
         *
         * @param id the unique identifier of the loader mode nature.
         * @throws NullPointerException if {@code id} is {@code null}.
         */
        public Nature(final String id) {
            this(id, false);
        }

        /**
         * Constructs a {@link Nature} object.
         *
         * @param id the unique identifier of the loader mode nature.
         * @param connected the indicator of whether the loader mode nature has a file connection requirement.
         * @throws NullPointerException if {@code id} is {@code null}.
         */
        public Nature(final String id, final boolean connected) {
            m_id = requireNonNull(id, "id");
            m_connected = connected;
        }

        @Override
        public boolean equals(final Object obj) {
            return this == obj || obj instanceof Nature && m_id.equals(((Nature)obj).m_id);
        }

        @Override
        public int hashCode() {
            return m_id.hashCode();
        }

        /**
         * Gets whether this nature has a file connection requirement.
         *
         * @return {@code true} iff this nature requires a file connection.
         */
        public boolean isConnected() {
            return m_connected;
        }
    }

    /**
     * Database loading mode to load data from a local file.
     * <p>
     * <em><strong>Local file</strong></em>
     * </p>
     * <p>
     * <em>Load the file from the KNIME server/machine.</em>
     * </p>
     */
    public static final DBLoaderMode LOCAL_TEMPORARY_FILE = new DBLoaderMode("localTemporaryFile", "Local file",
        "Load the file from the KNIME server/machine.", TEMPORARY_FILE);

    /**
     * Database loading mode to load data from a streamed local file.
     * <p>
     * <em><strong>File stream</strong></em>
     * </p>
     * <p>
     * <em>Load the data by streaming from a local file.</em>
     * </p>
     */
    public static final DBLoaderMode LOCAL_TEMPORARY_FILE_STREAM = new DBLoaderMode("localTemporaryFileStream",
        "File stream", "Load the data by streaming from a temporarily created local file.", STREAM, TEMPORARY_FILE);

    /**
     * Database loading mode to load data by streaming from memory.
     * <p>
     * <em><strong>Memory stream</strong></em>
     * </p>
     * <p>
     * <em>Load the data by streaming from memory.</em>
     * </p>
     */
    public static final DBLoaderMode MEMORY_STREAM =
        new DBLoaderMode("memoryStream", "Memory stream", "Load the data by streaming from memory.", STREAM);

    /**
     * Database loading mode to load data from a remote file.
     * <p>
     * <em><strong>Remote file</strong></em>
     * </p>
     * <p>
     * <em>Load the file from the database server/machine.</em>
     * </p>
     */
    public static final DBLoaderMode REMOTE_TEMPORARY_FILE = new DBLoaderMode("remoteTemporaryFile", "Remote file",
        "Load the file from the database server/machine.", TEMPORARY_FILE, REMOTE_FILE);

    private final boolean m_connected;

    private final String m_description;

    private final String m_id;

    private final String m_name;

    private final Set<Nature> m_natures;

    /**
     * Constructs a {@link DBLoaderMode} object.
     * <p>
     * It is possible to assign a different name and/or description to the same mode by creating a new instance with the
     * same ID.
     * </p>
     *
     * @param id the unique identifier of the mode.
     * @param name the descriptive short name of the mode.
     * @param description the optional lengthier description of the mode.
     * @param natures the {@linkplain Nature natures} whose combination defines the mode.
     * @throws IllegalArgumentException if {@code id} or {@code name} is blank, or if a nature is specified more than
     *             once.
     * @throws NullPointerException if {@code id} or {@code name} is {@code null}.
     */
    public DBLoaderMode(final String id, final String name, final String description, final Nature... natures) {
        if (isBlank(requireNonNull(id, "id"))) {
            throw new IllegalArgumentException("id must not be blank.");
        }
        if (isBlank(requireNonNull(name, "name"))) {
            throw new IllegalArgumentException("name must not be blank.");
        }
        m_id = id;
        m_description = isBlank(description) ? null : description;
        m_name = name;
        final int natureCount = requireNonNull(natures, "natures").length;
        boolean connected = false;
        if (natureCount == 0) {
            m_natures = emptySet();
        } else {
            final Set<Nature> natureSet = new HashSet<>(natureCount);
            for (int i = 0; i < natureCount; ++i) {
                final Nature nature = natures[i];
                if (nature == null) {
                    throw new NullPointerException("natures[" + i + ']');
                }
                if (!natureSet.add(nature)) {
                    throw new IllegalArgumentException("natures[" + i + "] is repeated.");
                }
                connected |= nature.isConnected();
            }
            m_natures = natureSet;
        }
        m_connected = connected;
    }

    @Override
    public boolean equals(final Object obj) {
        return this == obj || obj instanceof DBLoaderMode && m_id.equals(((DBLoaderMode)obj).m_id);
    }

    /**
     * Gets the optional lengthier description of this mode.
     *
     * @return a non-blank description string or {@code null}.
     */
    public String getDescription() {
        return m_description;
    }

    /**
     * Gets the unique identifier of this mode.
     *
     * @return a non-black string.
     */
    public String getId() {
        return m_id;
    }

    /**
     * Gets the descriptive short name of this mode.
     *
     * @return a non-black string.
     */
    public String getName() {
        return m_name;
    }

    @Override
    public int hashCode() {
        return m_id.hashCode();
    }

    /**
     * Returns whether this mode has a nature with a file connection requirement.
     *
     * @return {@code true} iff this mode has a nature with a file connection requirement.
     */
    public boolean hasConnectedNature() {
        return m_connected;
    }

    /**
     * Returns whether this mode has the given nature.
     *
     * @param nature the loader mode nature to test for being an inherent feature of this mode.
     * @return {@code true} iff this mode has the given nature.
     */
    public boolean hasNature(final Nature nature) {
        return m_natures.contains(nature);
    }
}
