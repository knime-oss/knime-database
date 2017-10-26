/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.drivers;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.Assert.assertThat;

import java.util.List;
import java.util.stream.Collectors;

import org.hamcrest.CoreMatchers;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.api.DBType;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.DriverDefinition;

/**
*
* @author Viktor Buria, KNIME.com
*/
@SuppressWarnings("javadoc")
public class OracleDriverLoadTest extends AbstractDriverLoadTest {

	@Test
	public void canLoadLatestOracleDriver() {
		// when
		final DBDriverWrapper latestDriver = DRIVER_REGISTRY.getLatestDriver(DBType.ORACLE);

		// then
		assertThat(latestDriver, CoreMatchers.notNullValue());
		final DriverDefinition odbc7Definition = createOjdbc7DriverDefinition();
		assertThat(latestDriver.getDriverDefinition(), CoreMatchers.is(odbc7Definition));
	}

	@Test
	public void canLoadOjdbc6And7OracleDrivers() {
		// when
		final List<DriverDefinition> driverDefinitions = DRIVER_REGISTRY.getDrivers(DBType.ORACLE).stream()
				.map(driver -> driver.getDriverDefinition()).collect(Collectors.toList());

		// then
		assertThat(driverDefinitions, hasSize(2));
		final DriverDefinition odbc6Definition = createOjdbc6DriverDefinition();
		final DriverDefinition odbc7Definition = createOjdbc7DriverDefinition();
		assertThat(driverDefinitions, containsInAnyOrder(odbc6Definition, odbc7Definition));
	}

	private DriverDefinition createOjdbc6DriverDefinition() {
		return new DriverDefinition("Embedded Oracle ojdbc6 driver", new Version(11, 2, 0),
				"oracle.jdbc.driver.OracleDriver", DBType.ORACLE, "");
	}

	private DriverDefinition createOjdbc7DriverDefinition() {
		return new DriverDefinition("Embedded Oracle ojdbc7 driver", new Version(12, 1, 0),
				"oracle.jdbc.driver.OracleDriver", DBType.ORACLE, "");
	}

}
