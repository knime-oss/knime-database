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

    private static final String DEFAULT_DIALECT = H2DBSQLDialect.ID;

    private static final String DEFAULT_DRIVER =
            DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(getDBProperties().get(SCRIPT_RESET_DB, getId()));
        }
    }

    private H2Database(final DatabaseVO databaseVO, final DBProperties properties) throws SQLException {
        super(databaseVO, DefaultDBValidator::new, properties);
    }

    /**
     * Returns the H2Builder.
     * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
     */
    public static final class H2BuilderFactory extends AbstractDatabaseBuilderFactory {

        /**
         * Constructor used in extension point registry.
         */
        public H2BuilderFactory() {
            super(DB_TYPE, DEFAULT_DIALECT, DEFAULT_DRIVER);
        }

        @Override
        public H2Builder get() {
            return new H2Builder(getDialect(), getDriverID());
        }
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

        private H2Builder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);
        }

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

        @Override
        public H2Builder withDBProperties(final DBProperties properties) {
            super.withDBProperties(properties);
            withSchema(properties.get(DBProperties.DATABASE, getId()));
            return this;
        }

        @SuppressWarnings("deprecation")
        @Override
        public H2Database build() throws SQLException {
            final String url = createUrl();
            final String initialUrl = createInitialUrl();

            return new H2Database(new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties())
                .withInitialUrl(initialUrl), getDBProperties());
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
