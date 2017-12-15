package org.knime.database.drivers;

import static org.knime.database.api.URLTemplate.NAME_DEFAULT;

import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.URLTemplate;
import org.knime.database.api.URLTemplates;

/*
 * Class providing information about the SQL Lite driver for fetching the driver over extension point
 */
public class SQLiteDriverLocator extends AbstractDriverLocator {

	/**
	 * Default Constructor
	 */
	public SQLiteDriverLocator() {
		super(KNIMEDBProperties.DEFAULT_PROPERTIES);
	}

	@Override
	public String getDriverName() {
		return "SQLite driver";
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

	@Override
	public URLTemplates getURLTemplates() {
		return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:sqlite:<file>?"));
	}

}