package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.PASSWORD;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;
import static org.knime.database.testing.framework.DBProperties.USER;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.knime.database.api.DBType;
import org.knime.database.api.agent.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public final class H2Database extends AbstractDatabase<DefaultDBValidator> {

    private static final DBProperties PROPERTIES = new DBProperties(DBType.H2);

    public static H2Builder builder() {
        return new H2Builder();
    }

    private H2Database(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, connection -> new DefaultDBValidator(connection));
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (final Statement statement = connection.createStatement()) {
            statement.execute(PROPERTIES.get(SCRIPT_RESET_DB));
        }
    }

    public static enum Mode {
            REGULAR, DB2, Derby, HSQLDB, MSSQLServer, MySQL, Oracle, PostgreSQL;
    }

    public static final class H2Builder extends AbstractBuilder<H2Builder, H2Database> {

        private static final String DB_URL_PREFIX = "jdbc:h2:mem:";

        private static final String PROP_INIT_SQL = "INIT";

        private static final String PROP_MODE = "MODE";

        private String m_schema = PROPERTIES.get(DATABASE);

        protected final Map<String, String> m_properties = new LinkedHashMap<>();

        private H2Builder() {
            super(DBType.H2, PROPERTIES.get(USER), PROPERTIES.get(PASSWORD));
        }

        @Override
        public H2Builder withInitialScript(final String script) {
            Objects.requireNonNull(script);
            return withProperty(PROP_INIT_SQL, script);
        }

        public H2Builder withInitialScriptFromFile(final String absolutePath) {
            Objects.requireNonNull(absolutePath);
            return withProperty(PROP_INIT_SQL, String.format("RUNSCRIPT FROM '%s';", escapeSpecialChars(absolutePath)));
        }

        private String escapeSpecialChars(final String absolutePath) {
            return absolutePath.replaceAll("\\", "/");
        }

        public H2Builder withSchema(final String schema) {
            Objects.requireNonNull(schema);
            m_schema = schema;
            return this;
        }

        public H2Builder withMode(final Mode mode) {
            Objects.requireNonNull(mode);
            return withProperty(PROP_MODE, mode.name());
        }

        public H2Builder withProperty(final String key, final String value) {
            Objects.requireNonNull(key);
            Objects.requireNonNull(value);
            m_properties.put(key, value);
            return this;
        }

        @Override
        public H2Database build() throws SQLException {
            final DBDriverWrapper driver = DRIVER_REGISTRY.getLatestDriver(m_dbType);
            final String url = DB_URL_PREFIX + m_schema;
            final String initialUrl = createInitialUrl(m_schema, m_properties);
            return new H2Database(new DatabaseVO(m_dbType, driver, url, m_jdbcProperties, m_initialScript).withInitialUrl(initialUrl));
        }

        private String createInitialUrl(final String name, final Map<String, String> properties) {
            Objects.requireNonNull(name);
            return new StringBuilder(DB_URL_PREFIX).append(name).append(createInitialUrlParameterString(properties)).toString();
        }

        private String createInitialUrlParameterString(final Map<String, String> properties) {
            Objects.requireNonNull(properties);
            final StringBuilder paramsBuilder = new StringBuilder();
            for (final Map.Entry<String, String> property : properties.entrySet()) {
                if (property.getValue() != null) {
                    paramsBuilder.append(';').append(property.getKey()).append('=').append(normalizeString(property.getValue()));
                }
            }
            return paramsBuilder.toString();
        }

        private String normalizeString(final String input) {
            return input == null ? null : input.replaceAll("\n", "").replaceAll(";", "\\\\;").trim();
        }

    }

}
