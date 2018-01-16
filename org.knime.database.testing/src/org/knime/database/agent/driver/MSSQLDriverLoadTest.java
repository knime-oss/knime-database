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
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;

import java.util.List;

import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.driver.DBDriverWrapper;
import org.knime.database.api.agent.driver.DriverDefinition;

@SuppressWarnings("javadoc")
public class MSSQLDriverLoadTest extends AbstractDriverLoadTest {

    @Test
    public void canLoadMySQLDriver() {
        // when
        final List<DBDriverWrapper> driverWrappers = DRIVER_REGISTRY.getDrivers(DBType.MS_SQL_SERVER);

        // then
        assertThat(driverWrappers, Matchers.hasSize(1));
        final DBDriverWrapper driverWrapper = driverWrappers.get(0);
        assertThat(driverWrapper, notNullValue());
        assertThat(driverWrapper.getDriver(), notNullValue());
        final DriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        assertThat(driverDefinition.getName(), containsString("MSSQL Server"));
        assertThat(driverDefinition.getVersion(), is(new Version(1, 3, 0)));
        assertThat(driverDefinition.getDriverClass(), is("net.sourceforge.jtds.jdbc.Driver"));
        assertThat(driverDefinition.getDBType(), is(DBType.MS_SQL_SERVER));
        assertThat(driverDefinition.getDescription(), Matchers.notNullValue());
    }

}
