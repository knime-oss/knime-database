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

import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.testing.framework.AbstractTest;

@SuppressWarnings("javadoc")
public class SqlLiteDriverLoadTest extends AbstractTest {

    @Test
    public void canLoadSQLiteDriver() {
        // when
        final DBDriverWrapper driverWrapper = DBDriverRegistry.getInstance().getDriver("SQLite").get();

        // then

        assertThat(driverWrapper, notNullValue());
        assertThat(driverWrapper.getDriver(), notNullValue());
        final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        assertThat(driverDefinition.getId(), containsString("SQLite"));
        assertThat(driverDefinition.getName(), containsString("SQLite"));
        assertThat(driverDefinition.getVersion(), greaterThanOrEqualTo(new Version(3, 23, 0)));
        assertThat(driverDefinition.getDriverClass(), is("org.sqlite.JDBC"));
        assertThat(driverDefinition.getDBType(), is(SQLite.DB_TYPE));
        assertThat(driverDefinition.getDescription(), notNullValue());
    }

}
