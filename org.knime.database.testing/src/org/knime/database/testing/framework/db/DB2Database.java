package org.knime.database.testing.framework.db;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;
import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.HOST;
import static org.knime.database.testing.framework.DBProperties.PASSWORD;
import static org.knime.database.testing.framework.DBProperties.PORT;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;
import static org.knime.database.testing.framework.DBProperties.USER;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Objects;
import java.util.Properties;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.DBDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;
import org.knime.database.driver.impl.DefaultDBDriverRegistry;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DB2Validator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings({"javadoc", "boxing"})
public final class DB2Database extends AbstractDatabase<DB2Validator> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DB2Database.class);

    private static final DBProperties PROPERTIES = new DBProperties(DBType.IBM_DB2);

    private static final DBDriverRegistry DRIVER_REGISTRY = DefaultDBDriverRegistry.getInstance();
    // Register IBM Db2 driver
    static {
        if (Boolean.valueOf(PROPERTIES.get(DBProperties.ENABLE))) {
            final String[] driverFiles = {PROPERTIES.get(DBProperties.DRIVER_PATH)};
            final DB2DriverLocator driverLocator = new DB2DriverLocator(driverFiles);
            LOGGER.info("Registering " + driverLocator.getDriverName() + ": " + driverLocator.toString());

            DRIVER_REGISTRY.registerDriver(driverLocator);
        }
    }

    public static DB2Builder builder() {
        return new DB2Builder();
    }

    private DB2Database(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, connection -> new DB2Validator(connection));
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (final Statement statement = connection.createStatement();
                final ResultSet rs = statement.executeQuery(String.format(PROPERTIES.get(SCRIPT_RESET_DB), getUser()));
                final Statement cleanStatement = connection.createStatement()) {
            while (rs.next()) {
                cleanStatement.execute(rs.getString(1));
            }
        }
    }

    public static final class DB2Builder extends AbstractRemoteBuilder<DB2Builder, DB2Database> {

        private static final String DB_URL_PREFIX = "jdbc:db2://";

        private String m_database = PROPERTIES.get(DATABASE);

        private DB2Builder() {
            super(DBType.IBM_DB2, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST), Integer.parseInt(PROPERTIES.get(PORT)));
        }

        public DB2Builder withDatabase(final String database) {
            Objects.requireNonNull(database);
            m_database = database;
            return this;
        }

        @Override
        public DB2Database build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
            final String url = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_database;
            return new DB2Database(new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_initialScript));
        }

    }

    private static class DB2DriverLocator implements DBDriverLocator {

        private final String[] m_driverFiles;

        private final KNIMEDBProperties m_knimedbProperties;

        private final JdbcProperties m_jdbcProperties;

        public DB2DriverLocator(final String[] driverFiles) {
            m_driverFiles = driverFiles;
            m_knimedbProperties = KNIMEDBProperties.IBM_DB2_DEFAULT_PROPERTIES;

            final Properties jdbcProperties = new Properties();
            jdbcProperties.put("retrieveMessagesFromServerOnGetMessage", "true");
            m_jdbcProperties = new JdbcProperties(jdbcProperties);
        }

        @Override
        public DBType getDBType() {
            return DBType.IBM_DB2;
        }

        @Override
        public KNIMEDBProperties getKNIMEDBProperties() {
            return m_knimedbProperties;
        }

        @Override
        public JdbcProperties getJdbcProperties() {
            return m_jdbcProperties;
        }

        @Override
        public String getDriverName() {
            return "IBM Db2 driver";
        }

        @Override
        public String[] getDriverFiles() {
            return m_driverFiles;
        }

        @Override
        public String getDriverClassName() {
            return "com.ibm.db2.jcc.DB2Driver";
        }

        @Override
        public URLTemplates getURLTemplates() {
            return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:db2://<host>:50000/<database_name>"));
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String toString() {
            return "DB2DriverLocator [getDBType()=" + getDBType() + ", getDriverName()=" + getDriverName() + ", getDriverFiles()="
                + Arrays.toString(getDriverFiles()) + ", getDriverClassName()=" + getDriverClassName() + "]";
        }

    }

}
