/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.test;

import static org.knime.database.test.DBProperties.IN_MEMORY_ONLY;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.function.Function;

import org.junit.After;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;
import org.knime.database.api.DBType;
import org.knime.database.test.db.H2Database;
import org.knime.database.test.db.MSSQLServerDatabase;
import org.knime.database.test.db.MySQLDatabase;
import org.knime.database.test.db.OracleDatabase;
import org.knime.database.test.db.PostgresDatabase;
import org.knime.database.test.db.SQLiteDatabase;

@SuppressWarnings("javadoc")
@RunWith(Parameterized.class)
public abstract class AbstractParametrizedDBTest extends AbstractTest {

	private static Database<?>[] supportedDatabases;

	@SuppressWarnings("boxing")
	private static synchronized Database<?>[] getSupportedDatabases() throws SQLException {
		if (supportedDatabases != null) {
			return supportedDatabases;
		} else if (Boolean.valueOf(DBProperties.get(IN_MEMORY_ONLY, null))) {
			supportedDatabases = new Database<?>[] {
				//@formatter:off
				H2Database.builder().build(),
				SQLiteDatabase.builder().build(),
				//@formatter:on
			};
		} else {
			supportedDatabases = new Database<?>[] {
				//@formatter:off
				H2Database.builder().build(),
				SQLiteDatabase.builder().build(),
				MySQLDatabase.builder().build(),
				PostgresDatabase.builder().build(),
				OracleDatabase.builder().build(),
				MSSQLServerDatabase.builder().build(),
				//DB2Database.builder().build(),
				//@formatter:on
			};
		}
		return supportedDatabases;
	}

	@Parameters(name = "{index}: {0}")
	public static Iterable<Object[]> data() throws SQLException {
		return generateData(database -> database.getDbType().getName());
	}

	private static Iterable<Object[]> generateData(final Function<Database<?>, String> testsetNameFunction)
			throws SQLException {
		final Database<?>[] databases = getSupportedDatabases();
		final Object[][] data = new Object[databases.length][2];
		for (int i = 0; i < databases.length; i++) {
			final Database<?> database = databases[i];
			data[i][0] = testsetNameFunction.apply(database);
			data[i][1] = database;
		}

		return Arrays.asList(data);
	}

	protected final Database<?> m_database;

	protected final DBType m_type;

	protected final DBValidator m_validator;

	/**
	 * Constructor for class AbstractParametrizedDBTest.
	 *
	 * @param testsetName
	 * @param database
	 */
	public AbstractParametrizedDBTest(final String testsetName, final Database<?> database) {
		m_database = database;
		m_type = database.getDbType();
		m_validator = m_database.getValidator();
	}

	@After
	public void resetDatabses() throws SQLException {
		if (m_database != null) {
			m_database.reset();
		}
	}

}
