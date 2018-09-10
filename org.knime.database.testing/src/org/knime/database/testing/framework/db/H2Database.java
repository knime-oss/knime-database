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
@SuppressWarnings("javadoc")
public final class H2Database extends AbstractDatabase<DefaultDBValidator> {

    private static final DBType DB_TYPE = H2.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    public static H2Builder builder() {
        return builder(H2DBSQLDialect.ID, DEFAULT_DRIVER);
    }

    public static H2Builder builder(final String dialect, final String driver) {
        return new H2Builder(dialect, driver);
    }

    private H2Database(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, DefaultDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(DBProperties.get(SCRIPT_RESET_DB, getId()));
        }
    }

    public static final class H2Builder extends AbstractBuilder<H2Builder, H2Database> {

        private static final String DB_URL_PREFIX = "jdbc:h2:mem:";

        private static final String PROP_INIT_SQL = "INIT";

        private static String escapeSpecialChars(final String absolutePath) {
            return absolutePath.replace("\\", "/");
        }

        private static String normalizeString(final String input) {
            return input == null ? null : input.replaceAll("\n", "").replaceAll(";", "\\\\;").trim();
        }

        private static String createInitialUrl(final String name, final Map<String, String> properties) {
            Objects.requireNonNull(name);
            return DB_URL_PREFIX + name + createInitialUrlParameterString(properties);
        }

        private static String createInitialUrlParameterString(final Map<String, String> properties) {
            Objects.requireNonNull(properties);
            final StringBuilder paramsBuilder = new StringBuilder();
            for (final Map.Entry<String, String> property : properties.entrySet()) {
                if (property.getValue() != null) {
                    paramsBuilder.append(';').append(property.getKey()).append('=')
                        .append(normalizeString(property.getValue()));
                }
            }
            return paramsBuilder.toString();
        }

        private String m_schema;

        private final Map<String, String> m_properties = new LinkedHashMap<>();

        private H2Builder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);

            withSchema(DBProperties.get(DATABASE, getId()));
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

        public H2Builder withSchema(final String schema) {
            m_schema = Objects.requireNonNull(schema, "schema");
            return this;
        }

        public H2Builder withProperty(final String key, final String value) {
            Objects.requireNonNull(key);
            Objects.requireNonNull(value);
            m_properties.put(key, value);
            return this;
        }

        @Override
        public H2Database build() throws SQLException {

            final String url = DB_URL_PREFIX + m_schema;

            final String initialUrl = createInitialUrl(m_schema, m_properties);

            return new H2Database(
                new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties(), getInitialScript())
                    .withInitialUrl(initialUrl));
        }

    }

}
