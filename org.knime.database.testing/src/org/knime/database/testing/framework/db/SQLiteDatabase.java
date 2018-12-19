package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.extension.sqlite.dialect.SQLiteDBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 * SQLite database wrapper class.
 *
 * @author Viktor Buria
 */
public final class SQLiteDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBType DB_TYPE = SQLite.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    /**
     * Creates a SQLite database builder object.
     * 
     * @return the {@link SQLiteBuilder} object
     */
    public static SQLiteBuilder builder() {
        return builder(SQLiteDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    /**
     * Creates a SQLite database builder object with predefined dialect and driver.
     * 
     * @param dialect the database dialect
     * @param driver the database driver ID
     * @return the {@link SQLiteBuilder} object
     */
    public static SQLiteBuilder builder(final String dialect, final String driver) {
        return new SQLiteBuilder(dialect, driver);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(DBProperties.get(DBProperties.SCRIPT_RESET_DB, getId()));) {
            while (rs.next()) {
                statement.execute(rs.getString(1));
            }
        }
    }

    private SQLiteDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DefaultDBValidator::new);
    }

    /**
     * Builder for the SQLite database object.
     * 
     * @author Viktor Buria
     */
    public static final class SQLiteBuilder extends AbstractBuilder<SQLiteBuilder, SQLiteDatabase, DefaultDBValidator> {

        private String m_database;

        @Override
        public SQLiteDatabase build() throws SQLException {
            final String url = "jdbc:sqlite:file:" + m_database + "?mode=memory&cache=shared";
            return new SQLiteDatabase(new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties()));
        }

        /**
         * Sets a database name.
         * 
         * @param database the database name
         * @return self
         */
        public SQLiteBuilder withDatabase(final String database) {
            m_database = Objects.requireNonNull(database, "database");
            return this;
        }

        private SQLiteBuilder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);

            withDatabase(DBProperties.get(DATABASE, getId()));
        }

    }

}
