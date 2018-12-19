package org.knime.database.testing.framework.db;

import static org.knime.database.driver.URLTemplate.NAME_SERVICE;
import static org.knime.database.driver.URLTemplate.NAME_SID;
import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.oracle.dialect.OracleDBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.OracleDBValidator;

/**
 * Oracle database wrapper class.
 *
 * @author Viktor Buria
 */
public final class OracleDatabase extends AbstractDatabase<OracleDBValidator> {

    private static final DBType DB_TYPE = Oracle.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(Oracle.DB_TYPE).getDriverDefinition().getId();

    /**
     * Creates an Oracle database builder object.
     * 
     * @return the {@link OracleBuilder} object
     */
    public static OracleBuilder builder() {
        return builder(OracleDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    /**
     * Creates an Oracle database builder object with predefined dialect and driver.
     * 
     * @param dialect the database dialect
     * @param driver the database driver ID
     * @return the {@link OracleBuilder} object
     */
    public static OracleBuilder builder(final String dialect, final String driver) {
        return new OracleBuilder(dialect, driver);
    }

    private OracleDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, OracleDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(DBProperties.get(SCRIPT_RESET_DB, getId()));
        }
    }

    /**
     * Builder for the Oracle database object.
     * 
     * @author Viktor Buria
     */
    public static final class OracleBuilder
        extends AbstractRemoteBuilder<OracleBuilder, OracleDatabase, OracleDBValidator> {

        private String m_sid;

        private OracleBuilder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);

            withSID(DBProperties.get(DATABASE, getId()));
        }

        /**
         * Sets an Oracle SID.
         * 
         * @param sid the Oracle SID value
         * @return self
         */
        public OracleBuilder withSID(final String sid) {
            m_sid = Objects.requireNonNull(sid, "sid");
            return this;
        }

        @Override
        public OracleDatabase build() throws SQLException {
            final String url = "jdbc:oracle:thin:@" + getHost() + ":" + getPort() + "/" + m_sid;
            return new OracleDatabase(new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties()));
        }
    }

    /**
     * Driver locator for the Oracle database.
     * 
     * @author Viktor Buria
     */
    @SuppressWarnings("static-access")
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
         * Constructs a {@link OracleDriverLocator} object.
         * 
         * @param driverFiles an arrays of the driver file paths
         */
        public OracleDriverLocator(final String[] driverFiles) {
            super(ATTRIBUTES);
            m_driverFiles = Objects.requireNonNull(driverFiles, "driverFiles");
        }

        @Override
        public DBType getDBType() {
            return Oracle.DB_TYPE;
        }

        @Override
        public String getDriverId() {
            return "Oracle ojdbc7";
        }

        @Override
        public String getDriverName() {
            return "Oracle ojdbc7";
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
            return "OracleDriverLocator [dbType=" + getDBType() + ", driverId=" + getDriverId() + ", driverName="
                + getDriverName() + ", driverFiles=" + Arrays.toString(getDriverFiles()) + ", driverClassName="
                + getDriverClassName() + "]";
        }
    }

}
