package org.knime.database.testing.framework.db;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;
import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mssql.dialect.MSSQLServerDBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.db.DB2Database.DB2Builder;
import org.knime.database.testing.framework.validator.DefaultDBValidator;
import org.knime.database.testing.framework.validator.MSSQLServerDBValidator;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;

/**
 * Microsoft SQL Server database wrapper class.
 *
 * @author Viktor Buria
 */
public final class MSSQLServerDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBType DB_TYPE = MSSQLServer.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    /**
     * Creates a MS SQL Server database builder object.
     *
     * @return the {@link DB2Builder} object
     */
    public static MSSQLServerBuilder builder() {
        return builder(MSSQLServerDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    /**
     * Creates a MS SQL Server database builder object with predefined dialect and driver.
     *
     * @param dialect the database dialect
     * @param driver the database driver ID
     * @return the {@link DB2Builder} object
     */
    public static MSSQLServerBuilder builder(final String dialect, final String driver) {
        return new MSSQLServerBuilder(dialect, driver);
    }

    private MSSQLServerDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, MSSQLServerDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(DBProperties.get(SCRIPT_RESET_DB, getId()));
        }
    }

    /**
     * Builder for the MS SQL Server database object.
     *
     * @author Viktor Buria
     */
    public static final class MSSQLServerBuilder
        extends AbstractRemoteBuilder<MSSQLServerBuilder, MSSQLServerDatabase, DefaultDBValidator> {

        private String m_database;

        private boolean m_proprietary;

        private MSSQLServerBuilder(final String dialect, final String driver) {
            super(MSSQLServer.DB_TYPE, dialect, driver);

            withDatabase(DBProperties.get(DATABASE, getId()));
        }

        /**
         * Sets a database name.
         *
         * @param database the database name
         * @return self
         */
        public MSSQLServerBuilder withDatabase(final String database) {
            m_database = Objects.requireNonNull(database, "database");
            return this;
        }

        /**
         * Enables a database proprietary driver.
         *
         * @return self
         */
        public MSSQLServerBuilder withProprietaryDriver() {
            m_proprietary = true;
            return this;
        }

        @Override
        public MSSQLServerDatabase build() throws SQLException {
            final String location = getHost() + ":" + getPort();
            final String url = m_proprietary
                ? "jdbc:sqlserver://" + location + ";databaseName=" + m_database + ";sendTimeAsDateTime=false"
                : "jdbc:jtds:sqlserver://" + location + "/" + m_database;
            return new MSSQLServerDatabase(
                new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties()));
        }

    }

    /**
     * Driver locator for the MS SQL Server database.
     *
     * @author Viktor Buria
     */
    @SuppressWarnings("static-access")
    public static class MSSQLServerOfficialDriverLocator extends AbstractDriverLocator {
//*********************************************************************************************
// This code is partially copied from org.knime.database.extensions.sqlserver.driver.MSSQLServerOfficialDriverLocator
// which is located in the knime-database-proprietary repository which contains jdbc driver libs with none open source
// licenses and that why can not be used in the tests!!!
      //*********************************************************************************************

        /**
         * Attribute that contains the query for validating that a connection is usable.
         */
        public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

        /**
         * The {@link AttributeCollection} {@linkplain #getAttributes() of} Microsoft SQL Server drivers.
         */
        public static final AttributeCollection ATTRIBUTES;

        static {
            final AttributeCollection.Builder builder = AttributeCollection.builder(DBConnectionManager.getAttributes());
            ATTRIBUTE_VALIDATION_QUERY =
                builder.add(Accessibility.EDITABLE, DBConnectionManager.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0");
            // The "sendTimeAsDateTime=false" connection parameter is required to prevent an appearance the
            //      "The data types time and datetime are incompatible in the equal to operator" SQL error.
            //https://blogs.msdn.microsoft.com/jdbcteam/2010/04/08/using-time-and-date-data-types-part-1-its-about-time/
            final DerivableProperties jdbcProperties = new DerivableProperties();
            jdbcProperties.setDerivableProperty("sendTimeAsDateTime", ValueType.LITERAL, "false");
            builder.add(Accessibility.EDITABLE,
                DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES, jdbcProperties);
            ATTRIBUTES = builder.build();
        }

        private final String[] m_driverFiles;

        /**
         * Constructs a {@link MSSQLServerOfficialDriverLocator} object.
         *
         * @param driverFiles an arrays of the driver file paths
         */
        public MSSQLServerOfficialDriverLocator(final String[] driverFiles) {
            super(ATTRIBUTES);
            m_driverFiles = Objects.requireNonNull(driverFiles, "driverFiles");
        }

        @Override
        public DBType getDBType() {
            return MSSQLServer.DB_TYPE;
        }

        @Override
        public String getDriverId() {
            return "Official Driver for Microsoft SQL Server";
        }

        @Override
        public String getDriverName() {
            return "Official Driver for Microsoft SQL Server";
        }

        @Override
        public String[] getDriverFiles() {
            return m_driverFiles;
        }

        @Override
        public String getDriverClassName() {
            return "com.microsoft.sqlserver.jdbc.SQLServerDriver";
        }

        @Override
        public URLTemplates getURLTemplates() {
            return new URLTemplates(
                new URLTemplate(NAME_DEFAULT, "jdbc:sqlserver://<server>:1433;databaseName=<database_name>"));
        }

        @Override
        public String toString() {
            return "MSSQLServerOfficialDriverLocator [dbType=" + getDBType() + ", driverId=" + getDriverId()
                + ", driverName=" + getDriverName() + ", driverFiles=" + Arrays.toString(getDriverFiles())
                + ", driverClassName=" + getDriverClassName() + "]";
        }

    }

}
