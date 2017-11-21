package org.knime.database.drivers;

import static org.knime.database.api.URLTemplate.NAME_DEFAULT;

import org.knime.database.api.DBType;
import org.knime.database.api.URLTemplate;
import org.knime.database.api.URLTemplates;

/*
 * Class providing information about the H2 driver for fetching the driver over extension point
 */
public class H2DriverLocator extends AbstractDriverLocator {

	@Override
	public String getDriverName() {
		return "H2 driver";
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

	@Override
	public URLTemplates getURLTemplates() {
		//"jdbc:h2:tcp://{host:localhost}[:{port:9092}]/{database:default}"
		return new URLTemplates(
				new URLTemplate(NAME_DEFAULT, "jdbc:h2:mem:test"));
	}

}
