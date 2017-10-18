package org.knime.database.connection;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.sql.Connection;
import java.util.Properties;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.test.AbstractParametrizedDBTest;
import org.knime.database.test.Database;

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
		final DBConnectionProperties connectionProps = new DBConnectionProperties(m_database.getUrl(),
				m_database.getUser(), m_database.getPassword());
		final String validateConnection = m_database.getValidator().getValidateConnectionQuery();
		final KNIMEDBProperties knimedbProps = new KNIMEDBProperties(10, "", new SQLQuery(validateConnection));
		final JdbcProperties jdbcProps = new JdbcProperties(new Properties());

		// when
		try (final DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps,
				jdbcProps, m_database.getDriver())) {

			// then
			try (final Connection connection = connectionManager.getConnection()) {
				assertThat(connection.getMetaData().getDatabaseProductName(), is(m_validator.getDatabaseProductName()));
			}
		}
	}

}
