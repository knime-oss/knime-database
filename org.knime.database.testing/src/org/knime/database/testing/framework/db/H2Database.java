package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.h2.dialect.H2DBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 * H2 database wrapper class.
 *
 * @author Viktor Buria
 */
public final class H2Database extends AbstractDatabase<DefaultDBValidator> {

    private static final DBType DB_TYPE = H2.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    /**
     * Creates a H2 database builder object.
     * 
     * @return the {@link H2Builder} object
     */
    public static H2Builder builder() {
        return builder(H2DBSQLDialect.ID, DEFAULT_DRIVER);
    }

    /**
     * Creates a H2 database builder object with predefined dialect and driver.
     * 
     * @param dialect the database dialect
     * @param driver the database driver ID
     * @return the {@link H2Builder} object
     */
    public static H2Builder builder(final String dialect, final String driver) {
        return new H2Builder(dialect, driver);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(DBProperties.get(SCRIPT_RESET_DB, getId()));
        }
    }

    private H2Database(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DefaultDBValidator::new);
    }

    /**
     * Builder for the H2 database object.
     * 
     * @author Viktor Buria
     */
    public static final class H2Builder extends AbstractBuilder<H2Builder, H2Database, DefaultDBValidator> {

        @Deprecated
        private static final String PROP_INIT_SQL = "INIT";

        @Deprecated
        private static String normalizeString(final String input) {
            return input == null ? null : input.replaceAll("\n", "").replaceAll(";", "\\\\;").trim();
        }

        private String m_schema;

        @Deprecated
        private final Map<String, String> m_properties = new LinkedHashMap<>();

        /**
         * Sets a path to the initial SQL script for a database under test.
         * 
         * @param script the initial SQL script
         * @return self
         */
        @Deprecated
        public H2Builder withInitialScript(final String script) {
            Objects.requireNonNull(script);
            return withProperty(PROP_INIT_SQL, script);
        }

        /**
         * Sets database schema to use.
         * 
         * @param schema the database schema name
         * @return self
         */
        public H2Builder withSchema(final String schema) {
            m_schema = Objects.requireNonNull(schema, "schema");
            return this;
        }

        @SuppressWarnings("deprecation")
        @Override
        public H2Database build() throws SQLException {
            final String url = createUrl();
            final String initialUrl = createInitialUrl();

            return new H2Database(new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties())
                .withInitialUrl(initialUrl));
        }

        private H2Builder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);

            withSchema(DBProperties.get(DATABASE, getId()));
        }

        @Deprecated
        private H2Builder withProperty(final String key, final String value) {
            m_properties.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
            return this;
        }

        private String createUrl() {
            return "jdbc:h2:mem:" + m_schema;
        }

        @Deprecated
        private String createInitialUrl() {
            return createUrl() + createInitialUrlParameterString();
        }

        @Deprecated
        private String createInitialUrlParameterString() {
            Objects.requireNonNull(m_properties);
            final StringBuilder paramsBuilder = new StringBuilder();
            for (final Map.Entry<String, String> property : m_properties.entrySet()) {
                if (property.getValue() != null) {
                    paramsBuilder.append(';').append(property.getKey()).append('=')
                        .append(normalizeString(property.getValue()));
                }
            }
            return paramsBuilder.toString();
        }

    }

}
