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

package org.knime.database.driver;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

import java.util.List;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.testing.framework.AbstractTest;

/**
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class OracleDriverLoadTest extends AbstractTest {

    @Test
    public void canLoadLatestOracleDriver() {
        // when
        final DBDriverWrapper latestDriver = DBDriverRegistry.getInstance().getLatestDriver(Oracle.DB_TYPE);

        // then
        assertThat(latestDriver, CoreMatchers.notNullValue());
        final DBDriverDefinition driverDefinition = latestDriver.getDriverDefinition();
        assertThat(driverDefinition.getName(), containsString("ojdbc7"));
        assertThat(driverDefinition.getVersion(), is(new Version(12, 1, 0)));
        assertThat(driverDefinition.getDriverClass(), is("oracle.jdbc.driver.OracleDriver"));
        assertThat(driverDefinition.getDBType(), is(Oracle.DB_TYPE));
        assertThat(driverDefinition.getDescription(), Matchers.notNullValue());
    }

    @Test
    public void canLoadOracleDrivers() {
        // when
        final List<DBDriverWrapper> driverWrappers = DBDriverRegistry.getInstance().getDrivers(Oracle.DB_TYPE);

        // then
        assertThat(driverWrappers, Matchers.hasSize(2));
    }

}
