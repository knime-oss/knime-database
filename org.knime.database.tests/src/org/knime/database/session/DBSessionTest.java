/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */
package org.knime.database.session;

import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeThat;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY;
import static org.knime.database.testing.framework.DBSessionTestHelper.createDBSession;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.util.DerivableProperties.ValueType.LITERAL;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.apache.commons.lang3.StringUtils;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.database.DBComponentNotFoundException;
import org.knime.database.DBType;
import org.knime.database.TestResources;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.extension.db2.Db2;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.Database;
import org.knime.database.util.DerivableProperties;

/**
 * Database session tests.
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class DBSessionTest extends AbstractParametrizedDBTest {
    private static final String PASSWORD = "password";

    private static final String USER = "user";

    private interface NotAnAgentInterface {
        // Only for testing.
    }

    @Rule
    public final ExpectedException m_expectedException = ExpectedException.none();

    public DBSessionTest(final String testName, final Database<?> database) {
        super(testName, database);
    }

    @Test
    public void canCreateDBSession() throws Exception {
        final Database<?> database = getDatabase();
        try (CloseableDBSession session = createDBSession(database, EXECUTION_MONITOR)) {
            assertSessionProperties(session, database);
        }
    }

    @Test
    public void canCreateDBSessionWithUrlConnectionProperties() throws Exception {
        final Database<?> database = getDatabase();
        final DBType databaseType = getType();
        assumeThat(databaseType, is(not(equalTo(Oracle.DB_TYPE))));
        final Map<String, Serializable> attributeValues = new HashMap<>();
        attributeValues.put(ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL.getId(), String.valueOf(true));
        final DerivableProperties jdbcProperties = new DerivableProperties();
        jdbcProperties.setDerivableProperty("testKey", LITERAL, "testValue");
        jdbcProperties.setDerivableProperty("test_key", LITERAL, "test_value");
        attributeValues.put(ATTRIBUTE_JDBC_PROPERTIES.getId(), jdbcProperties);
        final String initialSeparator;
        final String entrySeparator;
        final String lastEntrySuffix;
        if (Db2.DB_TYPE.equals(databaseType)) {
            initialSeparator = ":";
            attributeValues.put(ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR.getId(), initialSeparator);
            entrySeparator = ";";
            attributeValues.put(ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR.getId(), entrySeparator);
            lastEntrySuffix = entrySeparator;
            attributeValues.put(ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX.getId(), lastEntrySuffix);
        } else if (MSAccess.DB_TYPE.equals(databaseType) || MSSQLServer.DB_TYPE.equals(databaseType)) {
            initialSeparator = ";";
            attributeValues.put(ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR.getId(), initialSeparator);
            entrySeparator = initialSeparator;
            attributeValues.put(ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR.getId(), entrySeparator);
            lastEntrySuffix = ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX.getDefaultValue();
        } else if (SQLite.DB_TYPE.equals(databaseType)) {
            entrySeparator = ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR.getDefaultValue();
            initialSeparator = entrySeparator;
            attributeValues.put(ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR.getId(), initialSeparator);
            lastEntrySuffix = ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX.getDefaultValue();
        } else if (TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId())) {
            //is set to & in the SnowflakeDriverLocator class since it already appends parameters
            //e.g. the warehouse to use
            initialSeparator = "&";
            entrySeparator = ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR.getDefaultValue();
            lastEntrySuffix = ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX.getDefaultValue();
        } else {
            initialSeparator = ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR.getDefaultValue();
            entrySeparator = ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR.getDefaultValue();
            lastEntrySuffix = ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX.getDefaultValue();
        }
        try (CloseableDBSession session = createDBSession(database, attributeValues, EXECUTION_MONITOR)) {
            assertSessionProperties(session, database,
                // First possible entry order
                initialSeparator + "testKey=testValue" + entrySeparator + "test_key=test_value" + lastEntrySuffix,
                // Second possible entry order
                initialSeparator + "test_key=test_value" + entrySeparator + "testKey=testValue" + lastEntrySuffix);
        }
    }

    @Test
    public void shouldThrowIllegalArgumentException_whenAskedForAgentClass() throws Exception {
        try (CloseableDBSession session = createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            // expect
            m_expectedException.expect(IllegalArgumentException.class);
            m_expectedException
                .expectMessage(is("type is not an interface: org.knime.database.agent.reader.impl.DefaultDBReader"));
            // when
            session.getAgent(DefaultDBReader.class);
        }
    }

    @Test
    public void shouldThrowNotFoundException_whenAskedForNonRegisteredAgentInterface() throws Exception {
        try (CloseableDBSession session = createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            // expect
            m_expectedException.expect(DBComponentNotFoundException.class);
            m_expectedException.expectMessage(is("No agent factory is registered for " + getType()
                + " and interface org.knime.database.session.DBSessionTest$NotAnAgentInterface."));
            // when
            session.getAgent(NotAnAgentInterface.class);
        }
    }

    @Test
    public void shouldThrowNPE_whenAskedForNullAgent() throws Exception {
        try (CloseableDBSession session = createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            // expect
            m_expectedException.expect(NullPointerException.class);
            m_expectedException.expectMessage(is("type"));
            // when
            session.getAgent(null);
        }
    }

    private void assertSessionProperties(final DBSession session, final Database<?> database,
        final String... expectedUrlSuffixes) throws Exception {
        // DBSessionInformation
        final DBSessionInformation sessionInformation = session.getSessionInformation();

        final DBSessionID id = sessionInformation.getID();
        assertThat(id.getID(), not(isEmptyOrNullString()));

        final DBType type = sessionInformation.getDBType();
        assertThat(type, is(getType()));

        final DBDriverDefinition driverDefinition = sessionInformation.getDriverDefinition();
        assertThat(driverDefinition, is(database.getDriver().getDriverDefinition()));

        final DBConnectionController connectionController = sessionInformation.getConnectionController();
        assertThat(connectionController, notNullValue());
        assertThat(connectionController, is(instanceOf(UserDBConnectionController.class)));
        final UserDBConnectionController userConnectionController = (UserDBConnectionController)connectionController;
        assertThat(userConnectionController.getJdbcUrl(), is(database.getUrl()));
        if (expectedUrlSuffixes != null && expectedUrlSuffixes.length > 0) {
            final String connectionUrl = userConnectionController.getConnectionJdbcUrl();
            assertThat(connectionUrl, is(notNullValue()));
            final String databaseUrl = database.getUrl();
            assertTrue(connectionUrl.length() > databaseUrl.length() && connectionUrl.startsWith(databaseUrl));
            boolean suffixMatches = false;
            for (final String expectedUrlSuffix : expectedUrlSuffixes) {
                if (connectionUrl.endsWith(expectedUrlSuffix)) {
                    suffixMatches = true;
                    break;
                }
            }
            assertTrue(suffixMatches);
        } else {
            assertThat(userConnectionController.getConnectionJdbcUrl(), is(database.getUrl()));
        }
        final Properties connectionProperties = userConnectionController.getConnectionJdbcProperties();
        assertThat(connectionProperties, is(notNullValue()));
        final String user = database.getUser();
        final String password = database.getPassword();
        // Connection properties are available.
        assertThat(connectionProperties.getProperty(USER), is(user));
        assertThat(connectionProperties.getProperty(PASSWORD), is(password));
        // Connection property values are available through map methods as well.
        assertThat(connectionProperties.get(USER), is(user));
        assertThat(connectionProperties.get(PASSWORD), is(password));

        final AttributeValueRepository attributeValues = session.getAttributeValues();
        assertThat(attributeValues, notNullValue());

        // DBConnectionManager

        try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR)) {
            assertThat(connection, notNullValue());
            assertThat(connection.getMetaData().getDatabaseProductName(), is(getValidator().getDatabaseProductName()));
            final String validationQuery = attributeValues.get(ATTRIBUTE_VALIDATION_QUERY);
            if (!StringUtils.isBlank(validationQuery)) {
                try (Statement statement = connection.createStatement()) {
                    assertTrue(statement.execute(validationQuery));
                }
            } else {
                assertTrue(connection.isValid(0));
            }
        }

        // DBAgent

        final DBReader reader = session.getAgent(DBReader.class);
        assertThat(reader, notNullValue());

        final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
        assertThat(metadataReader, notNullValue());

        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
        assertThat(structureManipulator, notNullValue());

        final DBWriter writer = session.getAgent(DBWriter.class);
        assertThat(writer, notNullValue());

        assertThat(session.getDialect(), notNullValue());
    }
}
