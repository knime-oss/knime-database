package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.PASSWORD;
import static org.knime.database.testing.framework.DBProperties.USER;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.database.api.DBType;
import org.knime.database.api.agent.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public final class SQLiteDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final DBProperties PROPERTIES = new DBProperties(DBType.SQL_LITE);

    public static SQLiteBuilder builder() {
        return new SQLiteBuilder();
    }

    private SQLiteDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, connection -> new DefaultDBValidator(connection));
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (final Statement statement = connection.createStatement();
                final ResultSet rs = statement.executeQuery(PROPERTIES.get(DBProperties.SCRIPT_RESET_DB));) {
            while (rs.next()) {
                statement.execute(rs.getString(1));
            }
        }
    }

    public static final class SQLiteBuilder extends AbstractBuilder<SQLiteBuilder, SQLiteDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:sqlite:file:memdb1?mode=memory&cache=shared";

        private SQLiteBuilder() {
            super(DBType.SQL_LITE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD));
        }

        @Override
        public SQLiteDatabase build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
            final String url = DB_URL_PREFIX;
            return new SQLiteDatabase(new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_initialScript));
        }

    }

}
