package org.knime.database.drivers;

import org.knime.database.api.DBType;

/*
 * pt++ : just a dummy implementation for testing purposes
 */
public class H2DriverLocator implements DBDriverLocator {

	@Override
	public String getDriverName() {
		return "Embedded H2 driver";
	}

	@Override
	public String[] getDriverFiles() {
		return null;
	}

	@Override
	public String getDriverClassName() {
		return "org.h2.Driver";
	}

	@Override
	public DBType getDBType() {
		return DBType.H2;
	}
}
