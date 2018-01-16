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

package org.knime.database.agent.driver;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

import java.util.List;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.driver.DBDriverWrapper;
import org.knime.database.api.agent.driver.DriverDefinition;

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
        final DriverDefinition driverDefinition = latestDriver.getDriverDefinition();
        assertThat(driverDefinition.getName(), containsString("ojdbc7"));
        assertThat(driverDefinition.getVersion(), is(new Version(12, 1, 0)));
        assertThat(driverDefinition.getDriverClass(), is("oracle.jdbc.driver.OracleDriver"));
        assertThat(driverDefinition.getDBType(), is(DBType.ORACLE));
        assertThat(driverDefinition.getDescription(), Matchers.notNullValue());
    }

    @Test
    public void canLoadOracleDrivers() {
        // when
        final List<DBDriverWrapper> driverWrappers = DRIVER_REGISTRY.getDrivers(DBType.ORACLE);

        // then
        assertThat(driverWrappers, Matchers.hasSize(2));
    }

}
