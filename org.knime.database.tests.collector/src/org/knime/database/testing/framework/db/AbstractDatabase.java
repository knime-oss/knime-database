/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 */

package org.knime.database.testing.framework.db;

import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.database.DBType;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.validator.DBValidator;
import org.knime.database.testing.framework.validator.DBValidator.DBValidatorSupplier;

/**
 * Abstract database object implementation.
 *
 * @param <V> the type of the {@link DBValidator}
 *
 * @author Viktor Buria
 */
public abstract class AbstractDatabase<V extends DBValidator> implements Database<V> {

//    private static final JDBCLogger JDBC_LOGGER = new JDBCLogger(new JDBCLoggerConfig(true));

    private static Properties cloneProperties(final Properties properties) {
        final Properties clonedProperties = new Properties();
        clonedProperties.putAll(properties);
        return clonedProperties;
    }

    private static Connection createConnection(final DBDriverWrapper driver, final String url,
        final Properties jdbcProperties) throws SQLException {
        final Connection connection = driver.getDriver().connect(url, jdbcProperties);
        if (connection == null) {
            throw new IllegalStateException("Could not create connection to test database with URL: "
                + url + " properties: " + jdbcProperties + " and driver: " + driver.getDriverDefinition());
        }
        return connection;

    }

    private static String getJanitorConnectionUrl(final DatabaseVO databaseVO) {
        return databaseVO.getInitialUrl() == null ? databaseVO.getUrl() : databaseVO.getInitialUrl();
    }

    private final Database.ID m_id;

    private final DBType m_type;

    private final String m_dialect;

    private final DBDriverWrapper m_driver;

    private final String m_url;

    private final Properties m_jdbcProperties;

    private final Connection m_janitorConnection;

    private final V m_dbValidator;

    private final List<Connection> m_openConnections = new ArrayList<>();

    private boolean m_disposed = false;

    private final DBConnectionController m_connectionController;

    private DBProperties m_properties;

    /**
     * Constructs a {@link AbstractDatabase} object.
     *
     * @param databaseVO the value object for database parameters
     * @param dbValidatorSupplier a supplier for the {@link DBValidator} object
     * @param properties {@link DBProperties}
     * @throws SQLException if a database throw an exception
     */
    protected AbstractDatabase(final DatabaseVO databaseVO, final DBValidatorSupplier<V> dbValidatorSupplier,
        final DBProperties properties)
        throws SQLException {
        m_properties = properties;
        m_type = databaseVO.getType();
        m_dialect = databaseVO.getDialect();
        m_driver = databaseVO.getDriver();
        m_id = Database.id(m_type, m_dialect, m_driver.getDriverDefinition().getId());
        m_url = databaseVO.getUrl();
        m_jdbcProperties = cloneProperties(databaseVO.getJdbcProperties());
        m_janitorConnection = createConnection(m_driver, getJanitorConnectionUrl(databaseVO), m_jdbcProperties);
        m_dbValidator = dbValidatorSupplier.createValidator(m_janitorConnection);
        m_connectionController =
            new UserDBConnectionController(m_url, AuthenticationType.USER_PWD, getUrl(), getPassword(), null, null);
    }

    /**
     * Removed all tables and views from a database schema under test.
     *
     * @param connection the {@link Connection} object
     * @throws SQLException if a database throw an exception
     */
    protected abstract void cleanDatabase(Connection connection) throws SQLException;

    //    private static final JDBCLogger JDBC_LOGGER = new JDBCLogger(new JDBCLoggerConfig(true));

    /**
     * Gets the {@link DBProperties}.
     *
     * @return the {@link DBProperties} to use
     */
    public DBProperties getDBProperties() {
        return m_properties;
    }

    @Override
    public Database.ID getId() {
        return m_id;
    }

    @Override
    public DBType getType() {
        return m_type;
    }

    @Override
    public String getDialect() {
        return m_dialect;
    }

    @Override
    public DBDriverWrapper getDriver() {
        return m_driver;
    }

    @Override
    public String getUrl() {
        return m_url;
    }

    @Override
    public String getUser() {
        return m_jdbcProperties.getProperty(JDBC_PROPERTY_USER);
    }

