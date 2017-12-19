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

package org.knime.database.node.testing.framework.helper;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

import org.knime.database.api.session.driver.DBDriverWrapper;
import org.knime.database.session.driver.DefaultDriverRegistry;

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

	public static Object[][] executeQuery(final String sql) throws SQLException {
		Objects.requireNonNull(sql, "sql string must not be empty");
		final List<Object[]> result = new ArrayList<>();
		try (final Statement statement = getConnection().createStatement(); final ResultSet rs = statement.executeQuery(sql)) {
			final int columnCount = rs.getMetaData().getColumnCount();
			while (rs.next()) {
				final Object[] row = new Object[columnCount];
				for (int i = 0; i < columnCount; i++) {
					row[i] = rs.getObject(i + 1);
				}
				result.add(row);
			}
		}

		return result.toArray(new Object[result.size()][]);
	}

	public static void disposeDatabase() throws SQLException {
		if (m_connection != null) {
			try (final Connection connection = getConnection(); final Statement statement = connection.createStatement()) {
				statement.execute("DROP ALL OBJECTS");
			}
		}
		m_connection = null;
	}

}
