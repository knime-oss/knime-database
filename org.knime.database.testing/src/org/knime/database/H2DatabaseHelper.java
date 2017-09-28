package org.knime.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class H2DatabaseHelper {
	
	private static final String JDBC_DRIVER = "org.h2.Driver";
	private static final String DB_URL = "jdbc:h2:mem:test_db";
	private static final String USER = "sa";
	private static final String PASS = "";
	
	public static enum CompatibilityMode {
		REGULAR, DB2, Derby, HSQLDB, MSSQLServer, MySQL, Oracle, PostgreSQL;
	}	

	private H2DatabaseHelper() {}

	
	public static Connection createConnection() throws ClassNotFoundException, SQLException {
		return createConnection(CompatibilityMode.REGULAR);
	}

	public static Connection createConnection(CompatibilityMode mode) throws ClassNotFoundException, SQLException {
		Class.forName(JDBC_DRIVER);
		System.out.println("Connecting to database...");
		Connection conn = DriverManager.getConnection(DB_URL + ":MODE=" + mode + ";", USER, PASS);
		return conn;
	}
	
	  public static Connection createConnection(CompatibilityMode mode, String initSql) throws ClassNotFoundException, SQLException {
	        Class.forName(JDBC_DRIVER);
	        System.out.println("Connecting to database...");
	        String initScript = "";
	        if(initSql != null && !initSql.isEmpty()) {
	            initScript = ";INIT=" + normalizeString(initSql);
	        }

	        Connection conn = DriverManager.getConnection(DB_URL + ":MODE=" + mode + initScript, USER, PASS);
	        return conn;
	    }

	    private static String normalizeString(final String input) {
	        if (input == null) {
	            return null;
	        } else {
	            return input.replaceAll("\n", "").replaceAll(";", "\\\\;").trim();
	        }
	    }
	


}
