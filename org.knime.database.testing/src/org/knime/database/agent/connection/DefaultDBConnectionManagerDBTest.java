package org.knime.database.agent.connection;

import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Properties;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.connection.DBConnectionManager;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DefaultDBConnectionManager;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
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
        // given
        final DBConnectionProperties connectionProps = new DBConnectionProperties(m_database.getUrl(), m_database.getUser(), m_database.getPassword());
        final KNIMEDBProperties knimedbProps = DBSessionTestHelper.getKNIMEPropertiesBy(m_database.getDbType());
        final JdbcProperties jdbcProps = new JdbcProperties(new Properties());

        // when
        try (final DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps, jdbcProps, m_database.getDriver());
                // then
                final Connection connection = connectionManager.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName(), is(m_validator.getDatabaseProductName()));
        }
    }

    @Test
    @SuppressWarnings("boxing")
    public void connectionShouldByProxied_WhenGetConnectionFromResultSet() throws Exception {
        // given
        final DBConnectionProperties connectionProps = new DBConnectionProperties(m_database.getUrl(), m_database.getUser(), m_database.getPassword());
        final KNIMEDBProperties knimedbProps = DBSessionTestHelper.getKNIMEPropertiesBy(m_database.getDbType());
        final JdbcProperties jdbcProps = new JdbcProperties(new Properties());

        try (final DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps, jdbcProps, m_database.getDriver());
                final Connection connection = connectionManager.getConnection();
                final Statement statement = connection.createStatement();
                final ResultSet resultSet = statement.executeQuery(m_validator.getValidationQuery());

                // when
                final Connection connectionUnderTest = resultSet.getStatement().getConnection()) {

            // then
            assertThat(Proxy.isProxyClass(connectionUnderTest.getClass()), equalTo(TRUE));
        }
    }

}
