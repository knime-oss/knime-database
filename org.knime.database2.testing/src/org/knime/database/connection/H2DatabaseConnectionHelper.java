package org.knime.database.connection;

import java.util.Properties;

import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;

public class H2DatabaseConnectionHelper extends DatabaseConnectionHelper {

	private static final String JDBC_DRIVER = "org.h2.Driver";
	private static final String DB_URL = "jdbc:h2:mem:test_db";
	private static final String USER = "sa";
	private static final String PASS = "";
	
	public H2DatabaseConnectionHelper(){	
		this.m_connectionProps = new DBConnectionProperties(DB_URL, USER, PASS);
		this.m_knimedbProps = new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1"));
		this.m_jdbcProps = new JdbcProperties(new Properties());	
		this.m_driverFullClassName = JDBC_DRIVER;
		this.m_driverPath = "";
	}
	
	
}
