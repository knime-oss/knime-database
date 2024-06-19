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

package org.knime.database.driver;

import java.sql.Driver;
import java.util.Collection;

import org.knime.database.DBType;
import org.knime.database.DBTypeProvider;
import org.knime.database.driver.DBDriverDefinition.Origin;

/**
 * A container for the location of database driver files and {@link Driver} class name.
 *
 * @author Tamas_Pacsay
 */
public interface DBDriverLocator extends DBTypeProvider, DBDriverProperties {

    /**
     * Creates the standard formatted driver id for the given database type and driver version.
     *
     * @param type {@link DBType} type of the database the driver is for
     * @param version of the JDBC driver e.g. 9.4.0
     * @return the standard driver id for the given
     * @see #getDriverId()
     * @since 4.5
     */
    static String createDriverId(final DBType type, final String version) {
        return "built-in-" + type.getId() + "-" + version;
    }


    /**
     * Utility method that generates a standard driver name.
     *
     * @param type type of the database
     * @param version version of the driver
     * @param deprecated flag that indicates if the driver is deprecated or not
     * @return the driver name to display to the user
     * @since 5.3
     */
    static String createDriverName(final DBType type, final String version,
        final boolean deprecated) {
        return appendDeprecatedName("Driver for " + type.getName() + " v." + version, deprecated);
    }

    /**
     * Utility method that appends the deprecated flag to the given driver name if it is deprecated.
     *
     * @param name the name without the deprecated flag
     * @param deprecated flag that indicates if the driver is deprecated or not
     * @return the driver name to display to the user
     * @since 5.3
     */
    static String appendDeprecatedName(final String name, final boolean deprecated) {
        return name + (deprecated ? " (unsupported)" : "");
    }

    /**
     * Gets the ID of the database driver.
     *
     * @return the ID of the database driver
     * @see #createDriverId(DBType, String)
     */
    String getDriverId();

    /**
     * Gets the name of the database driver.
     *
     * @return the name of the database driver
     * @see #createDriverName(DBType, String, boolean)
     */
    String getDriverName();

    /**
     * Gets the {@link Collection} of driver path strings.
     *
     * @return an unmodifiable {@link Collection} of the paths of files and directories that contain driver classes.
     */
    Collection<String> getDriverPaths();

    /**
     * Gets the name of the driver class.
     *
     * @return the name of the driver class
     */
    String getDriverClassName();

    /**
     * Gets the {@linkplain Origin origin} of this {@link DBDriverLocator}.
     *
     * @return an {@link Origin} constant.
     */
    Origin getOrigin();

    /**
     * Indicates if a driver should be shown in the generic DB Connector node and not only in its dedicated
     * connector node e.g. BigQuery Connector
     *
     * @return <code>true</code> if the driver should be shown in the generic connector node
     * @since 5.3
     */
    default boolean showInGenericConnector() {
        return true;
    }
}
