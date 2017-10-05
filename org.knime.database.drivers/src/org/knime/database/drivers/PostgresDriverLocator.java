package org.knime.database.drivers;

import org.knime.database.api.DBType;

/*
 * Class providing information about the Postgres driver for fetching the driver over extension point
 */
public class PostgresDriverLocator extends AbstractDriverLocator {

	@Override
	public String getDriverName() {
		return "Embedded Postgres driver";
	}

	@Override
	public String[] getDriverFiles() {
		return new String[] { "lib/postgresql-9.4-1201.jdbc41.jar" };
	}

	@Override
	public String getDriverClassName() {
		return "org.postgresql.Driver";
	}

	@Override
	public DBType getDBType() {
		return DBType.POSTGRES;
	}
}
