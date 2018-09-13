package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.PASSWORD;
import static org.knime.database.testing.framework.DBProperties.USER;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.core.node.NodeLogger;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public final class SQLiteDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SQLiteDatabase.class);

    private static final DBProperties PROPERTIES = new DBProperties(SQLite.DB_TYPE);

    public static SQLiteBuilder builder() {
        return new SQLiteBuilder();
    }

    private SQLiteDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DefaultDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(PROPERTIES.get(DBProperties.SCRIPT_RESET_DB));) {
            while (rs.next()) {
                statement.execute(rs.getString(1));
            }
        }
    }

    public static final class SQLiteBuilder extends AbstractBuilder<SQLiteBuilder, SQLiteDatabase> {

        private static final String DATABASE_NAME = PROPERTIES.get(DATABASE);

        private static final String DB_URL_PREFIX = "jdbc:sqlite:file:" + DATABASE_NAME + "?mode=memory&cache=shared";

        private SQLiteBuilder() {
            super(SQLite.DB_TYPE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD));
        }

        @Override
        public SQLiteDatabase build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(getDbType());
            return new SQLiteDatabase(
                new DatabaseVO(getDbType(), driver, DB_URL_PREFIX, getJdbcProperties(), getInitialScript()));
        }

    }

}
