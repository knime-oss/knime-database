package org.knime.database.testing.framework;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.knime.database.DBType;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.driver.DBDriverWrapper;

/**
 * Wrapper for a database.
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public interface Database<V extends DBValidator> {

    String JDBC_PROPERTY_USER = "user";

    String JDBC_PROPERTY_PASSWORD = "password";

    static ID id(final DBType type, final String dialect, final String driver) {
        return new ID(type, dialect, driver);
    }

    ID getId();

    String getUrl();

    String getUser();

    String getPassword();

    DBType getType();

    String getDialect();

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

    class ID {

        private final DBType m_type;

        private final String m_dialect;

        private final String m_driver;

        public DBType getType() {
            return m_type;
        }

        public String getDialect() {
            return m_dialect;
        }

        public String getDriver() {
            return m_driver;
        }

        @Override
        public boolean equals(final Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof ID)) {
                return false;
            }
            ID castOther = (ID)other;
            return new EqualsBuilder().append(m_type, castOther.m_type).append(m_dialect, castOther.m_dialect)
                .append(m_driver, castOther.m_driver).isEquals();
        }

        @Override
        public int hashCode() {
            return new HashCodeBuilder().append(m_type).append(m_dialect).append(m_driver).toHashCode();
        }

        @Override
        public String toString() {
            return m_type.getId() + " / " + m_dialect + " / " + getDriver();
        }

        private ID(final DBType type, final String dialect, final String driver) {
            m_type = Objects.requireNonNull(type, "database type");
            m_dialect = Objects.requireNonNull(dialect, "driver");
            m_driver = Objects.requireNonNull(driver, "driver");
        }

    }

}
