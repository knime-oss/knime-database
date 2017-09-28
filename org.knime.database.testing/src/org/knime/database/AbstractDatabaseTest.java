package org.knime.database;

import java.sql.Connection;
import java.sql.SQLException;

import org.junit.After;
import org.junit.Before;

public abstract class AbstractDatabaseTest {

	private Connection m_connection;

	@Before
	public void setUp() throws ClassNotFoundException, SQLException {
		m_connection = H2DatabaseHelper.createConnection();
	}

	@After
	public void tearDown() throws SQLException {
		if (m_connection != null)
			m_connection.close();
	}

	protected Connection getConnection() {
		return m_connection;
	}
		
}
