package org.knime.database.connection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Properties;

import org.hamcrest.CoreMatchers;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameter;
import org.junit.runners.Parameterized.Parameters;
import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.test.Database;
import org.knime.database.test.H2Database;
import org.knime.database.test.SQLiteDatabase;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
@RunWith(Parameterized.class)
public class DatabaseConnectionDBTest {

	@FunctionalInterface
	interface DBSupplier {
		Database<?> getDatabase() throws SQLException;
	}

	@Parameters(name = "{index}: {0}")
	public static Iterable<Object[]> data() throws SQLException {
		return Arrays.asList(new Object[][] { { createTestName(DBType.H2), H2Database.builder().build(), "H2" },
				{ createTestName(DBType.SQL_LITE), SQLiteDatabase.builder().build(),
						"SQLite" }/*
									 * , { createTestName(DBType.MY_SQL), MySQLDatabase.builder().build(), "MySQL"
									 * }, { createTestName(DBType.POSTGRES), PostgresDatabase.builder().build(),
									 * "PostgreSQL" }, { createTestName(DBType.ORACLE),
									 * OracleDatabase.builder().build(), "Oracle" }, {
									 * createTestName(DBType.MS_SQL_SERVER), MSSQLServerDatabase.builder().build(),
									 * "Microsoft SQL Server" }
									 */ });
	}

	public static String createTestName(final DBType type) {
		return type.getName() + " connection test";
	}

	@Parameter(0)
	public String m_testName;
	@Parameter(1)
	public Database<?> m_database;
	@Parameter(2)
	public String m_expectedProductName;

	@After
	public void tearDown() throws SQLException {
		if (m_database != null) {
			m_database.reset();
		}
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
		final Connection actual = m_database.connect();

		// then
		if (!DBType.MS_SQL_SERVER.equals(m_database.getDbType())) {
			Assert.assertThat(actual.isValid(5), CoreMatchers.is(Boolean.TRUE));
		}
		Assert.assertThat(actual.getMetaData().getDatabaseProductName(), CoreMatchers.is(m_expectedProductName));
	}

}