    @Override
    public String getPassword() {
        return m_jdbcProperties.getProperty(JDBC_PROPERTY_PASSWORD);
    }

    @Override
    public V getValidator() {
        return m_dbValidator;
    }

    @Override
    public ConnectionProvider connectionProvider() throws SQLException {
        return monitor -> connect();
    }

    @Override
    public synchronized TransactionManagingConnection connect() throws SQLException {
        checkDisposed();
//        final Connection connection = new LoggedConnection(createConnection(m_driver, m_url, m_jdbcProperties),
//            m_connectionController.getConnectionDescription(), JDBC_LOGGER);
        final Connection connection = createConnection(m_driver, m_url, m_jdbcProperties);
        m_openConnections.add(connection);
        try {
            return new LocalTestTransactionManagingConnectionWrapper(connection,
                AttributeValueRepository.builder().withAttributeCollection(m_driver.getAttributes()).build());
        } catch (final Throwable throwable) {
            try (Connection connectionToClose = connection) {
                throw throwable;
            }
        }
    }

    @Override
    public synchronized void reset() throws SQLException {
        checkDisposed();
        cleanDatabase(m_janitorConnection);
        closeConnections();
    }

    @Override
    public synchronized void dispose() throws SQLException {
        reset();
        m_janitorConnection.close();
        m_disposed = true;
    }

    @Override
    public String toString() {
        return m_id.toString();
    }

    private void checkDisposed() {
        if (m_disposed) {
            throw new IllegalStateException("Database has been disposed allready");
        }
    }

    private void closeConnections() throws SQLException {
        for (final Connection connection : m_openConnections) {
            if (!connection.isClosed()) {
                connection.close();
            }
        }
        m_openConnections.clear();
    }

    /**
     * Value Object for database parameters.
     *
     * @author Viktor Buria
     */
    protected static class DatabaseVO {

        private final DBType m_type;

        private final String m_dialect;

        private final DBDriverWrapper m_driver;

        private final String m_url;

        private final Properties m_jdbcProperties;

        private String m_initialUrl;

        /**
         * Constructs a {@link DatabaseVO} object.
         *
         * @param type the {@link DBType}
         * @param dialect the {@link DBSQLDialect} ID
         * @param driver the {@link DBDriverWrapper} object
         * @param url the connection URL to database
         * @param jdbcProperties the databse driver JDBC properties
         */
        public DatabaseVO(final DBType type, final String dialect, final DBDriverWrapper driver, final String url,
            final Properties jdbcProperties) {
            m_type = Objects.requireNonNull(type, "database type");
            m_dialect = Objects.requireNonNull(dialect, "dialect");
            m_driver = Objects.requireNonNull(driver, "driver");
            m_url = Objects.requireNonNull(url, "url");
            m_jdbcProperties = Objects.requireNonNull(jdbcProperties, "jdbcProperties");
        }

        /**
         * Gets a database type.
         *
         * @return the {@link DBType} object.
         */
        public DBType getType() {
            return m_type;
        }

        /**
         * Gets a database dialect ID.
         *
         * @return the database {@link DBSQLDialect} id
         */
        public String getDialect() {
            return m_dialect;
        }

        /**
         * Gets a database driver.
         *
         * @return the {@link DBDriverWrapper} object.
         */
        public DBDriverWrapper getDriver() {
            return m_driver;
        }

        /**
         * Gets a database URL.
         *
         * @return the database {@link URL} object
         */
        public String getUrl() {
            return m_url;
        }

        /**
         * Gets a database JDBC properties.
         *
         * @return the JDBC {@link Properties}
         */
        public Properties getJdbcProperties() {
            return m_jdbcProperties;
        }

        /**
         * Sets an enriched database connection URL to use it for the first connection to database. In-memory databases
         * can be configured during a start-up by specialized connection parameters from the initial URL.
         *
         * @param initialUrl the database connection URL
         * @return the {@link DatabaseVO} object
         */
        @Deprecated
        public DatabaseVO withInitialUrl(final String initialUrl) {
            m_initialUrl = initialUrl;
            return this;
        }

        /**
         * Gets an enriched database connection URL for the first connection to database.
         *
         * @return the database connection URL for a first connection and initialization
         */
        public String getInitialUrl() {
            return m_initialUrl;
        }

    }

}
