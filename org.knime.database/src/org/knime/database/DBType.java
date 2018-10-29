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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.strip;
import static org.apache.commons.lang3.StringUtils.stripToNull;

import java.util.Objects;

import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DefaultDBTypeMappingRegistry;

/**
 * Type of database e.g. Oracle, MySQL, etc.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter
 */
public class DBType {
    /**
     * The singleton instance of the reserved "default" database type.
     */
    public static final DBType DEFAULT =
            new DBType("default", "Default", null, DefaultDBTypeMappingRegistry.getInstance());

    private final String m_description;

    private final String m_id;

    private final String m_name;

    private final DBTypeMappingRegistry<? extends DBSource, ? extends DBDestination> m_registry;

    /**
     * Constructs a {@link DBType}.
     *
     * @param id the unique ID of the database type.
     * @param name the short, visible name of the database type.
     * @param description the lengthier description of database type, optional.
     * @throws IllegalArgumentException if {@code id} or {@code name} is empty or whitespace only.
     * @throws NullPointerException if {@code id} or {@code name} is {@code null}.
     */
    DBType(final String id, final String name, final String description,
        final DBTypeMappingRegistry<? extends DBSource, ? extends DBDestination> registry) {
        final String strippedId = strip(requireNonNull(id, "id"));
        if (strippedId.isEmpty()) {
            throw new IllegalArgumentException("id must not be " + (id.isEmpty() ? "empty." : "whitespace only."));
        }
        final String strippedName = strip(requireNonNull(name, "name"));
        if (strippedName.isEmpty()) {
            throw new IllegalArgumentException("name must not be " + (name.isEmpty() ? "empty." : "whitespace only."));
        }
        m_id = id;
        m_name = name;
        m_description = stripToNull(description);
        m_registry = requireNonNull(registry, "registry");
    }

    /**
     * @return the registry
     */
    public DBTypeMappingRegistry<? extends DBSource, ? extends DBDestination> getRegistry() {
        return m_registry;
    }

    /**
     * Gets the optional lengthier description of database type.
     *
     * @return the lengthier description of database type that may also be {@code null} or blank.
     */
    public String getDescription() {
        return m_description;
    }

    /**
     * Gets the unique identifier of the database type.
     *
     * @return the unique ID of the database type, never {@code null}, empty, or blank.
     */
    public String getId() {
        return m_id;
    }

    /**
     * Gets the short name of the database type.
     *
     * @return the short name of the database type, never {@code null}, empty, or blank.
     */
    public String getName() {
        return m_name;
    }

    @Override
    public int hashCode() {
        return Objects.hash(m_id);
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        final DBType other = (DBType)obj;
        return m_id == null ? other.m_id == null : m_id.equals(other.m_id);
    }

    @Override
    public String toString() {
        return "DBType(id=" + m_id + ", name=" + m_name + ", description=" + m_description + ")";
    }

}
