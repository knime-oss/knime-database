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

import org.knime.core.util.Version;
import org.knime.database.agent.driver.DefaultDriverRegistry;
import org.knime.database.agent.session.DBSessionCache;
import org.knime.database.agent.session.DefaultDBSessionInformation;
import org.knime.database.api.DBDialect;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.DBConnectionProperties;
import org.knime.database.api.agent.connection.JdbcProperties;
import org.knime.database.api.agent.driver.DBDriverWrapper;
import org.knime.database.api.agent.driver.DriverDefinition;
import org.knime.database.api.agent.session.DBSession;
import org.knime.database.api.agent.session.DBSessionID;
import org.knime.database.api.agent.session.DBSessionInformation;

/**
 * H2 Database helper class to support Node Model testing
 *
 * @author Viktor Buria, KNIME
 */
public class DBHelper {

    /**
     * Default Session ID for tests
     */
    public static final DBSessionID SESSION_ID = new DBSessionID("test_h2_session");

    private static final String JDBC_URL = "jdbc:h2:mem:test";

    private static final DBDriverWrapper DRIVER = DefaultDriverRegistry.getInstance().getDriver("H2 driver");

    private static Connection connection;

    public static synchronized void execute(final String sql) throws SQLException {
        Objects.requireNonNull(sql, "sql string must not be empty");
        try (final Statement statement = getConnection().createStatement()) {
            statement.execute(sql);
        }
    }

    public static synchronized Object[][] executeQuery(final String sql) throws SQLException {
        Objects.requireNonNull(sql, "sql string must not be empty");
        final List<Object[]> result = new ArrayList<>();
        try (final Statement statement = getConnection().createStatement(); final ResultSet rs = statement.executeQuery(sql)) {
            final int columnCount = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                final Object[] row = new Object[columnCount];
                for (int i = 0; i < columnCount; i++) {
                    row[i] = rs.getObject(i + 1);
                }
                result.add(row);
            }
        }

        return result.toArray(new Object[result.size()][]);
    }

    /**
     * Register default DB Session for testing purpose
     */
    public static synchronized void registerDBSession() {
        final DriverDefinition driverDefinition = DBHelper.DRIVER.getDriverDefinition();
        final DBConnectionProperties connProperties = new DBConnectionProperties(DBHelper.JDBC_URL, "", "");
        final KNIMEDBProperties knimeProperties = KNIMEDBProperties.DEFAULT_PROPERTIES;
        final JdbcProperties jdbcProperties = new JdbcProperties(Collections.emptyMap());
        final DBSessionInformation sessionInfo = new DefaultDBSessionInformation(DBType.H2, DBDialect.DEFAULT, new Version(1, 0, 0), SESSION_ID,
            driverDefinition, connProperties, knimeProperties, jdbcProperties);

        DBSessionCache.getInstance().getOrCreate(sessionInfo);
    }

    /**
     * Clean-up database
     *
     * @throws SQLException
     */
    public static synchronized void disposeDatabase() throws SQLException {
        final Optional<DBSession> session = DBSessionCache.getInstance().get(SESSION_ID);
        if (session.isPresent() || connection != null) {
            try (final Connection connection = getConnection(); final Statement statement = connection.createStatement()) {
                statement.execute("DROP ALL OBJECTS");
            }
        }
        DBSessionCache.getInstance().destroy(SESSION_ID);
        connection = null;
    }

    /************************** private methods **************************/

    private static synchronized Connection getConnection() throws SQLException {
        if (connection == null) {
            final Properties jdbcProperties = new Properties();
            connection = DRIVER.getDriver().connect(JDBC_URL, jdbcProperties);
        }
        return connection;
    }

}
