package org.knime.database.connection;

import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.Database;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
@RunWith(Parameterized.class)
public class DefaultDBConnectionManagerDBTest extends AbstractParametrizedDBTest {

    public DefaultDBConnectionManagerDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canCreateDatabaseConnection() throws Exception {
        final Database<?> database = getDatabase();
        // given
        final DBConnectionProperties connectionProps = new DBConnectionProperties(database.getUrl(), database.getUser(), database.getPassword());
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollections(database.getDriver().getAttributes()).build();
        final JdbcProperties jdbcProps = database.getDriver().getJdbcProperties();

        // when
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionProps, attributeValues, jdbcProps, database.getDriver());
                // then
                Connection connection = connectionManager.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName(), is(getValidator().getDatabaseProductName()));
        }
    }

    @Test
    @SuppressWarnings("boxing")
    public void connectionShouldByProxied_whenGetConnectionFromResultSet() throws Exception {
        final Database<?> database = getDatabase();
        // given
        final DBConnectionProperties connectionProps = new DBConnectionProperties(database.getUrl(), database.getUser(), database.getPassword());
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollections(database.getDriver().getAttributes()).build();
        final JdbcProperties jdbcProps = database.getDriver().getJdbcProperties();

        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionProps, attributeValues, jdbcProps, database.getDriver());
                Connection connection = connectionManager.getConnection();
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(getValidator().getValidationQuery());

                // when
                Connection connectionUnderTest = resultSet.getStatement().getConnection()) {

            // then
            assertThat(Proxy.isProxyClass(connectionUnderTest.getClass()), equalTo(TRUE));
        }
    }

}
