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

package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.PASSWORD;
import static org.knime.database.testing.framework.DBProperties.USER;

import java.util.Objects;
import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.Database.DatabaseBuilder;

@SuppressWarnings({"unchecked", "rawtypes"})
abstract class AbstractBuilder<B extends DatabaseBuilder, D extends Database> implements DatabaseBuilder<B, D> {

    protected static final DBDriverRegistry DRIVER_REGISTRY = DBDriverRegistry.getInstance();

    private final Database.ID m_id;

    private final DBType m_dbType;

    private final String m_dialect;

    private final DBDriverWrapper m_driver;

    private final Properties m_jdbcProperties = new Properties();

    private String m_initialScript;

    /**
     * Constructor for the {@link AbstractBuilder} class.
     *
     * @param dbType the {@link DBType}
     */
    AbstractBuilder(final DBType dbType, final String dialect, final String driver) {
        m_dbType = Objects.requireNonNull(dbType, "dbType");
        m_dialect = requireExistingDialect(dialect);
        m_driver = requireExistingDriver(driver);
        m_id = Database.id(m_dbType, m_dialect, m_driver.getDriverDefinition().getId());

        withUser(DBProperties.get(USER, getId()));
        withPassword(DBProperties.get(PASSWORD, getId()));
    }

    /**
     * @return the database key
     */
    protected Database.ID getId() {
        return m_id;
    }

    /**
     * @return the database type
     */
    protected DBType getType() {
        return m_dbType;
    }

    /**
     * @return the database dialect
     */
    protected String getDialect() {
        return m_dialect;
    }

    /**
     * @return the database driver ID
     */
    protected DBDriverWrapper getDriver() {
        return m_driver;
    }

    /**
     * @return the JDBC properties
     */
    protected Properties getJdbcProperties() {
        return m_jdbcProperties;
    }

    /**
     * @return the initial database script
     */
    protected String getInitialScript() {
        return m_initialScript;
    }

    @Override
    public B withUser(final String user) {
        withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_USER, Objects.requireNonNull(user, "user"));
        return (B)this;
    }

    @Override
    public B withPassword(final String password) {
        withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_PASSWORD, Objects.requireNonNull(password, "password"));
        return (B)this;
    }

    @Override
    public B withJdbcProperty(final String key, final String value) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(value);
        m_jdbcProperties.put(key, value);
        return (B)this;
    }

    @Override
    public B withInitialScript(final String script) {
        Objects.requireNonNull(script);
        m_initialScript = script;
        return (B)this;
    }

    private String requireExistingDialect(final String dialect) {
        DBSQLDialectRegistry.getInstance().getFactory(m_dbType, dialect)
            .orElseThrow(() -> new IllegalArgumentException("Can't find a SQL dialect by ID " + dialect));
        return dialect;
    }

    private static DBDriverWrapper requireExistingDriver(final String driver) {
        Objects.requireNonNull(driver, "driver");
        return DRIVER_REGISTRY.getDriver(driver)
            .orElseThrow(() -> new IllegalArgumentException("Can't find a driver by ID " + driver));
    }

}
