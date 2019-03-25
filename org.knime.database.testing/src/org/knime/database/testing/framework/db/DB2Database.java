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

package org.knime.database.testing.framework.db;

import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableSet;
import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;
import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.db2.dialect.Db2DBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DB2Validator;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;

/**
 * IMB Db2 database wrapper class.
 *
 * @author Viktor Buria
 */
public final class DB2Database extends AbstractDatabase<DB2Validator> {

    private static final DBType DB_TYPE = Db2.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    /**
     * Creates an IBM Db2 database builder object.
     *
     * @return the {@link DB2Builder} object
     */
    public static DB2Builder builder() {
        return builder(Db2DBSQLDialect.ID, DEFAULT_DRIVER);
    }

    /**
     * Creates an IBM Db2 database builder object with predefined dialect and driver.
     *
     * @param dialect the database dialect
     * @param driver the database driver ID
     * @return the {@link DB2Builder} object
     */
    public static DB2Builder builder(final String dialect, final String driver) {
        return new DB2Builder(dialect, driver);
    }

    private DB2Database(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DB2Validator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rs =
                    statement.executeQuery(String.format(DBProperties.get(SCRIPT_RESET_DB, getId()), getUser()));
                Statement cleanStatement = connection.createStatement()) {
            while (rs.next()) {
                cleanStatement.execute(rs.getString(1));
            }
        }
    }

    /**
     * Builder for the IBM Db2 database object.
     *
     * @author Viktor Buria
     */
    public static final class DB2Builder extends AbstractRemoteBuilder<DB2Builder, DB2Database, DB2Validator> {

        private String m_database;

        private DB2Builder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);

            withDatabase(DBProperties.get(DATABASE, getId()));

        }

        /**
         * Sets a database name.
         *
         * @param database the database name
         * @return self
         */
        public DB2Builder withDatabase(final String database) {
            m_database = Objects.requireNonNull(database, "database");
            return this;
        }

        @Override
        public DB2Database build() throws SQLException {
            final String url = "jdbc:db2://" + getHost() + ":" + getPort() + "/" + m_database;
            return new DB2Database(new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties()));
        }

    }

    /**
     * Driver locator for the IBM Db2 database.
     *
     * @author Viktor Buria
     */
    public static class DB2DriverLocator extends AbstractDriverLocator {

        /**
         * Driver id.
         */
        public static final String DRIVER_ID = "IBM Db2";

        /**
         * Attribute that contains the query for validating that a connection is usable.
         */
        public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

        private static final AttributeCollection ATTRIBUTES;

        static {
            final AttributeCollection.Builder builder =
                AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
            final DerivableProperties properties = new DerivableProperties();
            properties.setDerivableProperty("retrieveMessagesFromServerOnGetMessage", ValueType.LITERAL, "true");
            builder.add(Accessibility.EDITABLE, DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES, properties);
            ATTRIBUTE_VALIDATION_QUERY = builder.add(Accessibility.EDITABLE,
                DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "VALUES 0");
            ATTRIBUTES = builder.build();
        }

        private final Set<String> m_driverPaths;

        /**
         * Constructs a {@link DB2DriverLocator} object.
         *
         * @param driverPaths the the driver file and directory path strings.
         */
        public DB2DriverLocator(final Collection<String> driverPaths) {
            super(ATTRIBUTES);
            m_driverPaths = driverPaths.isEmpty() ? emptySet() : unmodifiableSet(new LinkedHashSet<>(driverPaths));
        }

        @Override
        public DBType getDBType() {
            return Db2.DB_TYPE;
        }

        @Override
        public String getDriverId() {
            return DRIVER_ID;
        }

        @Override
        public String getDriverName() {
            return DRIVER_ID;
        }

        @Override
        public String getDriverClassName() {
            return "com.ibm.db2.jcc.DB2Driver";
        }

        @Override
        public Collection<String> getDriverPaths() {
            return m_driverPaths;
        }

        @Override
        public Origin getOrigin() {
            return Origin.CONFIG;
        }

        @Override
        public URLTemplates getURLTemplates() {
            return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:db2://<host>:50000/<database_name>"));
        }

        @Override
        public String toString() {
            return "DB2DriverLocator [dbType=" + getDBType() + ", driverId=" + getDriverId() + ", driverName="
                + getDriverName() + ", driverFiles=" + getDriverPaths() + ", driverClassName=" + getDriverClassName()
                + "]";
        }
    }
}
