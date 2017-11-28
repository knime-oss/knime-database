/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.node;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.Properties;

import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.DefaultDriverRegistry;

/**
 * H2 Database helper class to support Node Model testing
 *
 * @author Viktor Buria, KNIME
 */
public class DBHelper {

	public static final String JDBC_URL = "jdbc:h2:mem:test";

	public static final DBDriverWrapper DRIVER = DefaultDriverRegistry.getInstance().getDriver("H2 driver");

	private static Connection m_connection;

	private static synchronized Connection getConnection() throws SQLException {
		if (m_connection == null) {
			final Properties jdbcProperties = new Properties();
			m_connection = DRIVER.getDriver().connect(JDBC_URL, jdbcProperties);
		}
		return m_connection;
	}

	public static void execute(final String sql) throws SQLException {
		Objects.requireNonNull(sql, "sql string must not be empty");
		try (final Statement statement = getConnection().createStatement()) {
			statement.execute(sql);
		}
	}

	public static void disposeDatabase() throws SQLException {
		if (m_connection != null) {
			try (final Connection connection = getConnection();
					final Statement statement = connection.createStatement()) {
				statement.execute("DROP ALL OBJECTS");
			}
		}
		m_connection = null;
	}

}
