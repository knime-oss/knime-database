package org.knime.database.testing.framework.db;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;
import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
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
    @SuppressWarnings("static-access")
    public static class DB2DriverLocator extends AbstractDriverLocator {

        /**Driver id. */
        public static final String DRIVER_ID = "IBM Db2";

        /**
         * Attribute that contains the query for validating that a connection is usable.
         */
        public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

        private static final AttributeCollection ATTRIBUTES;

        static {
            final AttributeCollection.Builder builder =
                AttributeCollection.builder(DBConnectionManager.getAttributes());
            final DerivableProperties properties = new DerivableProperties();
            properties.setDerivableProperty("retrieveMessagesFromServerOnGetMessage", ValueType.LITERAL, "true");
            builder.add(Accessibility.EDITABLE, DBConnectionManager.ATTRIBUTE_JDBC_PROPERTIES, properties);
            ATTRIBUTE_VALIDATION_QUERY =
                builder.add(Accessibility.EDITABLE, DBConnectionManager.ATTRIBUTE_VALIDATION_QUERY, "VALUES 0");
            ATTRIBUTES = builder.build();
        }

        private final String[] m_driverFiles;

        /**
         * Constructs a {@link DB2DriverLocator} object.
         *
         * @param driverFiles an arrays of the driver file paths
         */
        public DB2DriverLocator(final String[] driverFiles) {
            super(ATTRIBUTES);
            m_driverFiles = Objects.requireNonNull(driverFiles, "driverFiles");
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
        public String[] getDriverFiles() {
            return m_driverFiles;
        }

        @Override
        public String getDriverClassName() {
            return "com.ibm.db2.jcc.DB2Driver";
        }

        @Override
        public URLTemplates getURLTemplates() {
            return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:db2://<host>:50000/<database_name>"));
        }

        @Override
        public String toString() {
            return "DB2DriverLocator [dbType=" + getDBType() + ", driverId=" + getDriverId() + ", driverName="
                + getDriverName() + ", driverFiles=" + Arrays.toString(getDriverFiles()) + ", driverClassName="
                + getDriverClassName() + "]";
        }
    }
}
