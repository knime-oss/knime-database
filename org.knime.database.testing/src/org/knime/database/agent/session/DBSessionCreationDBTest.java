package org.knime.database.agent.session;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;

import java.sql.Connection;
import java.sql.Statement;

import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.structure.DBStructureManipulator;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.driver.DriverDefinition;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DBSessionCreationDBTest extends AbstractParametrizedDBTest {

    public DBSessionCreationDBTest(final String testName, final Database<?> database) {
        super(testName, database);
    }

    @SuppressWarnings("boxing")
    @Test
    public void canCreateDBSession() throws Exception {
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            // DBSessionInformation

            final DBSessionID id = session.getID();
            assertThat(id.getID(), not(isEmptyOrNullString()));

            final DBType type = session.getDBType();
            assertThat(type, is(m_database.getDbType()));

            final Version version = session.getDBVersion();
            assertThat(version, is(m_database.getDriver().getDriverDefinition().getVersion()));

            final DriverDefinition driverDefinition = session.getDriverDefinition();
            assertThat(driverDefinition, is(m_database.getDriver().getDriverDefinition()));

            final DBConnectionProperties connectionProperties = session.getConnectionParameter();
            assertThat(connectionProperties, notNullValue());
            assertThat(connectionProperties.getJdbcUrl(), is(m_database.getUrl()));
            assertThat(connectionProperties.getUserName(), is(m_database.getUser()));
            assertThat(connectionProperties.getPassword(), is(m_database.getPassword()));

            final KNIMEDBProperties knimedbProperties = session.getKNIMEDBProperties();
            assertThat(knimedbProperties, notNullValue());

            final JdbcProperties jdbcProperties = session.getJDBCProperties();
            assertThat(jdbcProperties, notNullValue());
            assertThat(jdbcProperties.getProperties(), notNullValue());

            // DBConnectionManager

            try (final Connection connection = session.getConnection()) {
                assertThat(connection, notNullValue());
                assertThat(connection.getMetaData().getDatabaseProductName(), is(m_validator.getDatabaseProductName()));
                try (final Statement statement = connection.createStatement()) {
                    assertThat(statement.execute(knimedbProperties.getValidateConnectionQuery().getQuery()), is(Boolean.TRUE));
                }
            }

            // DBAgent

            final DBReader reader = session.getDBReader();
            assertThat(reader, notNullValue());

            final DBMetaDataReader metaDataReader = session.getDBMetaDataReader();
            assertThat(metaDataReader, Matchers.notNullValue());

            final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
            assertThat(structureManipulator, Matchers.notNullValue());

            final DBWriter writer = session.getDBWriter();
            assertThat(writer, Matchers.notNullValue());

            final DBStatementManipulator statementManipulator = session.getDBStatementManipulator();
            assertThat(statementManipulator, Matchers.notNullValue());

            final DBStatementGenerator statementGenerator = session.getDBStatementGenerator();
            assertThat(statementGenerator, Matchers.notNullValue());

            final DBTypeConverterRegistry typeConverterRegistry = session.getTypeConverterRegistry();
            assertThat(typeConverterRegistry, Matchers.notNullValue());
        }
    }

}
