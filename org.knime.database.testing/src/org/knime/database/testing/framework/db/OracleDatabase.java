package org.knime.database.testing.framework.db;

import static org.knime.database.driver.URLTemplate.NAME_SERVICE;
import static org.knime.database.driver.URLTemplate.NAME_SID;
import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.HOST;
import static org.knime.database.testing.framework.DBProperties.PASSWORD;
import static org.knime.database.testing.framework.DBProperties.PORT;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;
import static org.knime.database.testing.framework.DBProperties.USER;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.OracleDBValidator;

/**
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public final class OracleDatabase extends AbstractDatabase<OracleDBValidator> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(OracleDatabase.class);

    private static final DBProperties PROPERTIES = new DBProperties(Oracle.DB_TYPE);

    // Register Oracle driver
    static {
        if (Boolean.valueOf(PROPERTIES.get(DBProperties.ENABLE))) {
            final String[] driverFiles = {PROPERTIES.get(DBProperties.DRIVER_PATH)};
            final OracleDriverLocator driverLocator = new OracleDriverLocator(driverFiles);
            LOGGER.info("Registering " + driverLocator.getDriverName() + ": " + driverLocator.toString());
            DBDriverRegistry.getInstance().register(Collections.singleton(driverLocator));
        }
    }

    public static OracleBuilder builder() {
        return new OracleBuilder();
    }

    private OracleDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, OracleDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(PROPERTIES.get(SCRIPT_RESET_DB));
        }
    }

    public static final class OracleBuilder extends AbstractRemoteBuilder<OracleBuilder, OracleDatabase> {

        private static final String DB_URL_PREFIX = "jdbc:oracle:thin:@";

        private String m_sid = PROPERTIES.get(DATABASE);

        @SuppressWarnings("boxing")
        private OracleBuilder() {
            super(Oracle.DB_TYPE, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD), PROPERTIES.get(HOST),
                Integer.parseInt(PROPERTIES.get(PORT)));
        }

        public OracleBuilder withSID(final String sid) {
            Objects.requireNonNull(sid);
            m_sid = sid;
            return this;
        }

        @Override
        public OracleDatabase build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(getDbType());
            final String url = DB_URL_PREFIX + getHost() + ":" + getPort() + "/" + m_sid;
            return new OracleDatabase(
                new DatabaseVO(getDbType(), driver, url, getJdbcProperties(), getInitialScript()));
        }
    }

    public static class OracleDriverLocator extends AbstractDriverLocator {
        /**
         * Attribute that contains the query for validating that a connection is usable.
         */
        public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

        private static final AttributeCollection ATTRIBUTES;

        static {
            final AttributeCollection.Builder builder =
                AttributeCollection.builder(DBConnectionManager.getAttributes());
            ATTRIBUTE_VALIDATION_QUERY = builder.add(Accessibility.EDITABLE,
                DBConnectionManager.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0 FROM dual");
            ATTRIBUTES = builder.build();
        }

        private final String[] m_driverFiles;

        /**
         * Constructs a {@link OracleDriverLocator}
         */
        public OracleDriverLocator(final String[] driverFiles) {
            super(ATTRIBUTES);
            m_driverFiles = driverFiles;
        }

        @Override
        public DBType getDBType() {
            return Oracle.DB_TYPE;
        }

        @Override
        public String getDriverName() {
            return "Oracle ojdbc7 driver";
        }

        @Override
        public String[] getDriverFiles() {
            return m_driverFiles;
        }

        @Override
        public String getDriverClassName() {
            return "oracle.jdbc.driver.OracleDriver";
        }

        @Override
        public URLTemplates getURLTemplates() {
            return new URLTemplates(new URLTemplate(NAME_SID, "jdbc:oracle:thin:@<host>:1521:<SID>"),
                new URLTemplate(NAME_SERVICE, "jdbc:oracle:thin:@//<host>:1521/<service_name>"));
        }

        @Override
        public String toString() {
            return "OracleDriverLocator [getDBType()=" + getDBType() + ", getDriverName()=" + getDriverName()
                + ", getDriverFiles()=" + Arrays.toString(getDriverFiles()) + ", getDriverClassName()="
                + getDriverClassName() + "]";
        }
    }

}
