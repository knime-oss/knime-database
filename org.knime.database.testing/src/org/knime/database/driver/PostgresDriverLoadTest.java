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
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.testing.framework.AbstractTest;

/**
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class PostgresDriverLoadTest extends AbstractTest {

    @Test
    public void canLoadPostgreSQLDriver() {
        // when
        final List<DBDriverWrapper> driverWrappers = DBDriverRegistry.getInstance().getDrivers(Postgres.DB_TYPE);

        // then
        assertThat(driverWrappers, Matchers.hasSize(1));
        final DBDriverWrapper driverWrapper = driverWrappers.get(0);
        assertThat(driverWrapper, notNullValue());
        assertThat(driverWrapper.getDriver(), notNullValue());
        final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        assertThat(driverDefinition.getId(), containsString("PostgreSQL"));
        assertThat(driverDefinition.getName(), containsString("PostgreSQL"));
        assertThat(driverDefinition.getVersion(), greaterThanOrEqualTo(new Version(42, 2, 0)));
        assertThat(driverDefinition.getDriverClass(), is("org.postgresql.Driver"));
        assertThat(driverDefinition.getDBType(), is(Postgres.DB_TYPE));
        assertThat(driverDefinition.getDescription(), notNullValue());
    }

}
