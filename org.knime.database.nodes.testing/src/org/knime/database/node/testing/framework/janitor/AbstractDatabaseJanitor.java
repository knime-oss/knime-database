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

package org.knime.database.node.testing.framework.janitor;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Consumer;

import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.knime.core.node.KNIMEConstants;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.TestConstants;
import org.knime.database.util.DerivableProperties;
import org.knime.testing.core.TestrunJanitor;

/**
 * Abstract base class for janitors that create test databases.
 *
 * <b>This class is not part of the API and my change without notice!</b>
 *
 * @author Mor Kalla
 */
public abstract class AbstractDatabaseJanitor extends TestrunJanitor {

    private static final SecureRandom RAND = new SecureRandom();

    private final DateFormat m_dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");

    private final String m_initialDatabase;

    private final String m_host;

    private final int m_port;

    private final String m_username;

    private final String m_password;

    private final String m_defaultSchema;

    private final String m_dialectId;

    private final String m_databaseType;

    private final String m_driverId;

    private String m_dbName;

    private final String m_variablePrefix;

    /**
     * Flag that indicates if the database was actually created and that it should be deleted afterwards.
     */
    private boolean m_databaseCreated;

    /**
     * Creates a new database janitor.
     *
     * @param initialDatabase the name of the database to which the initial connection is made
     * @param host the database host
     * @param port the database port
     * @param username the user's name
     * @param password the password
     * @param databaseType the database type for connector's node combobox
     * @param dialectId the dialect ID for connector's node combobox
     * @param driverId the database driver ID for connector's node combobox
     * @param defaultSchema the schema where the database will use
     */
    protected AbstractDatabaseJanitor(final String initialDatabase, final String host, final int port,
        final String username, final String password, final String databaseType, final String dialectId,
        final String driverId, final String defaultSchema) {
        Objects.requireNonNull(initialDatabase, "initialDatabase must not be null");
        Objects.requireNonNull(databaseType, "databaseType must not be null");
        Objects.requireNonNull(dialectId, "dialectId must not be null");
        Objects.requireNonNull(driverId, "driverId must not be null");

        m_initialDatabase = initialDatabase;
        m_host = host;
        m_port = port;
        m_username = username;
        m_password = password;
        m_dbName = "knime_testing_" + m_dateFormat.format(new Date()) + "_" + Integer.toHexString(RAND.nextInt()) + "_"
            + KNIMEConstants.VERSION.replace('.', '_').replace("_v\\d+$", "");
        m_dialectId = dialectId;
        m_databaseType = databaseType;
        m_driverId = driverId;
        m_defaultSchema = defaultSchema.isEmpty() ? m_dbName : defaultSchema;
        m_variablePrefix = getDBType().getId() + ".";
    }

    /**
     * Returns a JDBC URL for the given database.
     *
     * @param dbName the database's name
     * @return a JDBC URL
     */
    protected abstract String getJdbcUrl(String dbName);

    /**
     * Gets the prefix to prepend to flow variables.
     *
     * @return the variablePrefix
     */
    protected String getVariablePrefix() {
        return m_variablePrefix;
    }

    /**
     * Gets the {@link DBType} for the given test run janitor.
     *
     * @return the {@link DBType} for the given test run janitor
     */
    protected abstract DBType getDBType();

    @Override
    public List<FlowVariable> getFlowVariables() {
        final String variablePrefix = getVariablePrefix();

        final List<FlowVariable> flowVariables = new ArrayList<>();
        flowVariables.add(new FlowVariable(variablePrefix + "db-name", m_dbName));
        flowVariables.add(new FlowVariable(variablePrefix + "host", m_host));
        flowVariables.add(new FlowVariable(variablePrefix + "port", m_port));
        flowVariables.add(new FlowVariable(variablePrefix + "username", m_username));
        flowVariables.add(new FlowVariable(variablePrefix + "password", m_password));
        flowVariables.add(new FlowVariable(variablePrefix + "jdbc-url", getJdbcUrl(m_dbName)));
        flowVariables.add(new FlowVariable(variablePrefix + "dialect-id", m_dialectId));
        flowVariables.add(new FlowVariable(variablePrefix + "database-type", m_databaseType));
        flowVariables.add(new FlowVariable(variablePrefix + "driver-id", m_driverId));
        flowVariables.add(new FlowVariable(variablePrefix + "default-schema", m_defaultSchema));
        return flowVariables;
    }

    @Override
    public void before() throws Exception {
        createDatabase(m_initialDatabase, m_username, m_password, m_dbName);
        m_databaseCreated = true;
    }

