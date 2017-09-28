package org.knime.database.connection;

import java.sql.SQLException;
import java.util.Properties;

import org.knime.database.H2Database;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;

public class H2DatabaseConnectionHelper extends DatabaseConnectionHelper {

	public H2DatabaseConnectionHelper() throws ClassNotFoundException, SQLException {
		final H2Database database = H2Database.builder().build();
		m_connectionProps = new DBConnectionProperties(database.getUrl(), database.getUser(), database.getPassword());
		m_knimedbProps = new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1"));
		m_jdbcProps = new JdbcProperties(new Properties());
		m_driverFullClassName = H2Database.JDBC_DRIVER;
		m_driverPath = "";
	}


}
