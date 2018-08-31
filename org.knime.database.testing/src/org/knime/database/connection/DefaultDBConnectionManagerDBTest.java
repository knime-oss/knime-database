package org.knime.database.connection;

import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.impl.AbstractConnectionWrapper;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

@SuppressWarnings("javadoc")
@RunWith(Parameterized.class)
public class DefaultDBConnectionManagerDBTest extends AbstractParametrizedDBTest {

    public DefaultDBConnectionManagerDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canCreateDatabaseConnection_withExecutionMonitor() throws Exception {
        final Database<?> database = getDatabase();
        // given
        final DBConnectionParameters connectionParameters =
            new DBConnectionParameters(database.getUrl(), database.getUser(), database.getPassword());
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        // when
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionParameters, attributeValues,
            database.getDriver(), DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT);
                // then
                Connection connection = connectionManager.getConnection(new ExecutionMonitor())) {
            assertThat(connection.getMetaData().getDatabaseProductName(), is(getValidator().getDatabaseProductName()));
        }
    }

    @Test
    public void canCreateDatabaseConnection_withoutExecutionMonitor() throws Exception {
        final Database<?> database = getDatabase();
        // given
        final DBConnectionParameters connectionParameters =
            new DBConnectionParameters(database.getUrl(), database.getUser(), database.getPassword());
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        // when
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionParameters, attributeValues,
            database.getDriver(), DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT);
                // then
                Connection connection = connectionManager.getConnection(null)) {
            assertThat(connection.getMetaData().getDatabaseProductName(), is(getValidator().getDatabaseProductName()));
        }
    }

    @Test
    public void canReturnProxiedConnectionFromResultSet() throws Exception {
        final Database<?> database = getDatabase();
        // given
        final DBConnectionParameters connectionParameters =
            new DBConnectionParameters(database.getUrl(), database.getUser(), database.getPassword());
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionParameters, attributeValues,
            database.getDriver(), DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT);
                Connection connection = connectionManager.getConnection(new ExecutionMonitor());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(getValidator().getValidationQuery());

                // when
                Connection connectionUnderTest = resultSet.getStatement().getConnection()) {

            // then
            assertThat(Proxy.isProxyClass(connectionUnderTest.getClass())
                || AbstractConnectionWrapper.class.isInstance(connectionUnderTest), is(TRUE));
        }
    }

}
