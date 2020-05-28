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

package org.knime.database.testing.framework;

import java.sql.SQLException;

import org.knime.database.attribute.Attribute;
import org.knime.database.util.DerivableProperties;

/**
 * Builder for the file-based and/or in-memory {@link Database} objects.
 *
 * @param <B> the type of the {@link org.knime.database.testing.framework.DatabaseBuilder}
 * @param <D> the type of the {@link Database}
 *
 * @author Viktor Buria
 */
@SuppressWarnings("rawtypes")
public interface DatabaseBuilder<B extends DatabaseBuilder, D extends Database> {

    /**
     * Sets a database user name.
     *
     * @param user database user name.
     * @return self
     */
    B withUser(String user);

    /**
     * Sets a database user password.
     *
     * @param password the database password
     * @return self
     */
    B withPassword(String password);

    /**
     * Adds database JDBC property.
     *
     * @param key the property name
     * @param value the property value
     * @return self
     */
    B withJdbcProperty(String key, String value);

    /**
     * Sets all the JDBC properties.
     *
     * @param props the DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES
     * @return self
     */
    B withJdbcProperties(Attribute<DerivableProperties> props);

    /**
     * Sets the {@link DBProperties}.
     *
     * @param properties {@link DBProperties} to use
     * @return self
     */
    B withDBProperties(DBProperties properties);

    /**
     * Builds the server-based {@link Database} object.
     *
     * @return the {@link Database} object.
     * @throws SQLException if database is not available
     */
    D build() throws SQLException;
}
