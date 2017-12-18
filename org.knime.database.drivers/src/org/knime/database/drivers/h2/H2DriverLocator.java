package org.knime.database.drivers.h2;

import static org.knime.database.api.session.driver.URLTemplate.NAME_DEFAULT;

import java.util.Properties;

import org.knime.database.api.session.DBType;
import org.knime.database.api.session.KNIMEDBProperties;
import org.knime.database.api.session.connection.JdbcProperties;
import org.knime.database.api.session.driver.URLTemplate;
import org.knime.database.api.session.driver.URLTemplates;
import org.knime.database.drivers.AbstractDriverLocator;

/**
 * Class providing information about the H2 driver for fetching the driver over
 * extension point
 *
 * @author Viktor Buria, KNIME
 */
public class H2DriverLocator extends AbstractDriverLocator {

	/**
	 * Default Constructor
	 */
	public H2DriverLocator() {
		super(KNIMEDBProperties.DEFAULT_PROPERTIES, new JdbcProperties(new Properties()));
	}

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
		return new URLTemplates(new URLTemplate("Dev", "jdbc:h2:mem:test"),
				new URLTemplate(NAME_DEFAULT, "jdbc:h2:tcp://<host>:9092/<database_name>"));

	}

}
