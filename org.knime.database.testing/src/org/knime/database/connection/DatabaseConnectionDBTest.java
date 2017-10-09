package org.knime.database.connection;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;

import org.hamcrest.CoreMatchers;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameter;
import org.junit.runners.Parameterized.Parameters;
import org.knime.database.api.DBType;
import org.knime.database.test.Database;
import org.knime.database.test.H2Database;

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
		return Arrays.asList(
				new Object[][] { { createTestName(DBType.H2), H2Database.builder().withConnectionPool().build(), "H2" },
				/*
				 * { createTestName(DBType.SQL_LITE), SQLiteDatabase.builder().build(), "SQLite"
				 * }, { createTestName(DBType.MY_SQL),
				 * MySQLDatabase.builder().withConnectionPool().build(), "MySQL" }, {
				 * createTestName(DBType.POSTGRES),
				 * PostgresDatabase.builder().withConnectionPool().build(), "PostgreSQL" }, {
				 * createTestName(DBType.ORACLE),
				 * OracleDatabase.builder().withConnectionPool().build(), "Oracle" }, {
				 * createTestName(DBType.MS_SQL_SERVER),
				 * MSSQLServerDatabase.builder().withConnectionPool().build(),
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

	private static final String CREATE_TABLE_SCRIPT = "CREATE TABLE admin_emp ( name VARCHAR(15) PRIMARY KEY, job VARCHAR(10) NOT NULL)";

	@Test
	public void canCreateDatabaseConnection() throws Exception {
		// when
		final Connection actualConnection = m_database.connect();
		try (final Statement statement = actualConnection.createStatement()) {
			statement.execute(CREATE_TABLE_SCRIPT);
		}

		// then
		try {
			assertThat(actualConnection.isValid(5), CoreMatchers.is(Boolean.TRUE));
		} catch (final AbstractMethodError e) {
			try (final Statement statement = actualConnection.createStatement()) {
				assertThat(statement.execute(m_database.getValidator().getValidateConnectionQuery()), is(Boolean.TRUE));
			}
		}
		assertThat(actualConnection.getMetaData().getDatabaseProductName(), is(m_expectedProductName));
	}

}
