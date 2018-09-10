package org.knime.database.testing.framework.db;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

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
@SuppressWarnings("javadoc")
public final class SQLiteDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBType DB_TYPE = SQLite.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    public static SQLiteBuilder builder() {
        return builder(SQLiteDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    public static SQLiteBuilder builder(final String dialect, final String driver) {
        return new SQLiteBuilder(dialect, driver);
    }

    private SQLiteDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DefaultDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(DBProperties.get(DBProperties.SCRIPT_RESET_DB, getId()))) {
            while (rs.next()) {
                statement.execute(rs.getString(1));
            }
        }
    }

    public static final class SQLiteBuilder extends AbstractBuilder<SQLiteBuilder, SQLiteDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:sqlite:file:%s?mode=memory&cache=shared";

        private SQLiteBuilder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);
        }

        @Override
        public SQLiteDatabase build() throws SQLException {
            final String databaseName = DBProperties.get(DBProperties.DATABASE, getId());
            return new SQLiteDatabase(new DatabaseVO(getType(), getDialect(), getDriver(), String.format(DB_URL_PREFIX, databaseName),
                getJdbcProperties(), getInitialScript()));
        }

    }

}
