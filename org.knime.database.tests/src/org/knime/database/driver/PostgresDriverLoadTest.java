/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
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
        final DBDriverWrapper driverWrapper = DBDriverRegistry.getInstance().getDriver("PostgreSQL").get();

        // then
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

    @Test
    public void canLoadPostgreSQL42711Driver() {
        // when
        final DBDriverWrapper driverWrapper =
            DBDriverRegistry.getInstance().getDriver("built-in-postgres-42.7.11").get();

        // then
        assertThat(driverWrapper, notNullValue());
        assertThat(driverWrapper.getDriver(), notNullValue());
        final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        assertThat(driverDefinition.getDBType(), is(Postgres.DB_TYPE));
        assertThat(driverDefinition.getId(), containsString("postgres"));
        assertThat(driverDefinition.getId(), containsString("42.7.11"));
        // PostgreSQL's JDBC driver only exposes major.minor via Driver.getMajorVersion()/getMinorVersion();
        // patch level is not available, so a 42.7.x build reports as 42.7.0.
        assertThat(driverDefinition.getVersion(), greaterThanOrEqualTo(new Version(42, 7, 0)));
        assertThat(driverDefinition.getVersion(), lessThan(new Version(43, 0, 0)));
        assertThat(driverDefinition.getDriverClass(), is("org.postgresql.Driver"));
        assertThat(driverDefinition.getDescription(), notNullValue());
    }

}
