/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.connection;

import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.impl.AbstractConnectionWrapper;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

@SuppressWarnings("javadoc")
@RunWith(Parameterized.class)
public class DefaultDBConnectionManagerDBTest extends AbstractParametrizedDBTest {

    private static DBConnectionController createConnectionController(final Database<?> database) {
        return new UserDBConnectionController(database.getUrl(), AuthenticationType.USER_PWD, database.getUser(), database.getPassword(), null, null);
    }

    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    public DefaultDBConnectionManagerDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canCreateDatabaseConnection_withExecutionMonitor() throws Exception {
        // given
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        // when
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                // then
                Connection connection = connectionManager.getConnection(EXECUTION_MONITOR)) {
            assertThat(connection.getMetaData().getDatabaseProductName(), is(getValidator().getDatabaseProductName()));
        }
    }

    @Test
    public void cannotCreateConnectionManager_withoutExecutionMonitor() throws Exception {
        // given
        m_expectedException.expect(NullPointerException.class);
        m_expectedException.expectMessage(is("monitor"));
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        // when
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT, null)) {
            fail("Connection manager has been created without execution monitor.");
        }
    }

    @Test
    public void cannotAcquireDatabaseConnection_withoutExecutionMonitor() throws Exception {
        // given
        m_expectedException.expect(NullPointerException.class);
        m_expectedException.expectMessage(is("monitor"));
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        // when
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                // then
                Connection connection = connectionManager.getConnection(null)) {
            fail("Connection has been acquired without execution monitor.");
        }
    }

    @Test
    public void canReturnProxiedConnectionFromResultSet() throws Exception {
        // given
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                Connection connection = connectionManager.getConnection(EXECUTION_MONITOR);
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(getValidator().getValidationQuery());

                // when
                Connection connectionUnderTest = resultSet.getStatement().getConnection()) {

            // then
            assertThat(Proxy.isProxyClass(connectionUnderTest.getClass())
                || AbstractConnectionWrapper.class.isInstance(connectionUnderTest), is(TRUE));
        }
    }

}
