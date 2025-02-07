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

/**
 * Collection of warnings and other messages for the database connector nodes.
 *
 * @author Viktor Buria
 */
public final class ConnectorMessages {

    /**
     * Message when database types are not available.
     */
    public static final String DATABASE_TYPES_ARE_NOT_AVAILABLE = "Database types are not available.";

    /**
     * Message when database type was not selected.
     */
    public static final String DATABASE_TYPE_IS_NOT_SELETCED = "Please select a database type.";

    /**
     * Message when database type was not found by id.
     */
    public static final String DATABASE_TYPE_IS_NOT_FOUND = "Could not find the [%s] database type.";

    /**
     * Message when database dialect was not selected.
     */
    public static final String DATABASE_DIALECT_IS_NOT_SELECTED = "Please select a database dialect.";

    /**
     * Message when database dialect was not found by id.
     */
    public static final String DATABASE_DIALECT_IS_NOT_FOUND = "Could not find the [%s] database dialect.";

    /**
     * Message when database driver was not found by id.
     */
    public static final String DATABASE_DRIVER_IS_NOT_COMPATIBLE =
        "The [%s] database driver is not compatible with the [%s] database type.";

    /**
     * Message when database driver was not selected.
     */
    public static final String DATABASE_DRIVER_IS_NOT_SELECTED = "Please select a driver name.";

    /**
     * Message when database driver was not found by id.
     */
    public static final String DATABASE_DRIVER_IS_NOT_FOUND = "Could not find the [%s] database driver.";

    /**
     * Message when no database driver is registered .
     * @since 5.4
     */
    public static final String DATABASE_DRIVER_NONE_REGISTERED =
            "Could not find any database driver for the [%s] database type.";

    /**
     * Message when database host was not defined.
     */
    public static final String DATABASE_HOST_IS_NOT_DEFINED = "Database host is not defined.";

    /**
     * Message when database port was not defined.
     */
    public static final String DATABASE_PORT_IS_NOT_DEFINED = "Database port is not defined.";

    /**
     * Message when database name was not defined.
     */
    public static final String DATABASE_NAME_IS_NOT_DEFINED = "Database name is not defined.";

    /**
     * Message when database schema was not defined.
     * @since 4.4
     */
    public static final String DATABASE_SCHEMA_IS_NOT_DEFINED = "Database schema is not defined.";

    /**
     * Message when database URL host was not defined.
     */
    public static final String DATABASE_URL_IS_NOT_DEFINED = "Database URL is not defined.";

    /**
     * Message when path to database file was not defined.
     */
    public static final String DATABASE_PATH_IS_NOT_DEFINED = "Please enter a valid database path.";

    /**
     * Message when the template-based URL is blank.
     */
    public static final String DATABASE_DRIVER_URL_IS_BLANK =
        "The database URL created based on the driver's template is blank.";

    /**
     * Message when the template-based URL is blank.
     */
    public static final String DATABASE_DRIVER_URL_TEMPLATE_IS_INVALID =
        "The URL template of the driver is not valid. A possible cause is the nesting of tokens of the same kind."
            + " Please refer to the node documentation for more information about the supported URL template syntax.";

    /**
     * Message when name of in-memory database file was not defined.
     */
    public static final String IN_MEMORY_DATABSE_NAME_IS_NOT_DEFINED = "Please enter a valid in-memory database path.";

    /**
     * Message when there is no available driver.
     */
    public static final String EMPTY_DRIVER_LIST =
        "Please register a compatible driver via the KNIME preference page. (For details see the log file)";

    /**
     * Message when a database in the in-memory mode.
     */
    public static final String DATABASE_IN_THE_IN_MEMORY_MODE =
        "Data is stored only in memory and will become unavailable when the connector node is reset"
            + " or the application is closed.";

    private ConnectorMessages() {
        throw new UnsupportedOperationException();
    }

}
