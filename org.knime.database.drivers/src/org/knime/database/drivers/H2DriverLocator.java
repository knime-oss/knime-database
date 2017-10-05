package org.knime.database.drivers;

import org.knime.database.api.DBType;

/*
 * Class providing information about the H2 driver for fetching the driver over extension point
 */
public class H2DriverLocator extends AbstractDriverLocator {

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
