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
import java.util.Properties;

import org.knime.core.node.KNIMEConstants;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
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

    private final String m_dialectName;

    private final String m_databaseType;

    private final String m_driverName;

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
     * @param dialectName dialect name for connector's node combobox
     * @param databaseType database type for connector's node combobox
     * @param driverName database driver name for connector's node combobox
     * @param defaultSchema the schema where the database will use
     */
    protected AbstractDatabaseJanitor(final String initialDatabase, final String host, final int port,
        final String username, final String password, final String dialectName, final String databaseType,
        final String driverName, final String defaultSchema) {
        m_initialDatabase = initialDatabase;
        m_host = host;
        m_port = port;
        m_username = username;
        m_password = password;
        m_dbName = "knime_testing_" + m_dateFormat.format(new Date()) + "_" + Integer.toHexString(RAND.nextInt()) + "_"
            + KNIMEConstants.VERSION.replace('.', '_').replace("_v\\d+$", "");
        m_dialectName = dialectName;
        m_databaseType = databaseType;
        m_driverName = driverName;
        m_defaultSchema = defaultSchema.isEmpty() ? m_dbName : defaultSchema;
        m_variablePrefix = getDBType().getId() + ".";
    }

    /**
     * Returns a JDBC URL for the given database.
     *
     * @param dbName the database's name
     * @return a JDBC URL
     */
    protected abstract String getJDBCUrl(String dbName);

    /**
     * @return the variablePrefix
     */
    protected String getVariablePrefix() {
        return m_variablePrefix;
    }

    /**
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
        flowVariables.add(new FlowVariable(variablePrefix + "jdbc-url", getJDBCUrl(m_dbName)));
        flowVariables.add(new FlowVariable(variablePrefix + "dialect-name", m_dialectName));
        flowVariables.add(new FlowVariable(variablePrefix + "database-type", m_databaseType));
        flowVariables.add(new FlowVariable(variablePrefix + "driver-name", m_driverName));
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
     * @throws Exception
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
     * @throws Exception
     */
    protected void dropDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws Exception {
        try (Connection conn = getConnection(initialDatabase, username, password)) {
            executeStatements(conn, "DROP DATABASE " + dbName);
            NodeLogger.getLogger(getClass()).info("Deleted temporary testing database " + dbName);
        }
    }

    /**
     * @param dbName
     * @param username
     * @param password
     * @return the connection from the janitor's driver
     * @throws SQLException
     */
    protected Connection getConnection(final String dbName, final String username, final String password)
        throws SQLException {
        final Driver driver = getDriver();
        final Properties props = getProperties(username, password);
        return driver.connect(getJDBCUrl(dbName), props);
    }

    /**
     * Executes the given statements.
     *
     * @param conn
     * @param statement
     * @throws SQLException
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
     * Gets the latests driver for the database.
     *
     * @return the latest driver for the given Database type
     */
    protected Driver getDriver() {
        return DBDriverRegistry.getInstance().getLatestDriver(getDBType()).getDriver();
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
     * @return the databaseCreated
     */
    protected boolean isDatabaseCreated() {
        return m_databaseCreated;
    }

    /**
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
}
