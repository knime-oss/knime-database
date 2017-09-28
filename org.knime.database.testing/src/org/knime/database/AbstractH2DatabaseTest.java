package org.knime.database;

import java.sql.Connection;
import java.sql.SQLException;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;

public abstract class AbstractH2DatabaseTest {

	private Connection m_connection;

	@BeforeClass
	public void setUp() throws ClassNotFoundException, SQLException {
		m_connection = H2Database.builder().build().connect();
	}

	@After
	public void tearDown() throws SQLException {
		if (m_connection != null) {
			m_connection.close();
		}
	}

	protected Connection getConnection() {
		return m_connection;
	}

}
