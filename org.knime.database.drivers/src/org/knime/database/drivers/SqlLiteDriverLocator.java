package org.knime.database.drivers;

import org.knime.database.api.DBType;

/*
 * Class providing information about the SQL Lite driver for fetching the driver over extension point
 */
public class SqlLiteDriverLocator extends AbstractDriverLocator {

	@Override
	public String getDriverName() {
		return "Embedded SQL Lite driver";
	}

	@Override
	public String[] getDriverFiles() {
		return new String[] { "lib/sqlite-jdbc-3.8.11.2.jar" };
	}

	@Override
	public String getDriverClassName() {
		return "org.sqlite.JDBC";
	}

	@Override
	public DBType getDBType() {
		return DBType.SQL_LITE;
	}
}