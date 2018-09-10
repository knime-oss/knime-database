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
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 * Microsoft SQL Server database wrapper class.
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public final class MSSQLServerDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBType DB_TYPE = MSSQLServer.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    public static MSSQLServerBuilder builder() {
        return builder(MSSQLServerDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    public static MSSQLServerBuilder builder(final String dialect, final String driver) {
        return new MSSQLServerBuilder(dialect, driver);
    }

    private MSSQLServerDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DefaultDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(DBProperties.get(SCRIPT_RESET_DB, getId()));
        }
    }

    public static final class MSSQLServerBuilder
        extends AbstractRemoteBuilder<MSSQLServerBuilder, MSSQLServerDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:jtds:sqlserver://";

        private String m_database;

        private MSSQLServerBuilder(final String dialect, final String driver) {
            super(MSSQLServer.DB_TYPE, dialect, driver);

            withDatabase(DBProperties.get(DATABASE, getId()));
        }

        public MSSQLServerBuilder withDatabase(final String database) {
            Objects.requireNonNull(database);
            m_database = database;
            return this;
        }

        @Override
        public MSSQLServerDatabase build() throws SQLException {
            final String url = DB_URL_PREFIX + getHost() + ":" + getPort() + "/" + m_database;
            return new MSSQLServerDatabase(
                new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties(), getInitialScript()));
        }

    }

}
