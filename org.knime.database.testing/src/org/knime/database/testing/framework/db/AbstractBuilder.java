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
import org.knime.database.attribute.Attribute;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.DBValidator;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.Database.DatabaseBuilder;
import org.knime.database.util.DerivableProperties;

/**
 * Abstract database builder implementation.
 *
 * @param <B> the type of the {@link DatabaseBuilder}
 * @param <D> the type of the {@link Database}
 * @param <V> the type of the {@link DBValidator}
 *
 * @author Viktor Buria
 */
abstract class AbstractBuilder<B extends DatabaseBuilder<B, D>, D extends Database<V>, V extends DBValidator>
    implements DatabaseBuilder<B, D> {

    private static final DBDriverRegistry DRIVER_REGISTRY = DBDriverRegistry.getInstance();

    private final Database.ID m_id;

    private final DBType m_type;

    private final String m_dialect;

    private final DBDriverWrapper m_driver;

    private final Properties m_jdbcProperties = new Properties();

    /**
     * Constructor for the {@link AbstractBuilder} class.
     *
     * @param type the {@link DBType}
     * @param dialect the {@link DBSQLDialect} ID
     * @param driver the {@link DBDriverWrapper} ID
     */
    AbstractBuilder(final DBType type, final String dialect, final String driver) {
        m_type = Objects.requireNonNull(type, "database type");
        m_dialect = requireExistingDialect(dialect);
        m_driver = requireExistingDriver(driver);
        m_id = Database.id(m_type, m_dialect, m_driver.getDriverDefinition().getId());

        withUser(DBProperties.get(USER, getId()));
        withPassword(DBProperties.get(PASSWORD, getId()));
    }

    /**
     * @return the database identifier
     */
    protected Database.ID getId() {
        return m_id;
    }

    /**
     * @return the database type
     */
    protected DBType getType() {
        return m_type;
    }

    /**
     * @return the database dialect ID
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

    @Override
    public B withUser(final String user) {
        withJdbcProperty(Database.JDBC_PROPERTY_USER, Objects.requireNonNull(user, "user"));
        return self();
    }

    @Override
    public B withPassword(final String password) {
        withJdbcProperty(Database.JDBC_PROPERTY_PASSWORD, Objects.requireNonNull(password, "password"));
        return self();
    }

    @Override
    public B withJdbcProperty(final String key, final String value) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(value);
        m_jdbcProperties.put(key, value);
        return self();
    }

    @Override
    public B withJdbcProperties(final Attribute<DerivableProperties> props) {
        final Properties values = props.getValue().getDerivedProperties(DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT);
        m_jdbcProperties.putAll(values);
        return self();
    }

    @SuppressWarnings("unchecked")
    private B self() {
        return (B)this;
    }

    private String requireExistingDialect(final String dialect) {
        DBSQLDialectRegistry.getInstance().getFactory(m_type, dialect)
            .orElseThrow(() -> new IllegalArgumentException("Can't find a SQL dialect by ID " + dialect));
        return dialect;
    }

    private static DBDriverWrapper requireExistingDriver(final String driver) {
        Objects.requireNonNull(driver, "driver");
        return DRIVER_REGISTRY.getDriver(driver)
            .orElseThrow(() -> new IllegalArgumentException("Can't find a driver by ID " + driver));
    }
}