    @Override
    public void after() throws Exception {
        if (m_databaseCreated) {
            m_databaseCreated = false;
            dropDatabase(m_initialDatabase, m_username, m_password, m_dbName);
        }

        updateDatabaseInfo();
    }

    /**
     * Updates database info.
     */
    protected void updateDatabaseInfo() {
        m_dbName = "knime_testing_" + m_dateFormat.format(new Date()) + "_" + Long.toHexString(RAND.nextLong()) + "_"
            + KNIMEConstants.VERSION.replace('.', '_');
    }

    /**
     * Creates a new database. Subclasses may override this method.
     *
     * @param initialDatabase the initial database to connect to
     * @param username the username
     * @param password the password
     * @param dbName name of the new database
     * @throws Exception if database is not available or database throws an exception
     */
    protected void createDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws Exception {
        try (Connection conn = getConnection(initialDatabase, username, password)) {
            executeStatements(conn, "CREATE DATABASE " + dbName);
            NodeLogger.getLogger(getClass()).info("Created temporary testing database " + dbName);
        }
    }

    /**
     * Drops a database. Subclasses may override this method.
     *
     * @param initialDatabase the initial database to connect to
     * @param username the username of the database
     * @param password the password of the database
     * @param dbName name of the database to drop
     * @throws Exception if database is not available or database throws an exception
     */
    protected void dropDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws Exception {
        try (Connection conn = getConnection(initialDatabase, username, password)) {
            executeStatements(conn, "DROP DATABASE " + dbName);
            NodeLogger.getLogger(getClass()).info("Deleted temporary testing database " + dbName);
        }
    }

    /**
     * Gets a database connection.
     *
     * @param dbName the database name
     * @param username the database user name
     * @param password the database user password
     * @return the connection from the janitor's driver
     * @throws SQLException id database is not available
     */
    protected Connection getConnection(final String dbName, final String username, final String password)
        throws SQLException {
        final Driver driver = getDriver();
        final Properties props = getProperties(username, password);
        return driver.connect(getJdbcUrl(dbName), props);
    }

    /**
     * Executes the given statements.
     *
     * @param conn the database {@link Connection} object.
     * @param statement the SQL statement
     * @throws SQLException if database is not available or database throws an exception
     */
    protected void executeStatements(final Connection conn, final String... statement) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            for (final String sql : statement) {
                stmt.execute(sql);
            }
        }
    }

    /**
     * Creates a property contains the username and the password.
     *
     * @param username the username
     * @param password the password
     * @return the {@link Properties} to use when creating a connection to the db
     */
    protected Properties getProperties(final String username, final String password) {
        final Properties props = new Properties();
        props.put("user", username);
        props.put("password", password);
        return props;
    }

    /**
     * Gets the driver for the database for the provided driver id.
     *
     * @return the driver for the given driver id
     */
    protected Driver getDriver() {
        final DBDriverWrapper wrapper = DBDriverRegistry.getInstance().getDriver(m_driverId).orElseThrow(
            () ->new RuntimeException("No db test driver found for id: " + m_driverId));
        return wrapper.getDriver();
    }

    /**
     * Returns the name of the temporary database. The name is reset during {@link #after()}.
     *
     * @return a database name
     */
    protected final String getDatabaseName() {
        return m_dbName;
    }

    /**
     * Gets whether the database is created.
     *
     * @return the databaseCreated
     */
    protected boolean isDatabaseCreated() {
        return m_databaseCreated;
    }

    /**
     * Sets whether the database is created.
     *
     * @param databaseCreated the databaseCreated to set
     */
    protected void setDatabaseCreated(final boolean databaseCreated) {
        m_databaseCreated = databaseCreated;
    }

    @Override
    public String getDescription() {
        return "Sets up a test database at " + m_host + " and exports several flow variables prefixed with '"
            + getVariablePrefix() + "'.";
    }

    /**
     * Applies an operation to each key and value pair of a properties attribute.
     *
     * @param props the DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES
     * @param keyValConsumer the consumer that accepts the key and the value of each JDBC attribute
     */
    public static void jdbcParameter(final Attribute<DerivableProperties> props,
        final Consumer<Pair<String, String>> keyValConsumer) {
        final Properties values = props.getValue().getDerivedProperties(TestConstants.EMPTY_VARIABLE_CONTEXT);
        for (final Entry<Object, Object> entry : values.entrySet()) {
            keyValConsumer.accept(ImmutablePair.of(entry.getKey().toString(), entry.getValue().toString()));
        }
    }
}
