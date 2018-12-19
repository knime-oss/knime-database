/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.node.testing.framework.helper;

import static org.knime.database.node.TestConstants.TEST_DRIVER;
import static org.knime.database.node.TestConstants.TEST_JDBC_URL;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID_OTHER;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.h2.H2;
import org.knime.database.node.TestConstants;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DBSessionCache;
import org.knime.database.session.impl.DefaultDBSessionInformation;

/**
 * A database <em>Node Model</em> testing helper class.
 *
 * @author Viktor Buria
 */
public final class DBHelper {

    private static final DBDriverWrapper DRIVER = DBDriverRegistry.getInstance().getDriver(TEST_DRIVER).get();

    private static final String JDBC_URL_OTHER = "jdbc:h2:mem:test_2";

    private static Connection connection;

    /**
     * Executes the given SQL query.
     * 
     * @param sql the SQl query
     * @throws SQLException if database throws an exception
     */
    public static synchronized void execute(final String sql) throws SQLException {
        Objects.requireNonNull(sql, "sql string must not be empty");
        try (Statement statement = getConnection().createStatement()) {
            statement.execute(sql);
        }
    }

    /**
     * Executes the given SQL query and returns a result.
     * 
     * @param sql the SQL query
     * @param function the {@link ResultSetFunction} object
     * @param <R> type of the result to return
     * @return the SQL query execution
     * @throws SQLException if database throws an exception
     */
    public static synchronized <R> R executeQuery(final String sql, final ResultSetFunction<R> function)
        throws SQLException {
        Objects.requireNonNull(sql, "sql string must not be empty");
        try (Statement statement = getConnection().createStatement(); ResultSet rs = statement.executeQuery(sql)) {
            return function.apply(rs);
        }
    }

    /**
     * Executes the given query and return result as two dimensional array.
     * 
     * @param sql the SQL query
     * @return the two dimensional array representation of the {@link ResultSet} object
     * @throws SQLException if database throws an exception
     */
    public static synchronized Object[][] executeQuery(final String sql) throws SQLException {
        final List<Object[]> result = executeQuery(sql, rs -> {
            final List<Object[]> rows = new ArrayList<>();
            final int columnCount = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                final Object[] row = new Object[columnCount];
                for (int i = 0; i < columnCount; i++) {
                    row[i] = rs.getObject(i + 1);
                }
                rows.add(row);
            }
            return rows;
        });
        return result.toArray(new Object[result.size()][]);
    }

    /**
     * Checks if database schema contains the given table.
     * 
     * @param name the table name
     * @return {@code true} if table exists in a database, otherwise {@code false}
     * @throws SQLException if database thtows an exception
     */
    public static synchronized Boolean hasDbTable(final String name) throws SQLException {
        return executeQuery(String.format("SELECT * FROM INFORMATION_SCHEMA.TABLES WHERE UPPER(TABLE_NAME) like '%s'",
            name.toUpperCase()), ResultSet::next);
    }

    /**
     * Register default DB Session for testing purposes.
     */
    public static synchronized void registerDefaultDBSession() {
        registerDBSession(TEST_SESSION_ID, TEST_JDBC_URL);
    }

    /**
     * Register different than default DB Session for testing purposes.
     */
    public static synchronized void registerNonDefaultDBSession() {
        registerDBSession(TEST_SESSION_ID_OTHER, JDBC_URL_OTHER);
    }

    private static synchronized void registerDBSession(final DBSessionID sessionId, final String jdbcUrl) {
        final DBDriverDefinition driverDefinition = DBHelper.DRIVER.getDriverDefinition();
        final DBConnectionParameters connectionParameters = new DBConnectionParameters(jdbcUrl, "", "");
        final DBSessionInformation sessionInfo = new DefaultDBSessionInformation(H2.DB_TYPE, DBSQLDialect.ID_DEFAULT,
            sessionId, driverDefinition, connectionParameters, Collections.emptyMap());

        DBSessionCache.getInstance().getOrCreate(sessionInfo, TestConstants.EMPTY_VARIABLE_CONTEXT);
    }

    /**
     * Closes database connection and cleans-up a database schema under test.
     *
     * @throws SQLException if database is not available or throws an exception
     */
    public static synchronized void disposeDatabase() throws SQLException {
        final Optional<DBSession> session = DBSessionCache.getInstance().get(TEST_SESSION_ID);
        if (session.isPresent() || connection != null) {
            try (Connection conn = getConnection(); Statement statement = connection.createStatement()) {
                statement.execute("DROP ALL OBJECTS");
            }
        }
        DBSessionCache.getInstance().destroy(TEST_SESSION_ID);
        connection = null;
    }

    /**
     * Represents a function that accepts a result set object and produces a result.
     * 
     * @param <R> the type of the result of the function
     * 
     * @author Viktor Buria
     */
    @FunctionalInterface
    public interface ResultSetFunction<R> {

        /**
         * Applies this function to the given argument.
         *
         * @param resultSet the {@link ResultSet} object
         * @return the function result
         * @throws SQLException if result set is not available or database throws an exception
         */
        R apply(ResultSet resultSet) throws SQLException;
    }

    //------------------------------ private methods ------------------------------/

    private static synchronized Connection getConnection() throws SQLException {
        if (connection == null) {
            final Properties jdbcProperties = new Properties();
            connection = DRIVER.getDriver().connect(TEST_JDBC_URL, jdbcProperties);
        }
        return connection;
    }

    private DBHelper() {
        throw new UnsupportedOperationException();
    }

}
