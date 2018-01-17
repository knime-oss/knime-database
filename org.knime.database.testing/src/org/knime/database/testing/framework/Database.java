package org.knime.database.testing.framework;

import java.sql.Connection;
import java.sql.SQLException;

import org.knime.database.api.DBType;
import org.knime.database.api.agent.connection.ConnectionProvider;
import org.knime.database.api.agent.driver.DBDriverWrapper;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public interface Database<V extends DBValidator> {

    String JDBC_PROPERTY_USER = "user";

    String JDBC_PROPERTY_PASSWORD = "password";

    String getUrl();

    String getUser();

    String getPassword();

    DBType getDbType();

    DBDriverWrapper getDriver();

    V getValidator();

    /**
     * Create database connection and wrap it to the ConnectionProvider
     *
     * @return {@link ConnectionProvider}
     * @throws SQLException
     */
    ConnectionProvider connectionProvider() throws SQLException;

    /**
     * Create database connection
     *
     * @return {@link Connection}
     * @throws SQLException
     */
    Connection connect() throws SQLException;

    /**
     * Rest state of database
     *
     * @throws SQLException
     */
    void reset() throws SQLException;

    /**
     * Dispose database
     *
     * @throws SQLException
     */
    void dispose() throws SQLException;

    @SuppressWarnings("rawtypes")
    interface DatabaseBuilder<B extends DatabaseBuilder, D extends Database> {
        B withUser(String user);

        B withPassword(String password);

        B withJdbcProperty(String key, String value);

        B withInitialScript(String sql);

        D build() throws SQLException;
    }

    @SuppressWarnings("rawtypes")
    interface RemoteDatabaseBuilder<B extends RemoteDatabaseBuilder, D extends Database> extends DatabaseBuilder<B, D> {

        B withHost(String host);

        B withPort(int port);
    }
}
