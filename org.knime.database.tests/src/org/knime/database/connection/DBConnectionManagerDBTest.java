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
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.knime.core.util.ContextProperties.CONTEXT_PROPERTY_SERVER_USER;
import static org.knime.core.util.ContextProperties.CONTEXT_PROPERTY_TEMP_LOCATION;
import static org.knime.core.util.ContextProperties.CONTEXT_PROPERTY_WORKFLOW_NAME;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_INIT_STATEMENT;
import static org.knime.database.testing.framework.DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.node.workflow.WorkflowContext;
import org.knime.core.node.workflow.WorkflowCreationHelper;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.core.util.ContextProperties;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.attribute.AttributeValueRepository.Builder;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.connection.impl.managing.transaction.BroadTransactionManagingConnectionWrapper;
import org.knime.database.connection.transaction.Transaction;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.connection.wrappers.AbstractConnectionWrapper;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.Database;

@SuppressWarnings("javadoc")
@RunWith(Parameterized.class)
public class DBConnectionManagerDBTest extends AbstractParametrizedDBTest {

    private static final String SQL_CREATE_TABLE = "CREATE TABLE transaction_test (id VARCHAR(5) NOT NULL PRIMARY KEY)";

    private static final String SQL_INSERT_FIRST_RECORD = "INSERT INTO transaction_test VALUES('0')";

    private static final String SQL_INSERT_SECOND_RECORD = "INSERT INTO transaction_test VALUES('1')";

    private static final String SQL_INSERT_THIRD_RECORD = "INSERT INTO transaction_test VALUES('2')";

    private static final String SQL_SELECT = "SELECT id FROM transaction_test ORDER BY id";

