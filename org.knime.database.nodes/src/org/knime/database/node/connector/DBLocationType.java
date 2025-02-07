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

package org.knime.database.node.connector;

import static java.util.Objects.requireNonNull;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * An enumeration with available database location types for database connector nodes.
 *
 * @author Viktor Buria
 */
public enum DBLocationType {

        /**
         * Unknown location.
         */
        NONE(""),
        /**
         * When database could be accessed as a file in a file system.
         */
        FILE("file"),
        /**
         * For the in-memory databases.
         */
        IN_MEMORY("in-memory"),
        /**
         * A database available at a network address.
         */
        NETWORK("network");

    private static final Map<String, DBLocationType> LOCATION_MAP =
        Arrays.stream(values()).collect(Collectors.toMap(DBLocationType::name, Function.identity()));

    /**
     * Finds {@linkplain DBLocationType database location types} if any, otherwise returns the
     * {@linkplain DBLocationType#NONE none}.
     *
     * @param name the database location as a {@link String}
     * @return the {@link DBLocationType} by the given name
     */
    public static DBLocationType findOrElseNone(final String name) {
        return LOCATION_MAP.getOrDefault(name, NONE);
    }

    private final String m_userFriendlyName;

    /**
     * Constructs a {@link DBLocationType} constant.
     *
     * @param userFriendlyName the user-friendly name of the location type constant.
     */
    DBLocationType(final String userFriendlyName) {
        m_userFriendlyName = requireNonNull(userFriendlyName, "userFriendlyName");
    }

    /**
     * Gets the user-friendly name of this location type constant.
     *
     * @return a non-{@code null}, but possibly empty, string value.
     */
    public String getUserFriendlyName() {
        return m_userFriendlyName;
    }

}
