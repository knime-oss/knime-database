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

import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.util.DerivableProperties;

/**
 * Database as an abstraction for the database integration testing framework.
 *
 * @param <V> the type of the {@link DBValidator}
 *
 * @author Viktor Buria
 */
public interface Database<V extends DBValidator> {

    /**
     * A key for the database user name JDBC property.
     */
    String JDBC_PROPERTY_USER = "user";

    /**
     * A key for the database user password JDBC property.
     */
    String JDBC_PROPERTY_PASSWORD = "password";

    /**
     * Creates database ID by the given database type, dialect and driver.
     *
     * @param type the {@link DBType} object
     * @param dialect the {@link DBSQLDialect} ID.
     * @param driver the {@link DBDriverWrapper} ID.
     * @return the new database {@link Database.ID}
     */
    static ID id(final DBType type, final String dialect, final String driver) {
        return new ID(type, dialect, driver);
    }

    /**
     * Gets a database ID.
     *
     * @return the database {@link Database.ID} object
     */
    ID getId();

    /**
     * Gets a database URL.
     *
     * @return the database {@link URL} object
     */
    String getUrl();

    /**
     * Gets database user name.
     *
     * @return the database user name
     */
    String getUser();

    /**
     * Gets database user password.
     *
     * @return the database password
     */
    String getPassword();

    /**
     * Gets a database type.
     *
     * @return the {@link DBType} object.
     */
    DBType getType();

    /**
     * Gets a database dialect ID.
     *
     * @return the database {@link DBSQLDialect} id
     */
    String getDialect();

    /**
     * Gets a database driver ID.
     *
     * @return the {@link DBDriverWrapper} ID.
     */
    DBDriverWrapper getDriver();

    /**
     * Gets a database validator object.
     *
     * @return the {@link DBValidator} object
     */
    V getValidator();

    /**
     * Creates database connection and wrap it into {@link ConnectionProvider}.
     *
     * @return {@link ConnectionProvider}
     * @throws SQLException if database is not available
     */
    ConnectionProvider connectionProvider() throws SQLException;

    /**
     * Creates database connection.
     *
     * @return {@link Connection}
     * @throws SQLException if database is not available
     */
    TransactionManagingConnection connect() throws SQLException;

    /**
     * Removes all test data from a database.
     *
     * @throws SQLException if database throw an exception
     */

    void reset() throws SQLException;

    /**
     * Disposes database.
     *
     * @throws SQLException if database throw an exception
     */
    void dispose() throws SQLException;

    /**
     * Builder for the file-based and/or in-memory {@link Database} objects.
     *
     * @param <B> the type of the {@link org.knime.database.testing.framework.Database.DatabaseBuilder}
     * @param <D> the type of the {@link Database}
     *
     * @author Viktor Buria
     */
    @SuppressWarnings("rawtypes")
    interface DatabaseBuilder<B extends DatabaseBuilder, D extends Database> {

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
         * Builds the server-based {@link Database} object.
         *
         * @return the {@link Database} object.
         * @throws SQLException if database is not available
         */
        D build() throws SQLException;
    }

    /**
     * Builder for the server-based {@link Database} objects.
     *
     * @param <B> the type of the {@link org.knime.database.testing.framework.Database.RemoteDatabaseBuilder}
     * @param <D> the type of the {@link Database}
     * @author Viktor Buria
     */
    @SuppressWarnings("rawtypes")
    interface RemoteDatabaseBuilder<B extends RemoteDatabaseBuilder, D extends Database> extends DatabaseBuilder<B, D> {

        /**
         * Sets a database host.
         *
         * @param host the database host
         * @return self
         */
        B withHost(String host);

        /**
         * Sets a database port.
         *
         * @param port the database port
         * @return self
         */
        B withPort(int port);
    }

    /**
     * Database ID object.
     *
     * @author Viktor Buria
     */
    class ID {

        private final DBType m_type;

        private final String m_dialect;

        private final String m_driver;

        /**
         * Gets a database type.
         *
         * @return the {@link DBType}
         */
        public DBType getType() {
            return m_type;
        }

        /**
         * Gets a database dialect ID.
         *
         * @return the {@link DBSQLDialect} ID.
         */
        public String getDialect() {
            return m_dialect;
        }

        /**
         * Gets a database driver ID.
         *
         * @return the {@link DBDriverWrapper} ID.
         */
        public String getDriver() {
            return m_driver;
        }

        @Override
        public boolean equals(final Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof ID)) {
                return false;
            }
            final ID castOther = (ID)other;
            return Objects.equals(m_type, castOther.m_type) && Objects.equals(m_dialect, castOther.m_dialect)
                && Objects.equals(m_driver, castOther.m_driver);
        }

        @Override
        public int hashCode() {
            return Objects.hash(m_type, m_dialect, m_driver);
        }

        @Override
        public String toString() {
            return m_type.getId() + " / " + m_dialect + " / " + getDriver();
        }

        private ID(final DBType type, final String dialect, final String driver) {
            m_type = Objects.requireNonNull(type, "database type");
            m_dialect = Objects.requireNonNull(dialect, "driver");
            m_driver = Objects.requireNonNull(driver, "driver");
        }

    }

}
