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

package org.knime.database.testing.framework;

import java.util.Optional;

import org.knime.database.DBType;

/**
 * Interface that allows to access the testing properties file.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public interface DBProperties {

    /**
     * Enable or disable database from a testing cycle.
     */
    String ENABLE = "enable";

    /**
     * Database host address.
     */
    String HOST = "host";

    /**
     * Database port.
     */
    String PORT = "port";

    /**
     * Database name.
     */
    String DATABASE = "database";

    /**
     * Database user name.
     */
    String USER = "user";

    /**
     * Database user password.
     */
    String PASSWORD = "password";

    /**
     * File path to a database driver.
     */
    String DRIVER_PATH = "driver.path";

    /**
     * SQL script to cleaning up a database after each executed test.
     */
    String SCRIPT_RESET_DB = "script.reset_db";

    /**
     * Enables testing of in-memory databases only like H2, SQLite and MS Access(UCanAccess).
     *
     */
    String IN_MEMORY_ONLY = "in_memory_only";

    /**
     * Finds common database property.
     *
     * @param key a name of the property to find
     * @return the property value
     */
    String get(String key);

    /**
     * Finds database property by database type only.
     *
     * @param key a name of the property to find
     * @param type the {@link DBType}
     * @return the property value
     */
    String get(String key, DBType type);

    /**
     * Finds property by database type, dialect and driver. If could not find than try to find property by database type
     * only.
     *
     * @param key a name of the property to find
     * @param id the {@link Database.ID}
     * @return the property value
     */
    String get(String key, Database.ID id);

    /**
     * Raw access to the test properties, in most cases it is better to use
     * {@link #get(String, org.knime.database.testing.framework.Database.ID)} or {@link #get(String, DBType)}.
     *
     * @param key the key to look up
     * @param prefix the prefix of the key
     * @return An {@link Optional} containing the resulting value or {@link Optional#empty()} if it was not found
     */
    Optional<String> get(String key, String prefix);
}
