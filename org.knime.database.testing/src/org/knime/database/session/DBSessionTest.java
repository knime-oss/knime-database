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

package org.knime.database.session;

import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;

import java.sql.Connection;
import java.sql.Statement;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.database.DBComponentNotFoundException;
import org.knime.database.DBType;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.BasicDBConnectionController;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 * Database session tests.
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class DBSessionTest extends AbstractParametrizedDBTest {
    private interface NotAnAgentInterface {
        // Only for testing.
    }

    @Rule
    public final ExpectedException m_expectedException = ExpectedException.none();

    public DBSessionTest(final String testName, final Database<?> database) {
        super(testName, database);
    }

    @Test
    public void canCreateDBSession() throws Exception {
        final Database<?> database = getDatabase();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(database, EXECUTION_MONITOR)) {

            // DBSessionInformation

            final DBSessionInformation sessionInformation = session.getSessionInformation();

            final DBSessionID id = sessionInformation.getID();
            assertThat(id.getID(), not(isEmptyOrNullString()));

            final DBType type = sessionInformation.getDBType();
            assertThat(type, is(getType()));

            final DBDriverDefinition driverDefinition = sessionInformation.getDriverDefinition();
            assertThat(driverDefinition, is(database.getDriver().getDriverDefinition()));

            final DBConnectionController connectionController = sessionInformation.getConnectionController();
            assertThat(connectionController, notNullValue());
            assertThat(connectionController, is(instanceOf(BasicDBConnectionController.class)));
            final BasicDBConnectionController basicConnectionController = (BasicDBConnectionController)connectionController;
            assertThat(basicConnectionController.getJdbcUrl(), is(database.getUrl()));
            assertThat(basicConnectionController.getUser(), is(database.getUser()));
            assertThat(basicConnectionController.getPassword(), is(database.getPassword()));

            final AttributeValueRepository attributeValues = session.getAttributeValues();
            assertThat(attributeValues, notNullValue());

            // DBConnectionManager

            try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR)) {
                assertThat(connection, notNullValue());
                assertThat(connection.getMetaData().getDatabaseProductName(),
                    is(getValidator().getDatabaseProductName()));
                try (Statement statement = connection.createStatement()) {
                    assertThat(statement.execute(attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY)),
                        is(Boolean.TRUE));
                }
            }

            // DBAgent

            final DBReader reader = session.getAgent(DBReader.class);
            assertThat(reader, notNullValue());

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
            assertThat(metadataReader, notNullValue());

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
            assertThat(structureManipulator, notNullValue());

            final DBWriter writer = session.getAgent(DBWriter.class);
            assertThat(writer, notNullValue());

            assertThat(session.getDialect(), notNullValue());
        }
    }

    @Test
    public void shouldThrowIllegalArgumentException_whenAskedForClass() throws Exception {
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            // expect
            m_expectedException.expect(IllegalArgumentException.class);
            m_expectedException
                .expectMessage(is("type is not an interface: org.knime.database.agent.reader.impl.DefaultDBReader"));
            // when
            session.getAgent(DefaultDBReader.class);
        }
    }

    @Test
    public void shouldThrowNotFoundException_whenAskedForNonRegisteredInterface() throws Exception {
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            // expect
            m_expectedException.expect(DBComponentNotFoundException.class);
            m_expectedException.expectMessage(is("No agent factory is registered for " + getType()
                + " and interface org.knime.database.session.DBSessionTest$NotAnAgentInterface."));
            // when
            session.getAgent(NotAnAgentInterface.class);
        }
    }

    @Test
    public void shouldThrowNPE_whenAskedForNull() throws Exception {
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            // expect
            m_expectedException.expect(NullPointerException.class);
            m_expectedException.expectMessage(is("type"));
            // when
            session.getAgent(null);
        }
    }
}
