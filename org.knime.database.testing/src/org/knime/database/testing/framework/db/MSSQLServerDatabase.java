package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mssql.dialect.MSSQLServerDBSQLDialect;
import org.knime.database.extensions.sqlserver.driver.MSSQLServerOfficialDriverLocator;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.db.DB2Database.DB2Builder;
import org.knime.database.testing.framework.validator.DefaultDBValidator;
import org.knime.database.testing.framework.validator.MSSQLServerDBValidator;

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
            final String url;
            if (m_proprietary) {
                withJdbcProperties(MSSQLServerOfficialDriverLocator.ATTRIBUTE_JDBC_PROPERTIES);
                url = "jdbc:sqlserver://" + location + ";databaseName=" + m_database;
            } else {
                url = "jdbc:jtds:sqlserver://" + location + "/" + m_database;
            }
            return new MSSQLServerDatabase(
                new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties()));
        }

    }
}