    private static DBConnectionController createConnectionController(final Database<?> database) {
        return new UserDBConnectionController(database.getUrl(), AuthenticationType.USER_PWD, database.getUser(),
            database.getPassword(), null, null);
    }

    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    public DBConnectionManagerDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canCreateConnectionManager_withExecutionMonitor() throws Exception {
        // given
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        // when
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                // then
                TransactionManagingConnection connection = connectionManager.getConnection(EXECUTION_MONITOR)) {
            assertThat(connection.getTransaction(), is(equalTo(Optional.empty())));
            assertThat(connection.getMetaData().getDatabaseProductName(), is(getValidator().getDatabaseProductName()));
        }
    }

    @Test
    public void canExecuteTransaction_withCommit() throws Exception {
        // given
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            try (Connection connection = connectionManager.getConnection(EXECUTION_MONITOR);
                    Statement statement = connection.createStatement()) {
                statement.execute(SQL_CREATE_TABLE);
                statement.execute(SQL_INSERT_FIRST_RECORD);
            }
            // when
            try (DBConnectionManager transactionManager =
                connectionManager.createGlobalTransactionManager(EXECUTION_MONITOR);
                    TransactionManagingConnection connection = transactionManager.getConnection(EXECUTION_MONITOR)) {
                final Optional<? extends Transaction> transaction = connection.getTransaction();
                assertThat(transaction.isPresent(), is(true));
                try (Statement statement = connection.createStatement()) {
                    // when
                    statement.execute(SQL_INSERT_SECOND_RECORD);
                    try (ResultSet results = statement.executeQuery(SQL_SELECT)) {
                        // then
                        assertThat(results.next(), is(true));
                        assertThat(results.getString(1), is(equalTo("0")));
                        assertThat(results.next(), is(true));
                        assertThat(results.getString(1), is(equalTo("1")));
                        assertThat(results.next(), is(false));
                    }
                }
                // when
                transaction.get().commit();
            }
            try (Connection connection = connectionManager.getConnection(EXECUTION_MONITOR);
                    Statement statement = connection.createStatement()) {
                statement.execute(SQL_INSERT_THIRD_RECORD);
                try (ResultSet results = statement.executeQuery(SQL_SELECT)) {
                    // then
                    assertThat(results.next(), is(true));
                    assertThat(results.getString(1), is(equalTo("0")));
                    assertThat(results.next(), is(true));
                    assertThat(results.getString(1), is(equalTo("1")));
                    assertThat(results.next(), is(true));
                    assertThat(results.getString(1), is(equalTo("2")));
                    assertThat(results.next(), is(false));
                }
            }
        }
        // New native connection
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                Connection connection = connectionManager.getConnection(EXECUTION_MONITOR);
                Statement statement = connection.createStatement();
                ResultSet results = statement.executeQuery(SQL_SELECT)) {
            assertThat(results.next(), is(true));
            assertThat(results.getString(1), is(equalTo("0")));
            assertThat(results.next(), is(true));
            assertThat(results.getString(1), is(equalTo("1")));
            assertThat(results.next(), is(true));
            assertThat(results.getString(1), is(equalTo("2")));
            assertThat(results.next(), is(false));
        }
    }

    @Test
    public void canExecuteTransaction_withoutCommit() throws Exception {
        // given
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            try (Connection connection = connectionManager.getConnection(EXECUTION_MONITOR);
                    Statement statement = connection.createStatement()) {
                statement.execute(SQL_CREATE_TABLE);
                statement.execute(SQL_INSERT_FIRST_RECORD);
            }
            // when
            try (DBConnectionManager transactionManager =
                connectionManager.createGlobalTransactionManager(EXECUTION_MONITOR);
                    TransactionManagingConnection connection = transactionManager.getConnection(EXECUTION_MONITOR)) {
                // then
                assertThat(connection.getTransaction().isPresent(), is(true));
                try (Statement statement = connection.createStatement()) {
                    // when
                    statement.execute(SQL_INSERT_SECOND_RECORD);
                    try (ResultSet results = statement.executeQuery(SQL_SELECT)) {
                        // then
                        assertThat(results.next(), is(true));
                        assertThat(results.getString(1), is(equalTo("0")));
                        assertThat(results.next(), is(true));
                        assertThat(results.getString(1), is(equalTo("1")));
                        assertThat(results.next(), is(false));
                    }
                }
                // when
            }
            try (Connection connection = connectionManager.getConnection(EXECUTION_MONITOR);
                    Statement statement = connection.createStatement()) {
                statement.execute(SQL_INSERT_THIRD_RECORD);
                try (ResultSet results = statement.executeQuery(SQL_SELECT)) {
                    // then
                    assertThat(results.next(), is(true));
                    assertThat(results.getString(1), is(equalTo("0")));
                    assertThat(results.next(), is(true));
                    assertThat(results.getString(1), is(equalTo("2")));
                    assertThat(results.next(), is(false));
                }
            }
        }
        // New native connection
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                Connection connection = connectionManager.getConnection(EXECUTION_MONITOR);
                Statement statement = connection.createStatement();
                ResultSet results = statement.executeQuery(SQL_SELECT)) {
            assertThat(results.next(), is(true));
            assertThat(results.getString(1), is(equalTo("0")));
            assertThat(results.next(), is(true));
            assertThat(results.getString(1), is(equalTo("2")));
            assertThat(results.next(), is(false));
        }
    }

    @Test
    public void cannotAcquireConnection_withoutExecutionMonitor() throws Exception {
        // expect
        m_expectedException.expect(NullPointerException.class);
        m_expectedException.expectMessage(is("monitor"));
        // given
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes()).build();
        // when
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController, attributeValues,
            database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                // then
                Connection connection = connectionManager.getConnection(null)) {
            fail("Connection has been acquired without execution monitor.");
        }
    }

    @Test
    public void cannotAcquireConnectionWithoutTransaction_whenThereIsChildManager() throws Exception {
        // given
        final Database<?> database = getDatabase();
        // expect
        m_expectedException.expect(SQLException.class);
        m_expectedException.expectMessage(is("A transaction has been started in parallel."
                + " Please use another connection to the database"
                + " or execute the node after the corresponding DB Transaction End node."));
        // when
        try (DBConnectionManager connectionManager =
            new DBConnectionManager(createConnectionController(database),
                AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes())
                    .build(),
                database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                DBConnectionManager transactionManager =
                    connectionManager.createGlobalTransactionManager(EXECUTION_MONITOR);
                Connection connection = connectionManager.getConnection(EXECUTION_MONITOR)) {
            fail("Connection without transaction has been acquired in parallel with a transaction.");
        }
    }

    @Test
    public void cannotCreateConnectionManager_withNestedTransaction() throws Exception {
        // given
        final Database<?> database = getDatabase();
        // expect
        m_expectedException.expect(SQLException.class);
        m_expectedException.expectMessage(is("An active transaction already exists."));
        // when
        try (DBConnectionManager connectionManager =
            new DBConnectionManager(createConnectionController(database),
                AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes())
                    .build(),
                database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                DBConnectionManager transactionManager =
                    connectionManager.createGlobalTransactionManager(EXECUTION_MONITOR);
                DBConnectionManager nestedTransactionManager =
                    transactionManager.createGlobalTransactionManager(EXECUTION_MONITOR)) {
            fail("A connection manager has been created with a nested transaction.");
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
            database.getDriver(), EMPTY_VARIABLE_CONTEXT, null)) {
            fail("Connection manager has been created without execution monitor.");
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
            database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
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

    @SuppressWarnings({"resource"})
    @Test
    public void canRecreateConnection_withReconnectionEnabled() throws Exception {
        // given
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final Builder attributeBuilder =
                AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes());
        //enable connection recreation
        attributeBuilder.withMappings(
            Collections.singletonMap(DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT.getId(), Boolean.TRUE));
        final AttributeValueRepository attributeValues = attributeBuilder.build();
        final BroadTransactionManagingConnectionWrapper connection;
      //try with resource will relinquish wrapped connection
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController,
                attributeValues, database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);) {
            try (Connection wrappedConnection = connectionManager.getConnection(EXECUTION_MONITOR);) {
                //check that the reconnect flag is set to true
                assertTrue(connectionManager.supportsReconnect());
                //save the base connection
                connection = wrappedConnection.unwrap(BroadTransactionManagingConnectionWrapper.class);
            }
            //close real connection
            connection.close();
            //try to get connection again
            try (Connection secondConnection = connectionManager.getConnection(EXECUTION_MONITOR);
                    Statement statement = secondConnection.createStatement();
                    ResultSet resultSet = statement.executeQuery(getValidator().getValidationQuery());) {
                //this should not throw an exception
            }
        }
    }

    @SuppressWarnings({"resource"})
    @Test
    public void cannotRecreateConnection_withoutReconnectionEnabled() throws Exception {
        //given
        m_expectedException.expect(Exception.class);

        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        //use default attributeValues
        final Builder attributeBuilder =
                AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes());
        final AttributeValueRepository attributeValues = attributeBuilder.build();
        final BroadTransactionManagingConnectionWrapper connection;
      //try with resource will relinquish wrapped connection
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController,
                attributeValues, database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);) {
            try (Connection wrappedConnection = connectionManager.getConnection(EXECUTION_MONITOR);) {
                //check that the reconnect flag is set to false by default
                assertFalse(connectionManager.supportsReconnect());
                //save the base connection
                connection = wrappedConnection.unwrap(BroadTransactionManagingConnectionWrapper.class);
            }
            //close real connection
            connection.close();
            //try to get connection again
            try (Connection secondConnection = connectionManager.getConnection(EXECUTION_MONITOR);
                    Statement statement = secondConnection.createStatement();
                    ResultSet resultSet = statement.executeQuery(getValidator().getValidationQuery());) {
                fail("Using connection after closing base connection should fail.");
            }
        }
    }

    @SuppressWarnings({"resource"})
    @Test
    public void cannotRecreateConnection_withinTransaction() throws Exception {
        //given
        m_expectedException.expect(SQLException.class);
        m_expectedException.expectMessage(is("Cannot reconnect to database within an open transaction"));

        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final Builder attributeBuilder =
                AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes());
        //enable connection recreation
        attributeBuilder.withMappings(
            Collections.singletonMap(DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT.getId(), Boolean.TRUE));
        final AttributeValueRepository attributeValues = attributeBuilder.build();
        final BroadTransactionManagingConnectionWrapper connection;
      //try with resource will relinquish wrapped connection
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController,
                attributeValues, database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                DBConnectionManager transactionConnectionManager =
                        connectionManager.createGlobalTransactionManager(EXECUTION_MONITOR);) {
            try (Connection wrappedConnection = transactionConnectionManager.getConnection(EXECUTION_MONITOR);) {
                //check that the reconnect flag is set to true
                assertTrue(connectionManager.supportsReconnect());
                //save the base connection
                connection = wrappedConnection.unwrap(BroadTransactionManagingConnectionWrapper.class);
            }
            //close real connection
            connection.close();
            //try to get connection again
            try (Connection secondConnection = transactionConnectionManager.getConnection(EXECUTION_MONITOR);
                    Statement statement = secondConnection.createStatement();
                    ResultSet resultSet = statement.executeQuery(getValidator().getValidationQuery());) {
                fail("Using connection after closing base connection should fail within transaction block.");
            }
        }
    }

    @Test
    public void canCreateConnection_withInitStatementAndContextVariable() throws Exception {
        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        //create initialization statement with ContextProperties
        final String sqlCreateTable = "CREATE TABLE ${" + CONTEXT_PROPERTY_WORKFLOW_NAME
                + "}(id VARCHAR(5) NOT NULL PRIMARY KEY)";
        //add initialization statement
        final Builder attributeBuilder =
                AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes());
        attributeBuilder.withMappings(Collections.singletonMap(ATTRIBUTE_INIT_STATEMENT.getId(), sqlCreateTable));
        final AttributeValueRepository attributeValues = attributeBuilder.build();
        final String wfName = "myworkflowname";
        final WorkflowManager wfm = WorkflowManager.ROOT.createAndAddProject(wfName, new WorkflowCreationHelper());
        NodeContext.pushContext(wfm);
        final String sqlSelectTable = "SELECT * FROM " + wfName;
        //try with resource will relinquish wrapped connection
        try (DBConnectionManager connectionManager = new DBConnectionManager(connectionController,
                attributeValues, database.getDriver(), EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR);
                DBConnectionManager transactionConnectionManager =
                        connectionManager.createGlobalTransactionManager(EXECUTION_MONITOR);) {
            try (Connection connection = transactionConnectionManager.getConnection(EXECUTION_MONITOR);) {
                try (Statement statement = connection.createStatement()) {
                    // shouldn't fail since table was created in the init statement
                    statement.execute(sqlSelectTable);
                }
            }
        } finally {
            //remove the previously set NodeContext
            NodeContext.removeLastContext();
        }
    }

    @SuppressWarnings({"resource", "unused"})
    @Test
    public void cannotCreateConnection_withWrongInitStatement() throws Exception {
        //given
        m_expectedException.expect(SQLException.class);
        m_expectedException.expectMessage(
            is("Error executing database connection initialization statement. Closing database connection."));

        final Database<?> database = getDatabase();
        final DBConnectionController connectionController = createConnectionController(database);
        final Builder attributeBuilder =
            AttributeValueRepository.builder().withAttributeCollection(database.getDriver().getAttributes());
        //add wrong initialization statement
        attributeBuilder.withMappings(Collections.singletonMap(ATTRIBUTE_INIT_STATEMENT.getId(), "BLABLABLABLA"));

        final AttributeValueRepository attributeValues = attributeBuilder.build();
        new DBConnectionManager(connectionController, attributeValues, database.getDriver(), EMPTY_VARIABLE_CONTEXT,
            EXECUTION_MONITOR);
        fail("Connection creation should fail with wrong init statement");
    }

    @Test
    public void canResolveInitializationStatement() throws Exception {
        final WorkflowCreationHelper helper = new WorkflowCreationHelper();
        final WorkflowContext ctx = new WorkflowContext.Factory(new File("tmp")).createContext();
        helper.setWorkflowContext(ctx);
        final WorkflowManager wfm = WorkflowManager.ROOT.createAndAddProject("blub", helper);
        NodeContext.pushContext(wfm);
        try {
            //single property
            final String sqlSingleProp = "SET ROLE ${" + CONTEXT_PROPERTY_WORKFLOW_NAME + "}";
            String resolveInitStatement = AbstractConnectionProvider.resolveInitStatement(sqlSingleProp);
            assertEquals("SET ROLE " + ContextProperties.extractContextProperty(CONTEXT_PROPERTY_WORKFLOW_NAME),
                resolveInitStatement);

            //multi properties
            final String sqlMultiProp = "SET ROLE ${" + CONTEXT_PROPERTY_WORKFLOW_NAME + "}; CHANGE USER ${"
                + CONTEXT_PROPERTY_TEMP_LOCATION + "};";
            resolveInitStatement = AbstractConnectionProvider.resolveInitStatement(sqlMultiProp);
            assertEquals(
                "SET ROLE " + ContextProperties.extractContextProperty(CONTEXT_PROPERTY_WORKFLOW_NAME) + "; "
                    + "CHANGE USER " + ContextProperties.extractContextProperty(CONTEXT_PROPERTY_TEMP_LOCATION) + ";",
                resolveInitStatement);

            //no property
            final String sqlNoProp = "SET ROLE ${" + CONTEXT_PROPERTY_SERVER_USER;
            resolveInitStatement = AbstractConnectionProvider.resolveInitStatement(sqlNoProp);
            assertEquals(sqlNoProp, resolveInitStatement);

            //wrong property
            final String sqlWrongProp = "SET ROLE ${context.BLABLABL}";
            try {
                resolveInitStatement = AbstractConnectionProvider.resolveInitStatement(sqlWrongProp);
                fail("Wrong property should fail");
            } catch (IllegalStateException ex) {
                assertTrue(ex.getMessage().startsWith("Error parsing database connection initialization statement:"));
                // this is expected
            }
        } finally {
            //remove the previously set NodeContext
            NodeContext.removeLastContext();
        }
    }

    @Test
    public void canExtractHostFromURL() {
        final AttributeValueRepository repository = mock(AttributeValueRepository.class);
        when(repository.get(DBConnectionManagerAttributes.ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOST_REGEX))
            .thenReturn(DBConnectionManagerAttributes.DEFAULT_HOST_REGEX);

        final Map<String, String> urls = Map.of("jdbc:oracle:thin:@localhost:1521:orclpdb1", "localhost", //
            "jdbc:mysql://host123/high_performance_java_persistence", "host123", //
            "jdbc:postgresql://postHost:5432/high_performance_java_persistence", "postHost", //
            "jdbc:sqlserver://msHost;instance=SQLEXPRESS;databaseName=high_performance_java_persistence", "msHost", //
            "jdbc:mariadb://mariaHost1,mariaHost2/high_performance_java_persistenc", "mariaHost1");

        for (Entry<String, String> e : urls.entrySet()) {
            assertEquals(e.getValue(), UrlDBConnectionController.extractedHostName(repository, e.getKey()));
        }

        //check invalid JDBC URLs
        assertThrows(IllegalArgumentException.class, () -> UrlDBConnectionController.extractedHostName(repository, ""));
        assertThrows(IllegalArgumentException.class,
            () -> UrlDBConnectionController.extractedHostName(repository, null));

        //check invalid pattern
        final AttributeValueRepository emptyRepository = mock(AttributeValueRepository.class);
        when(emptyRepository.get(DBConnectionManagerAttributes.ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOST_REGEX))
            .thenReturn(null);
        assertThrows(IllegalArgumentException.class,
            () -> UrlDBConnectionController.extractedHostName(emptyRepository, "jdbc:mysql://host123:8862"));

        when(emptyRepository.get(DBConnectionManagerAttributes.ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOST_REGEX))
            .thenReturn("");
        assertThrows(IllegalArgumentException.class,
            () -> UrlDBConnectionController.extractedHostName(emptyRepository, "jdbc:mysql://host123:8862"));
    }
}
