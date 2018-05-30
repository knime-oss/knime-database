package org.knime.database.session;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;

import java.sql.Connection;
import java.sql.Statement;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.database.DBComponentNotFoundException;
import org.knime.database.DBType;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 * Database session tests.
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class DBSessionTest extends AbstractParametrizedDBTest {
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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(database)) {

            // DBSessionInformation

            final DBSessionInformation sessionInformation = session.getSessionInformation();

            final DBSessionID id = sessionInformation.getID();
            assertThat(id.getID(), not(isEmptyOrNullString()));

            final DBType type = sessionInformation.getDBType();
            assertThat(type, is(getType()));

            final DBDriverDefinition driverDefinition = sessionInformation.getDriverDefinition();
            assertThat(driverDefinition, is(database.getDriver().getDriverDefinition()));

            final DBConnectionParameters connectionParameters = sessionInformation.getConnectionParameters();
            assertThat(connectionParameters, notNullValue());
            assertThat(connectionParameters.getJdbcUrl(), is(database.getUrl()));
            assertThat(connectionParameters.getUserName(), is(database.getUser()));
            assertThat(connectionParameters.getPassword(), is(database.getPassword()));

            final AttributeValueRepository attributeValues = session.getAttributeValues();
            assertThat(attributeValues, notNullValue());

            // DBConnectionManager

            try (Connection connection = session.getConnectionProvider().getConnection(null)) {
                assertThat(connection, notNullValue());
                assertThat(connection.getMetaData().getDatabaseProductName(),
                    is(getValidator().getDatabaseProductName()));
                try (Statement statement = connection.createStatement()) {
                    assertThat(statement.execute(attributeValues.get(DBConnectionManager.ATTRIBUTE_VALIDATION_QUERY)),
                        is(Boolean.TRUE));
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

    @Test
    public void shouldThrowIllegalArgumentException_whenAskedForClass() throws Exception {
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {
            // expect
            m_expectedException.expect(IllegalArgumentException.class);
            m_expectedException
                .expectMessage(is("type is not an interface: org.knime.database.agent.reader.impl.DefaultDBReader"));
            // when
            session.getAgent(DefaultDBReader.class);
        }
    }

    @Test
    public void shouldThrowNotFoundException_whenAskedForNonRegisteredInterface() throws Exception {
        final Database<?> database = getDatabase();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(database)) {
            // expect
            m_expectedException.expect(DBComponentNotFoundException.class);
            m_expectedException.expectMessage(is("No agent factory is registered for " + database.getDbType()
                + " and interface org.knime.database.session.DBSessionTest$NotAnAgentInterface."));
            // when
            session.getAgent(NotAnAgentInterface.class);
        }
    }

    @Test
    public void shouldThrowNPE_whenAskedForNull() throws Exception {
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {
            // expect
            m_expectedException.expect(NullPointerException.class);
            m_expectedException.expectMessage(is("type"));
            // when
            session.getAgent(null);
        }
    }
}
