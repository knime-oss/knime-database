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

import java.util.Objects;
import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.impl.DefaultDBDriverRegistry;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.Database.DatabaseBuilder;

@SuppressWarnings({"unchecked", "rawtypes"})
abstract class AbstractBuilder<B extends DatabaseBuilder, D extends Database> implements DatabaseBuilder<B, D> {

    protected static final DBDriverRegistry DRIVER_REGISTRY = DefaultDBDriverRegistry.getInstance();

    private final DBType m_dbType;

    private final Properties m_jdbcProperties = new Properties();

    private String m_initialScript;

    /**
     * Constructor for the {@link AbstractBuilder} class.
     *
     * @param dbType
     * @param user
     * @param password
     */
    AbstractBuilder(final DBType dbType, final String user, final String password) {
        m_dbType = dbType;
        withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_USER, user);
        withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_PASSWORD, password);
    }

    /**
     * @return the database type
     */
    protected DBType getDbType() {
        return m_dbType;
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
        Objects.requireNonNull(user);
        withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_USER, user);
        return (B)this;
    }

    @Override
    public B withPassword(final String password) {
        Objects.requireNonNull(password);
        withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_PASSWORD, password);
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

}
