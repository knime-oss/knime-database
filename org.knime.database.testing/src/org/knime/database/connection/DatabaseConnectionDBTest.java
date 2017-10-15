package org.knime.database.connection;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.hamcrest.CoreMatchers;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;
import org.knime.database.test.AbstractParametrizedDBTest;
import org.knime.database.test.Database;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
@RunWith(Parameterized.class)
public class DatabaseConnectionDBTest extends AbstractParametrizedDBTest {

	private static final String CREATE_TABLE_SCRIPT = "CREATE TABLE admin_emp ( name VARCHAR(15) PRIMARY KEY NOT NULL, job VARCHAR(10) NOT NULL)";

	@Parameters(name = "{index}: {0}")
	public static Iterable<Object[]> data() throws SQLException {
		return generateData();
	}

	public DatabaseConnectionDBTest(final String testsetName, final Database<?> database) {
		super(testsetName, database);
	}

	@Test
	public void canCreateDatabaseConnection() throws Exception {
		// when
		try (final Connection actualConnection = m_database.connect();
				final Statement actualStatement = actualConnection.createStatement()) {
			actualStatement.execute(CREATE_TABLE_SCRIPT);

			// then
			try {
				assertThat(actualConnection.isValid(5), CoreMatchers.is(Boolean.TRUE));
			} catch (final AbstractMethodError e) {
				try (final Statement statement = actualConnection.createStatement()) {
					assertThat(statement.execute(m_database.getValidator().getValidateConnectionQuery()),
							is(Boolean.TRUE));
				}
			}
			assertThat(actualConnection.getMetaData().getDatabaseProductName(),
					is(m_validator.getDatabaseProductName()));
		}
	}

}
