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

package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.mysql.dialect.MySQLDBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;
import org.knime.database.testing.framework.validator.MySQLDBValidator;

/**
 * MySQL database wrapper class.
 *
 * @author Viktor Buria
 */
public final class MySQLDatabase extends AbstractDatabase<DefaultDBValidator> {

    /**The {@link DBType}.*/
    static final DBType DB_TYPE = MySQL.DB_TYPE;

    /**The default dialect id.*/
    static final String DEFAULT_DIALECT = MySQLDBSQLDialect.ID;

    private MySQLDatabase(final DatabaseVO databaseVO, final DBProperties properties) throws SQLException {
        super(databaseVO, MySQLDBValidator::new, properties);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(getDBProperties().get(SCRIPT_RESET_DB, getId()));
        }
    }

    /**
     * Builder for the MySQL database object.
     *
     * @author Viktor Buria
     */
    public static final class MySQLBuilder
        extends AbstractRemoteBuilder<MySQLBuilder, MySQLDatabase, DefaultDBValidator> {

        private static final String DB_URL_PREFIX = "jdbc:mysql://";

        private String m_database;

        /**
         * Constructor.
         *
         * @param dialect SQL dialect id
         * @param driver driver id
         */
        MySQLBuilder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);


            withJdbcProperty("useSSL", "false");
            withJdbcProperty("allowPublicKeyRetrieval", "true");
            withJdbcProperty("allowMultiQueries", "true");
        }

        @Override
        public MySQLBuilder withDBProperties(final DBProperties properties) {
            super.withDBProperties(properties);
            withDatabase(properties.get(DATABASE, getId()));
            return this;
        }

        /**
         * Sets a database name.
         *
         * @param database the database name
         * @return self
         */
        public MySQLBuilder withDatabase(final String database) {
            m_database = Objects.requireNonNull(database, "database");
            return this;
        }

        @Override
        public MySQLDatabase build() throws SQLException {
            final String url = DB_URL_PREFIX + getHost() + ":" + getPort() + "/" + m_database;
            return new MySQLDatabase(
                new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties()), getDBProperties());
        }

    }

}
