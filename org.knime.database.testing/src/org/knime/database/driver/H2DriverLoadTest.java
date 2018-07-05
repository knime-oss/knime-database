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
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;

import java.util.List;

import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.extension.h2.H2;
import org.knime.database.testing.framework.AbstractTest;

/**
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class H2DriverLoadTest extends AbstractTest {

    @Test
    public void canLoadH2Driver() {
        // when
        final List<DBDriverWrapper> driverWrappers = DBDriverRegistry.getInstance().getDrivers(H2.DB_TYPE);

        // then
        assertThat(driverWrappers, Matchers.hasSize(1));
        final DBDriverWrapper driverWrapper = driverWrappers.get(0);
        assertThat(driverWrapper, notNullValue());
        assertThat(driverWrapper.getDriver(), notNullValue());
        final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        assertThat(driverDefinition.getId(), containsString("H2"));
        assertThat(driverDefinition.getName(), containsString("H2"));
        assertThat(driverDefinition.getVersion(), greaterThanOrEqualTo(new Version(1, 4, 0)));
        assertThat(driverDefinition.getDriverClass(), is("org.h2.Driver"));
        assertThat(driverDefinition.getDBType(), is(H2.DB_TYPE));
        assertThat(driverDefinition.getDescription(), notNullValue());
    }

}
