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
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;

import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.testing.framework.AbstractTest;

@SuppressWarnings("javadoc")
public class MySqlDriverLoadTest extends AbstractTest {

    @Test
    public void canLoadMySQL5Driver() {
        // when
        final DBDriverWrapper driverWrapper = DBDriverRegistry.getInstance().getDriver("MySQL 5").get();

        // then
        assertThat(driverWrapper, notNullValue());
        assertThat(driverWrapper.getDriver(), notNullValue());
        final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        assertThat(driverDefinition.getDBType(), is(MySQL.DB_TYPE));
        assertThat(driverDefinition.getId(), containsString("MySQL 5"));
        assertThat(driverDefinition.getName(), containsString("MySQL 5"));
        assertThat(driverDefinition.getVersion(), greaterThanOrEqualTo(new Version(5, 1, 0)));
        assertThat(driverDefinition.getVersion(), lessThan(new Version(6, 0, 0)));
        assertThat(driverDefinition.getDriverClass(), is("com.mysql.jdbc.Driver"));
        assertThat(driverDefinition.getDescription(), notNullValue());
    }

    @Test
    public void canLoadMySQL8Driver() {
        // when
        final DBDriverWrapper driverWrapper = DBDriverRegistry.getInstance().getDriver("MySQL 8").get();

        // then
        assertThat(driverWrapper, notNullValue());
        assertThat(driverWrapper.getDriver(), notNullValue());
        final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        assertThat(driverDefinition.getDBType(), is(MySQL.DB_TYPE));
        assertThat(driverDefinition.getId(), containsString("MySQL 8"));
        assertThat(driverDefinition.getName(), containsString("MySQL 8"));
        assertThat(driverDefinition.getVersion(), greaterThanOrEqualTo(new Version(8, 0, 0)));
        assertThat(driverDefinition.getVersion(), lessThan(new Version(9, 0, 0)));
        assertThat(driverDefinition.getDriverClass(), is("com.mysql.cj.jdbc.Driver"));
        assertThat(driverDefinition.getDescription(), notNullValue());
    }

}
