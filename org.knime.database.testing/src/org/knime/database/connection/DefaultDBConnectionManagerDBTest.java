package org.knime.database.connection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

import org.hamcrest.CoreMatchers;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.test.H2Database;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class DefaultDBConnectionManagerDBTest {

	private H2Database m_database;

	@Before
	public void setUp() throws SQLException {
		m_database = H2Database.builder().build();
	}

	@After
	public void tearDown() throws SQLException {
		if (m_database != null) {
			m_database.dispose();
		}
	}

	@Test
	public void canCreateH2Connection() throws Exception {
		// given
		final H2Database database = H2Database.builder().build();
		final DBConnectionProperties connectionProps = new DBConnectionProperties(database.getUrl(), database.getUser(),
				database.getPassword());
		final KNIMEDBProperties knimedbProps = new KNIMEDBProperties(10, "", new SQLQuery("SELECT 1"));
		final JdbcProperties jdbcProps = new JdbcProperties(new Properties());

		// when
		final DBConnectionManager connectionManager = new DefaultDBConnectionManager(connectionProps, knimedbProps,
				jdbcProps, m_database.getDriver());
		final Connection actual = connectionManager.getConnection();

		// then
		Assert.assertThat(actual.isValid(5), CoreMatchers.is(Boolean.TRUE));
		Assert.assertThat(actual.getMetaData().getDatabaseProductName(), CoreMatchers.is("H2"));
	}

}
